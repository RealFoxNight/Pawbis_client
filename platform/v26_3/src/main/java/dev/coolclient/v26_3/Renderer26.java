package dev.coolclient.v26_3;

import dev.coolclient.core.api.EffectInfo;
import dev.coolclient.core.api.GuiRenderer;
import dev.coolclient.core.api.ItemRef;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * 26.3 GUI renderer.
 *
 * Minecraft 26.3 no longer exposes the old immediate-mode GuiGraphics/Tesselator
 * path. This adapter records all UI work through GuiGraphicsExtractor. Rectangles,
 * text, sprites and items use vanilla extraction APIs; triangle primitives are
 * rasterised into narrow horizontal GUI quads so the version-neutral UI can keep
 * its geometry contract without raw OpenGL.
 */
public final class Renderer26 implements GuiRenderer {
    private final Textures26 textures;
    private GuiGraphicsExtractor g;

    private static final class TV { final float x,y,u,v; TV(float x,float y,float u,float v){this.x=x;this.y=y;this.u=u;this.v=v;} }

    private static final class V {
        final float x, y;
        final int color;
        V(float x, float y, int color) { this.x = x; this.y = y; this.color = color; }
    }

    private final List<V> triangleVertices = new ArrayList<V>();
    private final List<TV> texturedVertices = new ArrayList<TV>();

    Renderer26(Textures26 textures) {
        this.textures = textures;
    }

    public Renderer26 frame(GuiGraphicsExtractor graphics) {
        this.g = graphics;
        triangleVertices.clear();
        texturedVertices.clear();
        return this;
    }

    public GuiGraphicsExtractor graphics() { return g; }

    @Override public int width() { return g.guiWidth(); }
    @Override public int height() { return g.guiHeight(); }
    @Override public double scaleFactor() { return Minecraft.getInstance().getWindow().getGuiScale(); }

    @Override public void beginTriangles() { triangleVertices.clear(); }

    @Override public void vertex(float x, float y, int argb) {
        triangleVertices.add(new V(x, y, argb));
    }

    @Override
    public void endTriangles() {
        for (int i = 0; i + 2 < triangleVertices.size(); i += 3) {
            fillTriangle(triangleVertices.get(i), triangleVertices.get(i + 1), triangleVertices.get(i + 2));
        }
        triangleVertices.clear();
    }

    private void fillTriangle(V a, V b, V c) {
        float minY = Math.min(a.y, Math.min(b.y, c.y));
        float maxY = Math.max(a.y, Math.max(b.y, c.y));
        int y0 = (int) Math.floor(minY);
        int y1 = (int) Math.ceil(maxY);

        for (int yi = y0; yi < y1; yi++) {
            float y = yi + 0.5f;
            float[] xs = new float[3];
            int n = 0;
            n = intersectEdge(a, b, y, xs, n);
            n = intersectEdge(b, c, y, xs, n);
            n = intersectEdge(c, a, y, xs, n);
            if (n < 2) continue;
            float left = xs[0], right = xs[1];
            if (left > right) { float t = left; left = right; right = t; }
            int color = blendTriangleColor(a, b, c, (left + right) * 0.5f, y);
            g.fill((int) Math.floor(left), yi, (int) Math.ceil(right) + 1, yi + 1, color);
        }
    }

    private static int intersectEdge(V a, V b, float y, float[] out, int n) {
        if ((y < Math.min(a.y, b.y)) || (y >= Math.max(a.y, b.y)) || a.y == b.y) return n;
        float t = (y - a.y) / (b.y - a.y);
        if (n < out.length) out[n++] = a.x + (b.x - a.x) * t;
        return n;
    }

    private static int blendTriangleColor(V a, V b, V c, float x, float y) {
        float det = (b.y - c.y) * (a.x - c.x) + (c.x - b.x) * (a.y - c.y);
        if (Math.abs(det) < 0.0001f) return a.color;
        float wa = ((b.y - c.y) * (x - c.x) + (c.x - b.x) * (y - c.y)) / det;
        float wb = ((c.y - a.y) * (x - c.x) + (a.x - c.x) * (y - c.y)) / det;
        float wc = 1f - wa - wb;
        int ab = lerpColor(a.color, b.color, wb / Math.max(0.0001f, wa + wb));
        return lerpColor(ab, c.color, wc);
    }

    private static int lerpColor(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int aa = (a >>> 24) & 255, ar = (a >>> 16) & 255, ag = (a >>> 8) & 255, ab = a & 255;
        int ba = (b >>> 24) & 255, br = (b >>> 16) & 255, bg = (b >>> 8) & 255, bb = b & 255;
        return ((int)(aa + (ba - aa) * t) << 24)
                | ((int)(ar + (br - ar) * t) << 16)
                | ((int)(ag + (bg - ag) * t) << 8)
                | (int)(ab + (bb - ab) * t);
    }

    @Override public void beginTextured(int texture, boolean linear) { texturedVertices.clear(); currentTexture = texture; }

    @Override
    public void vertexUV(float x, float y, float u, float v, int argb) {
        texturedVertices.add(new TV(x, y, u, v));
        if (texturedVertices.size() > 4) texturedVertices.remove(0);
    }

