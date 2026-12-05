package dev.coolclient.v26_3;

import dev.coolclient.core.CoolClient;
import dev.coolclient.core.gui.UIScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Minecraft 26.3 screen adapter for the version-neutral Pawbis UI. */
public final class CoolScreen extends Screen {
    public final UIScreen ui;

    public CoolScreen(UIScreen ui) {
        super(Component.literal("Pawbis Client"));
        this.ui = ui;
    }

    @Override
    protected void init() {
        ui.init(width, height);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        if (minecraft.level != null && ui.blursWorld()) {
            graphics.blurBeforeThisStratum();
        }
        CoolClient.get().renderScreen(ui, Platform26.RENDERER.frame(graphics), mouseX, mouseY, delta);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        // Core screens own their backgrounds.
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return ui.mouseClicked((float) event.x(), (float) event.y(), event.button());
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        return ui.mouseReleased((float) event.x(), (float) event.y(), event.button());
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontalAmount, double verticalAmount) {
        return ui.mouseScrolled((float) x, (float) y, (float) verticalAmount);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        ui.keyPressed(event.key(), event.modifiers());
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        return ui.charTyped(event.codepointAsString().isEmpty() ? '\0' : event.codepointAsString().charAt(0));
    }

    @Override
    public void tick() {
        ui.tick();
    }

    @Override
    public void removed() {
        ui.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return ui.pausesGame();
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}
