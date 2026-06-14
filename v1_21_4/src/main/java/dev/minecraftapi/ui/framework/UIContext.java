package dev.minecraftapi.ui.framework;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/** 单帧渲染/输入上下文 */
public class UIContext {

    public final DrawContext draw;
    public final MinecraftClient client;
    public final int mouseX, mouseY;
    public final float tickDelta;
    public final int screenW, screenH;

    public int mouseButton; // 0=none, 1=left, 2=right, 3=middle
    public int keyCode, scanCode;
    public char charTyped;

    public UIContext(DrawContext draw, MinecraftClient client, int mouseX, int mouseY,
                     float tickDelta, int screenW, int screenH) {
        this.draw = draw;
        this.client = client;
        this.mouseX = mouseX;
        this.mouseY = mouseY;
        this.tickDelta = tickDelta;
        this.screenW = screenW;
        this.screenH = screenH;
    }
}
