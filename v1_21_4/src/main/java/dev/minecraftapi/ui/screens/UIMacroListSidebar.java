package dev.minecraftapi.ui.screens;

import dev.minecraftapi.engine.MacroEngine;
import dev.minecraftapi.macro.Macro;
import dev.minecraftapi.ui.elements.*;
import dev.minecraftapi.ui.framework.*;
import java.util.*;
import java.util.function.Consumer;

public class UIMacroListSidebar extends UIElement {

    private final List<Macro> macros = new ArrayList<>();
    private int selected = -1;
    private Consumer<String> onSelect;
    private Runnable onNew, onDelete;
    private int scroll;

    public UIMacroListSidebar onSelect(Consumer<String> s) { onSelect = s; return this; }
    public UIMacroListSidebar onNew(Runnable r) { onNew = r; return this; }
    public UIMacroListSidebar onDelete(Runnable r) { onDelete = r; return this; }

    public void refresh() {
        macros.clear();
        macros.addAll(MacroEngine.getInstance().registry().all());
    }

    @Override
    public void render(UIContext ctx) {
        if (!visible) return;
        Batcher2D b = new Batcher2D(ctx.draw);
        b.box(area, Colors.CHROME);
        b.scissor(area.x(), area.y(), area.w(), area.h());

        int iy = area.y() + 4 - scroll;
        for (int i = 0; i < macros.size(); i++) {
            Macro m = macros.get(i);
            Area row = new Area(area.x() + 4, iy, area.w() - 8, 28);
            boolean sel = i == selected;
            boolean hov = row.contains(ctx.mouseX, ctx.mouseY);

            if (sel) b.box(row, 0x30_0DBF76);
            else if (hov) b.box(row, Colors.HOVER);

            int dotColor = m.enabled() ? Colors.ACCENT : Colors.TEXT_MUTED;
            b.text("●", area.x() + 8, iy + 6, dotColor);
            b.text(m.name(), area.x() + 24, iy + 6, sel ? Colors.ACCENT : Colors.TEXT_SECONDARY);

            iy += 30;
        }
        b.unScissor();

        // bottom buttons
        Area newBtn = new Area(area.x() + 4, area.y() + area.h() - 24, 60, 20);
        Area delBtn = new Area(area.x() + 68, area.y() + area.h() - 24, 60, 20);
        b.box(newBtn, newBtn.contains(ctx.mouseX, ctx.mouseY) ? Colors.ACCENT : Colors.RAISED);
        b.centeredText("+ 新建", newBtn, Colors.TEXT_PRIMARY);
        b.box(delBtn, delBtn.contains(ctx.mouseX, ctx.mouseY) ? Colors.DANGER : Colors.RAISED);
        b.centeredText("删除", delBtn, Colors.TEXT_PRIMARY);
    }

    @Override
    public IUIElement mouseClicked(UIContext ctx) {
        if (!area.contains(ctx.mouseX, ctx.mouseY)) return null;
        // check bottom buttons
        Area newBtn = new Area(area.x() + 4, area.y() + area.h() - 24, 60, 20);
        Area delBtn = new Area(area.x() + 68, area.y() + area.h() - 24, 60, 20);
        if (newBtn.contains(ctx.mouseX, ctx.mouseY) && onNew != null) { onNew.run(); return this; }
        if (delBtn.contains(ctx.mouseX, ctx.mouseY) && onDelete != null) { onDelete.run(); return this; }
        // select
        int idx = (ctx.mouseY - area.y() + scroll - 4) / 30;
        if (idx >= 0 && idx < macros.size()) {
            selected = idx;
            if (onSelect != null) onSelect.accept(macros.get(idx).id());
            return this;
        }
        return null;
    }

    @Override public IUIElement mouseReleased(UIContext ctx) { return null; }
    @Override public IUIElement keyPressed(UIContext ctx) { return null; }
    @Override public IUIElement charTyped(UIContext ctx) { return null; }
    @Override public IUIElement mouseScrolled(UIContext ctx) { scroll = Math.max(0, scroll + 20); return null; }
    @Override public void mouseMoved(UIContext ctx) {}
}
