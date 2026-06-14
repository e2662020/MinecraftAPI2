package dev.minecraftapi.ui.elements;

import dev.minecraftapi.ui.framework.*;

public class UIButton extends UIElement {
    private String label = "";
    private Runnable onClick;
    private boolean hovered;
    private int bg = Colors.RAISED, hoverBg = 0xFF_2a2e38;

    public UIButton label(String l) { label = l; return this; }
    public UIButton onClick(Runnable r) { onClick = r; return this; }

    @Override
    public void render(UIContext ctx) {
        if (!visible) return;
        Batcher2D b = new Batcher2D(ctx.draw);
        hovered = area.contains(ctx.mouseX, ctx.mouseY);
        b.box(area, hovered ? hoverBg : bg);
        b.frame(area.x(), area.y(), area.w(), area.h(), Colors.DIVIDER);
        b.centeredText(label, area, hovered ? Colors.TEXT_PRIMARY : Colors.TEXT_SECONDARY);
        for (UIElement c : children()) c.render(ctx);
    }

    @Override
    public IUIElement mouseClicked(UIContext ctx) {
        if (area.contains(ctx.mouseX, ctx.mouseY) && onClick != null) {
            onClick.run();
            return this;
        }
        return null;
    }

    @Override public IUIElement mouseReleased(UIContext ctx) { return null; }
    @Override public IUIElement keyPressed(UIContext ctx) { return null; }
    @Override public IUIElement charTyped(UIContext ctx) { return null; }
    @Override public IUIElement mouseScrolled(UIContext ctx) { return null; }
    @Override public void mouseMoved(UIContext ctx) {}
}
