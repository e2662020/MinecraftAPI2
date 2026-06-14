package dev.minecraftapi.ui.notifications;

import dev.minecraftapi.ui.framework.*;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * 右上角弹出式通知队列。
 */
public class UINotifications extends UIElement {

    private final ConcurrentLinkedQueue<Notification> queue = new ConcurrentLinkedQueue<>();

    private static final int MAX = 5;
    private static final int DURATION_MS = 4000;
    private static final int NOTIF_H = 32;

    public void push(String message, int color) {
        queue.add(new Notification(message, color, System.currentTimeMillis()));
        while (queue.size() > MAX) queue.poll();
    }

    public void ok(String msg) { push(msg, Colors.SUCCESS); }
    public void err(String msg) { push(msg, Colors.DANGER); }
    public void info(String msg) { push(msg, Colors.TEXT_SECONDARY); }

    @Override
    public void render(UIContext ctx) {
        long now = System.currentTimeMillis();
        queue.removeIf(n -> now - n.time > DURATION_MS);

        Batcher2D b = new Batcher2D(ctx.draw);
        int i = 0;
        for (Notification n : queue) {
            int y = area.y() + i * (NOTIF_H + 4);
            int alpha = (int)(255 * Math.max(0, Math.min(1, (DURATION_MS - (now - n.time)) / 500.0)));
            int color = (alpha << 24) | (n.color & 0x00FFFFFF);
            int tw = b.textWidth(n.message) + 16;
            int x = area.x() + area.w() - tw - 4;
            b.box(x, y, tw, NOTIF_H, (alpha / 2 << 24) | (Colors.DEEP & 0x00FFFFFF));
            b.text(n.message, x + 8, y + 8, color);
            i++;
        }
    }

    @Override public IUIElement mouseClicked(UIContext ctx) { return null; }
    @Override public IUIElement mouseReleased(UIContext ctx) { return null; }
    @Override public IUIElement keyPressed(UIContext ctx) { return null; }
    @Override public IUIElement charTyped(UIContext ctx) { return null; }
    @Override public IUIElement mouseScrolled(UIContext ctx) { return null; }
    @Override public void mouseMoved(UIContext ctx) {}

    private record Notification(String message, int color, long time) {}
}
