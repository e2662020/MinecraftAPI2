package dev.minecraftapi.ui.elements;

import dev.minecraftapi.ui.framework.*;

public class UILabel extends UIElement {
    private String text = "";
    private int color = Colors.TEXT_PRIMARY;
    private boolean centered = true;

    public UILabel text(String t) { text = t; return this; }
    public UILabel color(int c) { this.color = c; return this; }
    public UILabel centered(boolean c) { centered = c; return this; }

    @Override
    public void render(UIContext ctx) {
        if (!visible) return;
        Batcher2D b = new Batcher2D(ctx.draw);
        if (centered) b.centeredText(text, area, color);
        else b.text(text, area.x() + 4, area.y() + 4, color);
    }

    @Override public IUIElement mouseClicked(UIContext ctx) { return null; }
    @Override public IUIElement mouseReleased(UIContext ctx) { return null; }
    @Override public IUIElement keyPressed(UIContext ctx) { return null; }
    @Override public IUIElement charTyped(UIContext ctx) { return null; }
    @Override public IUIElement mouseScrolled(UIContext ctx) { return null; }
    @Override public void mouseMoved(UIContext ctx) {}
}
