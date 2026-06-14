package dev.minecraftapi.ui.elements;

import dev.minecraftapi.ui.framework.*;
import java.util.List;
import java.util.function.Consumer;

public class UIContextMenu extends UIElement {
    private final List<MenuItem> items;
    private boolean open;

    public UIContextMenu(List<MenuItem> items) {
        this.items = items;
        this.propagation = EventPropagation.BLOCK;
    }

    public static record MenuItem(String label, Runnable action) {}
    public static UIContextMenu of(String... flat) {
        List<MenuItem> items = new java.util.ArrayList<>();
        for (int i = 0; i < flat.length; i += 2) {
            int idx = i;
            items.add(new MenuItem(flat[i], () -> System.out.println("Action: " + flat[idx + 1])));
        }
        return new UIContextMenu(items);
    }

    public void show(int x, int y) {
        int h = Math.min(items.size() * 24, 300);
        area = new Area(x, y, 180, h);
        open = true;
    }

    public void hide() { open = false; }
    public boolean isOpen() { return open; }

    @Override
    public void render(UIContext ctx) {
        if (!open || !visible) return;
        Batcher2D b = new Batcher2D(ctx.draw);
        b.box(area, Colors.DEEP);
        b.frame(area.x(), area.y(), area.w(), area.h(), Colors.DIVIDER);
        for (int i = 0; i < items.size(); i++) {
            int iy = area.y() + i * 24;
            boolean hov = ctx.mouseX >= area.x() && ctx.mouseX < area.x() + area.w()
                       && ctx.mouseY >= iy && ctx.mouseY < iy + 24;
            if (hov) b.box(area.x() + 2, iy + 2, area.w() - 4, 20, Colors.HOVER);
            b.text(items.get(i).label(), area.x() + 8, iy + 5, hov ? Colors.TEXT_PRIMARY : Colors.TEXT_SECONDARY);
        }
    }

    @Override
    public IUIElement mouseClicked(UIContext ctx) {
        if (!open) return null;
        if (!area.contains(ctx.mouseX, ctx.mouseY)) { hide(); return null; }
        int idx = (ctx.mouseY - area.y()) / 24;
        if (idx >= 0 && idx < items.size()) {
            items.get(idx).action().run();
            hide();
            return this;
        }
        return null;
    }

    @Override public IUIElement mouseReleased(UIContext ctx) { return null; }
    @Override public IUIElement keyPressed(UIContext ctx) { if (open) { hide(); return this; } return null; }
    @Override public IUIElement charTyped(UIContext ctx) { return null; }
    @Override public IUIElement mouseScrolled(UIContext ctx) { return null; }
    @Override public void mouseMoved(UIContext ctx) {}
}
