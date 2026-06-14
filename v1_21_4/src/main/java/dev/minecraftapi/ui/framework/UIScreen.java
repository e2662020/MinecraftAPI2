package dev.minecraftapi.ui.framework;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public class UIScreen extends Screen {

    protected final UIBaseMenu menu;
    protected UIContext uiCtx;

    public UIScreen(UIBaseMenu menu) {
        super(Text.literal(""));
        this.menu = menu;
    }

    @Override
    protected void init() {
        menu.init();
    }

    @Override
    public void render(DrawContext draw, int mouseX, int mouseY, float delta) {
        uiCtx = new UIContext(draw, client, mouseX, mouseY, delta, width, height);
        draw.fill(0, 0, width, height, Colors.BASE);
        menu.render(uiCtx);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        uiCtx.mouseButton = button;
        menu.mouseClicked(uiCtx);
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        uiCtx.mouseButton = button;
        menu.mouseReleased(uiCtx);
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        uiCtx.keyCode = keyCode;
        uiCtx.scanCode = scanCode;
        menu.keyPressed(uiCtx);
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        uiCtx.charTyped = chr;
        menu.charTyped(uiCtx);
        return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double h, double v) {
        menu.mouseScrolled(uiCtx);
        return super.mouseScrolled(mx, my, h, v);
    }

    @Override
    public void mouseMoved(double mx, double my) {
        menu.mouseMoved(uiCtx);
    }

    @Override
    public boolean shouldPause() { return false; }

    @Override
    public void close() {
        menu.onClose();
        super.close();
    }

    public static void open(UIBaseMenu menu) {
        MinecraftClient.getInstance().setScreen(new UIScreen(menu));
    }
}
