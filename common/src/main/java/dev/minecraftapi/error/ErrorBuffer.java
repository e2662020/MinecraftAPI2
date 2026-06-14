package dev.minecraftapi.error;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * 运行时错误缓冲区 — 环形队列，最多保留指定条数。
 */
public final class ErrorBuffer {

    private final int maxEntries;
    private final ConcurrentLinkedQueue<Entry> entries = new ConcurrentLinkedQueue<>();

    public ErrorBuffer(int maxEntries) {
        this.maxEntries = maxEntries;
    }

    public void add(String macroId, String message) {
        entries.add(new Entry(Instant.now(), macroId, message));
        while (entries.size() > maxEntries) {
            entries.poll();
        }
    }

    public List<Entry> getAll() {
        return Collections.unmodifiableList(new ArrayList<>(entries));
    }

    public void clear(String macroId) {
        entries.removeIf(e -> e.macroId.equals(macroId));
    }

    public void clearAll() {
        entries.clear();
    }

    public boolean hasErrors(String macroId) {
        return entries.stream().anyMatch(e -> e.macroId.equals(macroId));
    }

    public record Entry(Instant timestamp, String macroId, String message) {}
}
