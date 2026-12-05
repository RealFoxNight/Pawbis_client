package dev.coolclient.v26_3;

import com.mojang.blaze3d.platform.InputConstants;
import dev.coolclient.core.api.Input;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;

/** 26.3 input adapter. Minecraft moved from GLFW to SDL3, so we never import GLFW. */
final class Input26 implements Input {
    private static long window() {
        return Minecraft.getInstance().getWindow().getWindow();
    }

    @Override
    public boolean isKeyDown(int key) {
        return key >= 0 && InputConstants.isKeyDown(window(), key);
    }

    @Override
    public boolean isMouseDown(int button) {
        Minecraft mc = Minecraft.getInstance();
        if (button == 1) return mc.mouseHandler.isLeftPressed();
        if (button == 2) return mc.mouseHandler.isMiddlePressed();
        if (button == 3) return mc.mouseHandler.isRightPressed();
        return false;
    }
}
