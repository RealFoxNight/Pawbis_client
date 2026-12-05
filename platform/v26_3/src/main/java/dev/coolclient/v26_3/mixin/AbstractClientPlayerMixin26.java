package dev.coolclient.v26_3.mixin;

import dev.coolclient.core.CoolClient;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/**
 * Bridges Pawbis cosmetic capes into Minecraft 26.3's PlayerSkin asset pipeline.
 * Vanilla CapeLayer and Elytra rendering then consume the same texture as normal skins.
 */
@Mixin(AbstractClientPlayer.class)
public abstract class AbstractClientPlayerMixin26 {
    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
    private void pawbis$cosmeticCape(CallbackInfoReturnable<PlayerSkin> cir) {
        CoolClient core = CoolClient.get();
        if (core == null || core.cosmetics() == null) return;

        int handle = core.cosmetics().capeTexture(((AbstractClientPlayer) (Object) this).getUUID());
        if (handle <= 0) return;

        Identifier texture = Platform26.TEXTURES.location(handle);
        if (texture == null) return;

        PlayerSkin skin = cir.getReturnValue();
        ClientAsset.ResourceTexture asset = new ClientAsset.ResourceTexture(texture);
        PlayerSkin.Patch patch = PlayerSkin.Patch.create(
                Optional.empty(),
                Optional.of(asset),
                Optional.of(asset),
                Optional.empty()
        );
        cir.setReturnValue(skin.with(patch));
    }
}
