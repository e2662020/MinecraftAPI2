package dev.minecraftapi.ui.framework;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public abstract class UIElement implements IUIElement {

    protected Area area = Area.ZERO;
    protected UIElement parent;
    protected final List<UIElement> children = new ArrayList<>();
    protected EventPropagation propagation = EventPropagation.PASS;
    protected boolean visible = true;

    public void area(Area a) { this.area = a; }
    @Override public Area area() { return area; }

    public UIElement parent() { return parent; }
    public List<UIElement> children() { return Collections.unmodifiableList(children); }

    public UIElement add(UIElement child) {
        children.add(child);
        child.parent = this;
        return child;
    }

    public void remove(UIElement child) {
        children.remove(child);
        child.parent = null;
    }

    public void clear() { children.clear(); }

    @Override
    public IUIElement mouseClicked(UIContext ctx) {
        return dispatch(ctx, (e, c) -> e.mouseClicked(c));
    }

    @Override
    public IUIElement mouseReleased(UIContext ctx) {
        return dispatch(ctx, (e, c) -> e.mouseReleased(c));
    }

    @Override
    public IUIElement keyPressed(UIContext ctx) {
        return dispatch(ctx, (e, c) -> e.keyPressed(c));
    }

    @Override
    public IUIElement charTyped(UIContext ctx) {
        return dispatch(ctx, (e, c) -> e.charTyped(c));
    }

    @Override
    public IUIElement mouseScrolled(UIContext ctx) {
        return dispatch(ctx, (e, c) -> e.mouseScrolled(c));
    }

    @Override
    public void mouseMoved(UIContext ctx) {
        for (int i = children.size() - 1; i >= 0; i--) {
            children.get(i).mouseMoved(ctx);
        }
    }

    protected IUIElement dispatch(UIContext ctx, ElementHandler handler) {
        if (!visible) return null;
        for (int i = children.size() - 1; i >= 0; i--) {
            UIElement child = children.get(i);
            if (!child.visible) continue;
            if (propagation != EventPropagation.BLOCK
                && !child.area().contains(ctx.mouseX, ctx.mouseY)) continue;
            IUIElement result = handler.handle(child, ctx);
            if (result != null) {
                if (child.propagation == EventPropagation.BLOCK) return result;
                if (child.propagation == EventPropagation.BLOCK_INSIDE
                    && child.area().contains(ctx.mouseX, ctx.mouseY)) return result;
                return result;
            }
        }
        return null;
    }

    @FunctionalInterface
    protected interface ElementHandler {
        IUIElement handle(UIElement e, UIContext ctx);
    }
}
