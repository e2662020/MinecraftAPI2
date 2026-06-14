package dev.minecraftapi.ui.screens;

import dev.minecraftapi.ui.elements.*;
import dev.minecraftapi.ui.framework.*;
import java.util.function.Consumer;

public class UITabBar extends UIElement {

    private final String[] tabs;
    private int active;
    private Consumer<Integer> onSwitch;

    public UITabBar(String[] tabs, Consumer<Integer> onSwitch) {
        this.tabs = tabs;
        this.onSwitch = onSwitch;
    }

    public int active() { return active; }
    public UITabBar active(int a) { active = a; return this; }

    @Override
    public void render(UIContext ctx) {
        if (!visible) return;
        Batcher2D b = new Batcher2D(ctx.draw);
        b.box(area, Colors.CHROME);
        int tw = area.w() / Math.max(1, tabs.length);
        for (int i = 0; i < tabs.length; i++) {
            int tx = area.x() + i * tw;
            Area tabArea = new Area(tx, area.y(), tw, area.h());
            boolean sel = i == active;
            boolean hov = tabArea.contains(ctx.mouseX, ctx.mouseY);
            b.box(tabArea, sel ? Colors.RAISED : (hov ? Colors.HOVER : Colors.CHROME));
            b.centeredText(tabs[i], tabArea, sel ? Colors.ACCENT : Colors.TEXT_SECONDARY);
            if (sel) b.box(tx + 4, area.y() + area.h() - 2, tw - 8, 2, Colors.ACCENT);
        }
    }

    @Override
    public IUIElement mouseClicked(UIContext ctx) {
        if (!area.contains(ctx.mouseX, ctx.mouseY)) return null;
        int tw = area.w() / tabs.length;
        int idx = (ctx.mouseX - area.x()) / tw;
        if (idx >= 0 && idx < tabs.length && idx != active) {
            active = idx;
            if (onSwitch != null) onSwitch.accept(idx);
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
