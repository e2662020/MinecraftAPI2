package dev.minecraftapi.ui.elements;

import dev.minecraftapi.ui.framework.*;

public class UIPanel extends UIElement {
    private int bgColor = Colors.RAISED;
    private boolean drawFrame;

    public UIPanel bg(int c) { bgColor = c; return this; }
    public UIPanel framed(boolean f) { drawFrame = f; return this; }

    @Override
    public void render(UIContext ctx) {
        if (!visible) return;
        Batcher2D b = new Batcher2D(ctx.draw);
        b.box(area, bgColor);
        if (drawFrame) b.frame(area.x(), area.y(), area.w(), area.h(), Colors.DIVIDER);
        for (UIElement c : children()) c.render(ctx);
    }
}
