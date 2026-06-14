package dev.minecraftapi.macro;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * 宏加载器 — 从目录加载 JSON 宏文件，支持 WatchService 热加载。
 */
public final class MacroLoader {

    private static final Gson GSON = new GsonBuilder().create();
    private static final String EXT = ".json";

    private final Path macrosDir;
    private final Consumer<String> onChange;

    private WatchService watcher;

    public MacroLoader(Path macrosDir, Consumer<String> onChange) {
        this.macrosDir = macrosDir;
        this.onChange = onChange;
        ensureDir();
    }

    private void ensureDir() {
        try {
            Files.createDirectories(macrosDir);
        } catch (IOException e) {
            throw new RuntimeException("Cannot create macros dir: " + macrosDir, e);
        }
    }

    /** 加载所有宏文件 */
    public List<Macro> loadAll() {
        List<Macro> macros = new ArrayList<>();
        try (var dir = Files.newDirectoryStream(macrosDir, "*" + EXT)) {
            for (Path file : dir) {
                try {
                    Macro m = loadOne(file);
                    macros.add(m);
                } catch (Exception e) {
                    System.err.println("[MinecraftAPI] Failed to load " + file + ": " + e.getMessage());
                }
            }
        } catch (IOException e) {
            System.err.println("[MinecraftAPI] Failed to list macros dir: " + e.getMessage());
        }
        return macros;
    }

    /** 加载单个宏文件 */
    public Macro loadOne(Path file) throws IOException {
        String json = Files.readString(file);
        return GSON.fromJson(json, Macro.class);
    }

    /** 保存单个宏 */
    public void save(Macro macro, String originalId) throws IOException {
        // 如果 id 变了，删除旧文件
        String newId = macro.id();
        if (originalId != null && !originalId.equals(newId)) {
            Path oldFile = macrosDir.resolve(originalId + EXT);
            Files.deleteIfExists(oldFile);
        }

        Path file = macrosDir.resolve(newId + EXT);
        String json = GSON.toJson(macro);
        Files.writeString(file, json);
    }

    /** 删除宏 */
    public boolean delete(String id) throws IOException {
        return Files.deleteIfExists(macrosDir.resolve(id + EXT));
    }

    /** 启动 WatchService 监听（异步） */
    public void startWatching() {
        try {
            watcher = FileSystems.getDefault().newWatchService();
            macrosDir.register(watcher,
                StandardWatchEventKinds.ENTRY_CREATE,
                StandardWatchEventKinds.ENTRY_MODIFY,
                StandardWatchEventKinds.ENTRY_DELETE);

            Thread thread = new Thread(this::watchLoop, "MinecraftAPI-watcher");
            thread.setDaemon(true);
            thread.start();
        } catch (IOException e) {
            System.err.println("[MinecraftAPI] WatchService failed: " + e.getMessage());
        }
    }

    private void watchLoop() {
        try {
            while (!Thread.currentThread().isInterrupted()) {
                var key = watcher.take();
                for (var event : key.pollEvents()) {
                    Path changed = (Path) event.context();
                    if (changed.toString().endsWith(EXT)) {
                        // 防抖：同一文件可能收到多个事件
                        onChange.accept(changed.toString());
                    }
                }
                key.reset();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** 停止监听 */
    public void stopWatching() {
        if (watcher != null) {
            try {
                watcher.close();
            } catch (IOException ignored) {}
        }
    }
}
