package dev.minecraftapi.ui.elements;

import dev.minecraftapi.ui.framework.*;

public class UIToggle extends UIElement {
    private boolean state;
    private String label = "";
    private Runnable onToggle;
    private int onColor = Colors.ACCENT, offColor = Colors.DEEP;

    public UIToggle state(boolean s) { state = s; return this; }
    public boolean state() { return state; }
    public UIToggle label(String l) { label = l; return this; }
    public UIToggle onToggle(Runnable r) { onToggle = r; return this; }

    @Override
    public void render(UIContext ctx) {
        if (!visible) return;
        Batcher2D b = new Batcher2D(ctx.draw);
        // toggle track
        b.box(area.x() + 4, area.y() + 8, 20, 8, state ? onColor : offColor);
        // toggle knob
        int kx = state ? area.x() + 16 : area.x() + 4;
        b.box(kx, area.y() + 5, 14, 14, state ? onColor : Colors.TEXT_MUTED);
        // label
        b.text(label, area.x() + 28, area.y() + 4, Colors.TEXT_SECONDARY);
    }

    @Override
    public IUIElement mouseClicked(UIContext ctx) {
        if (area.contains(ctx.mouseX, ctx.mouseY)) {
            state = !state;
            if (onToggle != null) onToggle.run();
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
