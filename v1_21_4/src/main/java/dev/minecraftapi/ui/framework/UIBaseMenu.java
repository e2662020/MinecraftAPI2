package dev.minecraftapi.ui.framework;

public abstract class UIBaseMenu {

    protected final UIPanelRoot root = new UIPanelRoot();

    public UIElement root() { return root; }
    public void init() {}

    public void render(UIContext ctx) { root.render(ctx); }
    public void mouseClicked(UIContext ctx) { root.mouseClicked(ctx); }
    public void mouseReleased(UIContext ctx) { root.mouseReleased(ctx); }
    public void keyPressed(UIContext ctx) { root.keyPressed(ctx); }
    public void charTyped(UIContext ctx) { root.charTyped(ctx); }
    public void mouseScrolled(UIContext ctx) { root.mouseScrolled(ctx); }
    public void mouseMoved(UIContext ctx) { root.mouseMoved(ctx); }
    public void onClose() {}

    static final class UIPanelRoot extends UIElement {
        @Override public void render(UIContext ctx) {
            if (!visible) return;
            for (UIElement child : children()) {
                if (child.visible) child.render(ctx);
            }
        }
    }
}
