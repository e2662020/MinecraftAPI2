package dev.minecraftapi.ui.framework;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

public final class Batcher2D {

    private final DrawContext ctx;
    private final TextRenderer font;

    public Batcher2D(DrawContext ctx) {
        this.ctx = ctx;
        this.font = MinecraftClient.getInstance().textRenderer;
    }

    public void box(int x, int y, int w, int h, int color) {
        ctx.fill(x, y, x + w, y + h, color);
    }

    public void box(Area a, int color) {
        box(a.x(), a.y(), a.w(), a.h(), color);
    }

    public void frame(int x, int y, int w, int h, int color) {
        ctx.fill(x, y, x + w, y + 1, color);
        ctx.fill(x, y + h - 1, x + w, y + h, color);
        ctx.fill(x, y, x + 1, y + h, color);
        ctx.fill(x + w - 1, y, x + w, y + h, color);
    }

    public void hLine(int x1, int x2, int y, int color) {
        ctx.fill(x1, y, x2, y + 1, color);
    }

    public void vLine(int x, int y1, int y2, int color) {
        ctx.fill(x, y1, x + 1, y2, color);
    }

    public void centeredText(String text, Area a, int color) {
        int tw = font.getWidth(text);
        int x = a.x() + (a.w() - tw) / 2;
        int y = a.y() + (a.h() - 9) / 2;
        ctx.drawText(font, Text.literal(text), x, y, color, false);
    }

    public void text(String text, int x, int y, int color) {
        ctx.drawText(font, Text.literal(text), x, y, color, false);
    }

    public void scissor(int x, int y, int w, int h) {
        ctx.enableScissor(x, y, x + w, y + h);
    }

    public void unScissor() {
        ctx.disableScissor();
    }

    public int textWidth(String text) {
        return font.getWidth(text);
    }
}