    @Override
    public void endTextured() {
        if (texturedVertices.size() < 4) {
            texturedVertices.clear();
            return;
        }

        // The core UI emits textured quads. Convert the four corners to a
        // normalized blit; this also works with atlas-backed cosmetic textures.
        TV a = texturedVertices.get(0), b = texturedVertices.get(1);
        TV c = texturedVertices.get(2), d = texturedVertices.get(3);
        float minX = Math.min(Math.min(a.x, b.x), Math.min(c.x, d.x));
        float minY = Math.min(Math.min(a.y, b.y), Math.min(c.y, d.y));
        float maxX = Math.max(Math.max(a.x, b.x), Math.max(c.x, d.x));
        float maxY = Math.max(Math.max(a.y, b.y), Math.max(c.y, d.y));

        float u0 = Math.min(Math.min(a.u, b.u), Math.min(c.u, d.u));
        float u1 = Math.max(Math.max(a.u, b.u), Math.max(c.u, d.u));
        float v0 = Math.min(Math.min(a.v, b.v), Math.min(c.v, d.v));
        float v1 = Math.max(Math.max(a.v, b.v), Math.max(c.v, d.v));
        int handle = currentTexture;
        if (handle > 0) {
            var id = textures.location(handle);
            if (id != null) {
                g.blit(RenderPipelines.GUI_TEXTURED, id,
                        (int) minX, (int) minY,
                        u0 * textures.width(handle), v0 * textures.height(handle),
                        Math.max(1, (int) (maxX - minX)),
                        Math.max(1, (int) (maxY - minY)),
                        Math.max(1, textures.width(handle)),
                        Math.max(1, textures.height(handle)));
            }
        }
        texturedVertices.clear();
    }

    private int currentTexture = -1;

    @Override public void item(ItemRef item, float x, float y, boolean decorations) {
        if (!(item.handle() instanceof ItemStack stack) || stack.isEmpty()) return;
        g.item(stack, (int) x, (int) y);
        if (decorations) g.itemDecorations(Minecraft.getInstance().font, stack, (int) x, (int) y);
    }

    @Override
    @SuppressWarnings("unchecked")
    public void effectIcon(EffectInfo effect, float x, float y, float size) {
        if (!(effect.handle instanceof Holder<?> holder)) return;
        Identifier sprite = Hud.getMobEffectSprite((Holder<MobEffect>) holder);
        if (sprite == null) return;
        g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, (int) x, (int) y, (int) size, (int) size);
    }

    @Override public void vanillaText(String text, float x, float y, int argb, boolean shadow) {
        if (((argb >>> 24) & 0xFF) < 5) return;
        g.text(Minecraft.getInstance().font, text, Math.round(x), Math.round(y), argb, shadow);
    }

    @Override public int vanillaTextWidth(String text) { return Minecraft.getInstance().font.width(text); }
    @Override public int vanillaFontHeight() { return Minecraft.getInstance().font.lineHeight; }

    @Override public void playerPreview(float x, float y, float size, float yaw, float pitch) {
        if (g == null) return;
        var levelState = Minecraft.getInstance().gameRenderer.gameRenderState().levelRenderState;
        var playerState = levelState.playerRenderState;
        var avatar = playerState.avatarRenderState;
        if (!playerState.hasPlayer || avatar == null) return;

        float cx = x;
        float cy = y;
        float half = size * 0.5f;
        Vector3f translation = new Vector3f(0.0F, 0.0F, 0.0F);
        Quaternionf rotation = new Quaternionf()
                .rotateY((float) Math.toRadians(180.0F - yaw))
                .rotateX((float) Math.toRadians(pitch));

        // GuiEntityRenderState resolves through the normal AvatarRenderer. This means
        // the same deferred layer chain used in-world is used in the cosmetics locker,
        // including CosmeticsLayer26 and vanilla cape/elytra layers.
        g.entity(
                avatar,
                Math.max(1.0F, size * 1.15F),
                translation,
                rotation,
                null,
                Math.round(cx - half),
                Math.round(cy - size),
                Math.round(cx + half),
                Math.round(cy + 4.0F)
        );
    }

    @Override
    public void drawModel(float x, float y, float scale, float yaw, float pitch,
                          java.util.function.Consumer<dev.coolclient.core.api.ModelRenderer> draw) {
        // The title-screen mannequin is still implemented by the core PlayerFigure
        // path; arbitrary custom geometry is submitted through ModelRenderer26 when
        // a real entity layer is active.
        if (g == null || draw == null) return;
        // Do not execute legacy immediate-mode model drawing against the GUI extractor.
        // CosmeticsScreen uses playerPreview whenever a world/player render state exists.
    }

    @Override public void push() { g.pose().pushMatrix(); }
    @Override public void pop() { g.pose().popMatrix(); }
    @Override public void translate(float x, float y) { g.pose().translate(x, y); }
    @Override public void scale(float sx, float sy) { g.pose().scale(sx, sy); }

    @Override public void scissor(float x, float y, float w, float h) {
        g.enableScissor((int) Math.floor(x), (int) Math.floor(y),
                (int) Math.ceil(x + w), (int) Math.ceil(y + h));
    }

    @Override public void clearScissor() { g.disableScissor(); }

    @Override public dev.coolclient.core.api.Gpu gpu() { return null; }
}
