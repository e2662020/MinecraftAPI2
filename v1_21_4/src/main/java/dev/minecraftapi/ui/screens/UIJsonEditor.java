package dev.minecraftapi.ui.screens;

import dev.minecraftapi.ui.framework.*;
import java.util.ArrayList;
import java.util.List;

/**
 * JSON 语法高亮编辑器 — 行号 + 原色高亮 + Ctrl+S 保存。
 */
public class UIJsonEditor extends UIElement {

    private final List<String> lines = new ArrayList<>();
    private int cursorLine, cursorCol;
    private int scrollLine;
    private Runnable onSave;
    private boolean focused;

    public UIJsonEditor onSave(Runnable r) { onSave = r; return this; }

    public String getText() { return String.join("\n", lines); }

    public void setText(String text) {
        lines.clear();
        if (text != null) lines.addAll(List.of(text.split("\n", -1)));
    }

    @Override
    public void render(UIContext ctx) {
        if (!visible) return;
        Batcher2D b = new Batcher2D(ctx.draw);
        b.box(area, Colors.EDITOR_BG);
        b.scissor(area.x(), area.y(), area.w(), area.h());

        int lineH = 12;
        int visibleLines = area.h() / lineH;
        for (int i = 0; i < Math.min(lines.size(), scrollLine + visibleLines); i++) {
            int li = i + scrollLine;
            if (li >= lines.size()) break;
            int y = area.y() + i * lineH;
            // line number
            String ln = String.format("%4d ", li + 1);
            b.text(ln, area.x() + 4, y + 1, Colors.TEXT_MUTED);
            // content with basic JSON highlighting
            String line = lines.get(li);
            drawHighlightedLine(b, line, area.x() + 36, y + 1);
        }

        // cursor
        if (focused) {
            int cx = area.x() + 36 + cursorCol * 6;
            int cy = area.y() + (cursorLine - scrollLine) * lineH;
            b.vLine(cx, cy, cy + lineH, Colors.TEXT_PRIMARY);
        }

        b.unScissor();
    }

    private void drawHighlightedLine(Batcher2D b, String line, int x, int y) {
        // simple: keys green, strings yellow, numbers orange, others white
        StringBuilder token = new StringBuilder();
        boolean inString = false;
        int px = x;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                if (token.length() > 0) { b.text(token.toString(), px, y, Colors.TEXT_PRIMARY); px += token.length() * 6; token.setLength(0); }
                inString = !inString;
                if (inString) token.append('"');
                else { token.append('"'); int col = inString ? Colors.ACCENT : Colors.SUCCESS;
                    b.text(token.toString(), px, y, col); px += token.length() * 6; token.setLength(0); }
            } else if (inString) {
                token.append(c);
            } else if (c == ':' || c == ',' || c == '{' || c == '}' || c == '[' || c == ']') {
                if (token.length() > 0) { b.text(token.toString(), px, y, Colors.TEXT_PRIMARY); px += token.length() * 6; token.setLength(0); }
                b.text(String.valueOf(c), px, y, Colors.TEXT_MUTED); px += 6;
            } else if (Character.isDigit(c) || c == '-' || c == '.') {
                token.append(c);
            } else if (c == ' ') {
                if (token.length() > 0) {
                    boolean isNum = token.chars().allMatch(ch -> Character.isDigit(ch) || ch == '.' || ch == '-');
                    b.text(token.toString(), px, y, isNum ? 0xFF_D19A66 : Colors.TEXT_PRIMARY);
                    px += token.length() * 6; token.setLength(0);
                }
                px += 6;
            } else { token.append(c); }
        }
        if (token.length() > 0) b.text(token.toString(), px, y, Colors.TEXT_PRIMARY);
    }

    @Override
    public IUIElement mouseClicked(UIContext ctx) {
        focused = area.contains(ctx.mouseX, ctx.mouseY);
        if (focused) {
            int lineH = 12;
            cursorLine = Math.min(lines.size(), scrollLine + (ctx.mouseY - area.y()) / lineH);
            cursorCol = Math.max(0, (ctx.mouseX - area.x() - 36) / 6);
            return this;
        }
        return null;
    }

    @Override
    public IUIElement keyPressed(UIContext ctx) {
        if (!focused) return null;
        // Ctrl+S save
        if (ctx.keyCode == 83 && hasCtrl()) { if (onSave != null) onSave.run(); return this; }
        if (ctx.keyCode == 265) { cursorLine = Math.max(0, cursorLine - 1); return this; } // Up
        if (ctx.keyCode == 264) { cursorLine = Math.min(lines.size(), cursorLine + 1); return this; } // Down
        if (ctx.keyCode == 263) { cursorCol = Math.max(0, cursorCol - 1); return this; } // Left
        if (ctx.keyCode == 262) { cursorCol++; return this; } // Right
        if (ctx.keyCode == 259 && cursorCol > 0) { // Backspace
            String l = lines.get(cursorLine);
            lines.set(cursorLine, l.substring(0, cursorCol - 1) + l.substring(cursorCol));
            cursorCol--;
            return this;
        }
        if (ctx.keyCode == 261) { // Delete
            if (cursorCol < lines.get(cursorLine).length()) {
                String l = lines.get(cursorLine);
                lines.set(cursorLine, l.substring(0, cursorCol) + l.substring(cursorCol + 1));
            }
            return this;
        }
        if (ctx.keyCode == 257) { // Enter
            String before = lines.get(cursorLine).substring(0, cursorCol);
            String after = lines.get(cursorLine).substring(cursorCol);
            lines.set(cursorLine, before);
            lines.add(cursorLine + 1, after);
            cursorLine++; cursorCol = 0;
            return this;
        }
        return null;
    }

    @Override
    public IUIElement charTyped(UIContext ctx) {
        if (!focused || ctx.charTyped < 32) return null;
        while (lines.size() <= cursorLine) lines.add("");
        String l = lines.get(cursorLine);
        lines.set(cursorLine, l.substring(0, cursorCol) + ctx.charTyped + l.substring(cursorCol));
        cursorCol++;
        return this;
    }

    private static boolean hasCtrl() {
        return java.awt.Toolkit.getDefaultToolkit().getLockingKeyState(java.awt.event.KeyEvent.VK_CONTROL);
    }

    @Override public IUIElement mouseReleased(UIContext ctx) { return null; }
    @Override public IUIElement mouseScrolled(UIContext ctx) { scrollLine = Math.max(0, scrollLine + (ctx.keyCode == 265 ? -1 : 1)); return null; }
    @Override public void mouseMoved(UIContext ctx) {}
}
