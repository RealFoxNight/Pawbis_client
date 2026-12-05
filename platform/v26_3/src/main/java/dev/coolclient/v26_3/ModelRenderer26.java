package dev.coolclient.v26_3;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.coolclient.core.api.ModelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;

/**
 * Deferred 26.3 implementation of the version-neutral cosmetic mesh API.
 *
 * The old 1.21.4 implementation wrote directly into MultiBufferSource. 26.3
 * separates extraction from drawing, so each completed texture batch is recorded
 * as a custom geometry submit and receives its VertexConsumer during the draw phase.
 */
final class ModelRenderer26 implements ModelRenderer {
    private static final class V {
        final float x, y, z, u, v, nx, ny, nz;
        final int argb;
        V(float x, float y, float z, float u, float v, int argb, float nx, float ny, float nz) {
            this.x=x; this.y=y; this.z=z; this.u=u; this.v=v; this.argb=argb;
            this.nx=nx; this.ny=ny; this.nz=nz;
        }
    }

    private final PoseStack poseStack;
    private final SubmitNodeCollector collector;
    private final Textures26 textures;
    private final int light;
    private final List<V> vertices = new ArrayList<V>();
    private int texture = -1;
    private boolean emissive;

    ModelRenderer26(PoseStack poseStack, SubmitNodeCollector collector, Textures26 textures, int light) {
        this.poseStack = poseStack;
        this.collector = collector;
        this.textures = textures;
        this.light = light;
    }

    @Override public void push() { poseStack.pushPose(); }
    @Override public void pop() { poseStack.popPose(); }
    @Override public void translate(float x, float y, float z) { poseStack.translate(x, y, z); }

    @Override
    public void rotate(float degrees, float x, float y, float z) {
        poseStack.mulPose(new Quaternionf().rotationAxis((float)Math.toRadians(degrees), x, y, z));
    }

    @Override public void scale(float x, float y, float z) { poseStack.scale(x, y, z); }

    @Override
    public void begin(int texture, boolean emissive) {
        end();
        this.texture = texture;
        this.emissive = emissive;
    }

    @Override
    public void vertex(float x, float y, float z, float u, float v, int argb, float nx, float ny, float nz) {
        if (texture <= 0) return;
        vertices.add(new V(x, y, z, u, v, argb, nx, ny, nz));
    }

    @Override
    public void end() {
        if (vertices.isEmpty() || texture <= 0) {
            vertices.clear();
            return;
        }
        final List<V> batch = new ArrayList<V>(vertices);
        final Identifier id = textures.location(texture);
        final boolean fullBright = emissive;
        vertices.clear();
        if (id == null) return;

        RenderType renderType = RenderTypes.entityTranslucent(id);
        collector.order(1).submitCustomGeometry(poseStack, renderType, (pose, buffer) -> {
            for (V v : batch) {
                buffer.addVertex(pose, v.x, v.y, v.z)
                        .setColor(v.argb)
                        .setUv(v.u, v.v)
                        .setOverlay(0)
                        .setLight(fullBright ? 0xF000F0 : light)
                        .setNormal(pose, v.nx, v.ny, v.nz);
            }
        });
    }
}
