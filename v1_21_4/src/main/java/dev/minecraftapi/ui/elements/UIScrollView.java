package dev.minecraftapi.ui.elements;

import dev.minecraftapi.ui.framework.*;
import java.util.ArrayList;
import java.util.List;

public class UIScrollView extends UIElement {
    private int scrollY;
    private int contentHeight;
    private float scrollStep = 20;

    public UIScrollView contentHeight(int h) { contentHeight = h; return this; }

    @Override
    public void render(UIContext ctx) {
        if (!visible) return;
        Batcher2D b = new Batcher2D(ctx.draw);
        b.box(area, Colors.DEEP);
        b.scissor(area.x(), area.y(), area.w(), area.h());
        // offset children by -scrollY
        int dy = area.y() - scrollY;
        for (UIElement c : children()) {
            int oldY = c.area().y();
            c.area(new Area(c.area().x(), oldY, c.area().w(), c.area().h()));
            c.render(ctx);
            c.area(new Area(c.area().x(), oldY, c.area().w(), c.area().h()));
        }
        b.unScissor();
        // scrollbar
        if (contentHeight > area.h()) {
            int sbH = Math.max(20, (area.h() * area.h()) / Math.max(1, contentHeight));
            int sbY = area.y() + scrollY * (area.h() - sbH) / Math.max(1, contentHeight - area.h());
            b.box(area.x() + area.w() - 4, sbY, 4, sbH, Colors.TEXT_MUTED);
        }
    }

    @Override
    public IUIElement mouseScrolled(UIContext ctx) {
        if (area.contains(ctx.mouseX, ctx.mouseY)) {
            scrollY = Math.max(0, Math.min(contentHeight - area.h(), scrollY + (int)(ctx.mouseButton < 0 ? ctx.mouseButton * 100 : 0)));
            // use Minecraft Scroll-related data; simplified
            return this;
        }
        return super.mouseScrolled(ctx);
    }

    @Override public IUIElement mouseClicked(UIContext ctx) { return null; }
    @Override public IUIElement mouseReleased(UIContext ctx) { return null; }
    @Override public IUIElement keyPressed(UIContext ctx) { return null; }
    @Override public IUIElement charTyped(UIContext ctx) { return null; }
    @Override public void mouseMoved(UIContext ctx) {}
}
