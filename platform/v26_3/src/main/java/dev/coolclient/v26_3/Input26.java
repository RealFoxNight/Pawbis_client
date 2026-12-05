package dev.coolclient.v26_3;

import com.mojang.blaze3d.platform.InputConstants;
import dev.coolclient.core.api.Input;
import net.minecraft.client.Minecraft;

/** 26.3 input adapter. Key codes are SDL scancodes, not GLFW tokens. */
final class Input26 implements Input {
    @Override public boolean isKeyDown(int key) {
        return key >= 0 && InputConstants.isKeyDown(key);
    }

    @Override public boolean isMouseDown(int button) {
        Minecraft mc = Minecraft.getInstance();
        if (button == 1) return mc.mouseHandler.isLeftPressed();
        if (button == 2) return mc.mouseHandler.isMiddlePressed();
        if (button == 3) return mc.mouseHandler.isRightPressed();
        return false;
    }
}
