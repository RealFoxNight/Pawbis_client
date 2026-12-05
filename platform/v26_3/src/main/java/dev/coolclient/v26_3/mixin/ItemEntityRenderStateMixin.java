package dev.coolclient.v26_3.mixin;

import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import dev.coolclient.v26_3.ItemStateDuck;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ItemEntityRenderState.class)
public abstract class ItemEntityRenderStateMixin implements ItemStateDuck {
    @Unique private boolean cool$onGround;

    @Override public boolean cool$onGround() { return cool$onGround; }

    @Override public void cool$setOnGround(boolean onGround) { cool$onGround = onGround; }

    @Unique private String cool$itemId = "";

    @Override public String cool$itemId() { return cool$itemId; }

    @Override public void cool$setItemId(String id) { cool$itemId = id; }
}
