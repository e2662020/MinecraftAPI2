package dev.minecraftapi.ui.screens;

import dev.minecraftapi.ui.elements.*;
import dev.minecraftapi.ui.framework.*;
import java.util.*;

public class UIStepEditor extends UIElement {

    private final List<String> conditions = new ArrayList<>();
    private final List<String> actions = new ArrayList<>();

    public void addCondition(String c) { conditions.add(c); }
    public void addAction(String a) { actions.add(a); }
    public void clearAll() { conditions.clear(); actions.clear(); }

    @Override
    public void render(UIContext ctx) {
        if (!visible) return;
        Batcher2D b = new Batcher2D(ctx.draw);
        b.box(area, Colors.EDITOR_BG);

        int y = area.y() + 4;
        b.text("触发条件", area.x() + 8, y, Colors.ACCENT); y += 18;
        for (int i = 0; i < conditions.size(); i++) {
            b.text("  " + (i + 1) + ". " + conditions.get(i), area.x() + 12, y, Colors.TEXT_SECONDARY);
            y += 16;
        }
        y += 8;
        b.hLine(area.x() + 8, area.x() + area.w() - 8, y, Colors.DIVIDER); y += 8;
        b.text("行动列表", area.x() + 8, y, Colors.SUCCESS); y += 18;
        for (int i = 0; i < actions.size(); i++) {
            b.text("  " + (i + 1) + ". " + actions.get(i), area.x() + 12, y, Colors.TEXT_SECONDARY);
            y += 16;
        }
    }

    @Override public IUIElement mouseClicked(UIContext ctx) { return null; }
    @Override public IUIElement mouseReleased(UIContext ctx) { return null; }
    @Override public IUIElement keyPressed(UIContext ctx) { return null; }
    @Override public IUIElement charTyped(UIContext ctx) { return null; }
    @Override public IUIElement mouseScrolled(UIContext ctx) { return null; }
    @Override public void mouseMoved(UIContext ctx) {}
}
