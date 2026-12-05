package dev.coolclient.v26_3;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.coolclient.core.CoolClient;
import dev.coolclient.core.cosmetic.CosmeticContext;
import dev.coolclient.core.cosmetic.Loadout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.Entity;

/**
 * Real player cosmetic layer for Minecraft 26.3's deferred entity renderer.
 */
public final class CosmeticsLayer26 extends RenderLayer<AvatarRenderState, PlayerModel> {
    private final CosmeticContext ctx = new CosmeticContext();

    public CosmeticsLayer26(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light,
                       AvatarRenderState state, float yRot, float xRot) {
        CoolClient core = CoolClient.get();
        if (core == null || state.isInvisible) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Entity entity = mc.level.getEntity(state.id);
        if (entity == null) return;

        Loadout loadout = core.cosmetics().loadoutOf(entity.getUUID());
        if (loadout == null || loadout.isEmpty()) return;

        ctx.uuid = entity.getUUID();
        ctx.self = mc.player != null && entity.getUUID().equals(mc.player.getUUID());
        ctx.age = state.ageInTicks;
        ctx.limbSwing = state.walkAnimationPos;
        ctx.limbSwingAmount = state.walkAnimationSpeed;
        ctx.sneaking = state.isCrouching;
        ctx.flying = state.isFallFlying;
        ctx.wearingHelmet = !state.headEquipment.isEmpty();
        ctx.wearingChestplate = !state.chestEquipment.isEmpty();
        ctx.white = Platform26.TEXTURES.white();

        ModelRenderer26 mr = new ModelRenderer26(poseStack, collector, Platform26.TEXTURES, light);
        PlayerModel model = getParentModel();

        poseStack.pushPose();
        model.body.translateAndRotate(poseStack);
        core.cosmetics().renderBody(entity.getUUID(), mr, ctx);
        poseStack.popPose();

        poseStack.pushPose();
        model.head.translateAndRotate(poseStack);
        core.cosmetics().renderHead(entity.getUUID(), mr, ctx);
        poseStack.popPose();
    }
}
