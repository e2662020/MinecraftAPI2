package dev.minecraftapi.output;

import dev.minecraftapi.macro.Macro.ActionItem;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 输出管理器 — 管理 WebSocket 连接池，调度所有输出 action。
 */
public final class OutputManager {

    private final HttpClient httpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(10))
        .build();

    private final Map<String, WebSocket> wsPool = new ConcurrentHashMap<>();

    // ==================== 调度入口 ====================

    /** 执行一条 action */
    public void execute(ActionItem action, String formattedData) {
        if (action == null) return;
        try {
            switch (action.type()) {
                case "output.file"       -> writeFile(action, formattedData);
                case "output.table"      -> writeTable(action, formattedData);
                case "output.websocket"  -> sendWs(action, formattedData);
                case "output.api"        -> sendApi(action, formattedData);
            }
        } catch (Exception e) {
            System.err.println("[MinecraftAPI] Output error [" + action.type() + "]: " + e.getMessage());
        }
    }

    // ==================== File ====================

    private void writeFile(ActionItem a, String data) throws IOException {
        Path path = Path.of(a.path());
        Files.createDirectories(path.getParent());
        if ("overwrite".equals(a.mode())) {
            Files.writeString(path, data);
        } else {
            Files.writeString(path, data + System.lineSeparator(),
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        }
    }

    // ==================== Table (CSV) ====================

    private void writeTable(ActionItem a, String data) throws IOException {
        // data 是逗号分隔的列值：val1,val2,val3
        Path path = Path.of(a.path());
        Files.createDirectories(path.getParent());

        if ("upsert".equals(a.operation()) && Files.exists(path)) {
            String key = a.key();
            if (key == null || a.columns() == null || a.columns().isEmpty()) {
                Files.writeString(path, data + System.lineSeparator(),
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
                return;
            }
            try {
                upsertRow(path, a, data);
            } catch (Exception e) {
                Files.writeString(path, data + System.lineSeparator(),
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            }
        } else {
            // 首行写 header
            if (a.columns() != null && !Files.exists(path)) {
                Files.writeString(path, String.join(",", a.columns()) + System.lineSeparator());
            }
            Files.writeString(path, data + System.lineSeparator(),
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        }
    }

    private void upsertRow(Path path, ActionItem a, String newRow) throws IOException {
        int keyIndex = a.columns().indexOf(a.key());
        if (keyIndex < 0) return; // key 列不存在，fallback 到 append

        List<String> lines = Files.readAllLines(path);
        String newKey = newRow.split(",", -1)[keyIndex].trim();

        boolean replaced = false;
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line.isBlank() || line.startsWith("﻿")) continue;
            String[] parts = line.split(",", -1);
            if (keyIndex < parts.length && parts[keyIndex].trim().equals(newKey)) {
                lines.set(i, newRow);
                replaced = true;
                break;
            }
        }
        if (!replaced) lines.add(newRow);
        Files.write(path, lines);
    }

    // ==================== WebSocket ====================

    private void sendWs(ActionItem a, String data) {
        WebSocket ws = wsPool.computeIfAbsent(a.url(), url -> connectWs(url));
        if (ws != null) {
            ws.sendText(data, true);
        }
    }

    private WebSocket connectWs(String url) {
        try {
            return httpClient.newWebSocketBuilder()
                .buildAsync(URI.create(url), new WebSocket.Listener() {})
                .get(5, java.util.concurrent.TimeUnit.SECONDS);
        } catch (Exception e) {
            System.err.println("[MinecraftAPI] WebSocket connect failed: " + e.getMessage());
            wsPool.remove(url);
            return null;
        }
    }

    // ==================== HTTP API ====================

    private void sendApi(ActionItem a, String data) {
        String method = a.method() != null ? a.method() : "POST";
        var builder = HttpRequest.newBuilder()
            .uri(URI.create(a.url()))
            .timeout(Duration.ofSeconds(15));

        // headers
        if (a.headers() != null) {
            for (var h : a.headers()) {
                builder.header(h.name(), h.value());
            }
        }

        // body
        if (!method.equals("GET") && !method.equals("DELETE")) {
            builder.header("Content-Type", "application/json")
                   .method(method, HttpRequest.BodyPublishers.ofString(data));
        } else {
            builder.method(method, HttpRequest.BodyPublishers.noBody());
        }

        httpClient.sendAsync(builder.build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
            .thenAccept(resp -> {
                if (resp.statusCode() >= 400) {
                    System.err.println("[MinecraftAPI] API " + a.url() +
                        " returned " + resp.statusCode());
                }
            })
            .exceptionally(ex -> {
                System.err.println("[MinecraftAPI] API error: " + ex.getMessage());
                return null;
            });
    }

    /** 关闭所有连接 */
    public void shutdown() {
        wsPool.forEach((url, ws) -> ws.sendClose(1000, "shutdown"));
        wsPool.clear();
    }
}
