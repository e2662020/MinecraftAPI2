package dev.minecraftapi;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import dev.minecraftapi.engine.MacroEngine;
import dev.minecraftapi.event.ChatEvent;
import dev.minecraftapi.event.PlayerInfoSnapshot;
import dev.minecraftapi.ui.screens.MacroEditMenu;
import dev.minecraftapi.ui.screens.SettingsMenu;
import dev.minecraftapi.ui.framework.UIScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.world.World;
import org.lwjgl.glfw.GLFW;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class MinecraftAPIClient implements ClientModInitializer {

    private static MacroEngine engine;

    @Override
    public void onInitializeClient() {
        engine = MacroEngine.getInstance();
        Path gd = MinecraftClient.getInstance().runDirectory.toPath();
        engine.initialize(gd.resolve("config/minecraftapi/macros"));

        ClientReceiveMessageEvents.GAME.register(this::onMsg);
        ClientTickEvents.START_CLIENT_TICK.register(this::onTick);

        try {
            KeyBinding kbEdit = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.minecraftapi.macro_editor", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_F7,
                "key.category.minecraftapi"));
            KeyBinding kbSet = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.minecraftapi.settings", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_F8,
                "key.category.minecraftapi"));
            ClientTickEvents.END_CLIENT_TICK.register(cl -> {
                if (cl.currentScreen == null) {
                    while (kbEdit.wasPressed()) MacroEditMenu.open();
                    while (kbSet.wasPressed()) UIScreen.open(new SettingsMenu());
                }
            });
        } catch (Exception e) {
            System.err.println("[MinecraftAPI] KeyBinding registration failed: " + e.getMessage());
        }

        startErrorLog();
        System.out.println("[MinecraftAPI] v1.0.0 — MC 1.21.4");
    }

    private void startErrorLog() {
        new Thread(() -> {
            while (true) {
                try { Thread.sleep(30000); } catch (InterruptedException e) { break; }
                try {
                    var errs = engine.errorBuffer().getAll();
                    if (errs.isEmpty()) continue;
                    Path f = MinecraftClient.getInstance().runDirectory.toPath()
                        .resolve("config/minecraftapi/error.log");
                    StringBuilder sb = new StringBuilder();
                    for (var e : errs)
                        sb.append(String.format("[%s] %s %s%n", e.timestamp(), e.macroId(), e.message()));
                    Files.writeString(f, sb.toString());
                } catch (Exception ignored) {}
            }
        }, "MinecraftAPI-error").start();
    }

    private void onMsg(Text text, boolean overlay) {
        if (engine == null) return;
        engine.onChat(new ChatEvent(Instant.now(), ChatEvent.SYSTEM_PLAYER, "", text.getString(), text.getString()));
    }

    private void onTick(MinecraftClient client) {
        if (engine == null || client.player == null) return;
        ClientPlayerEntity p = client.player;
        World w = client.world;
        List<String> ef = new ArrayList<>();
        try {
            p.getActiveStatusEffects().forEach((e, i) -> ef.add(e.getIdAsString()));
        } catch (Exception ignored) {}

        engine.playerPollTick(new PlayerInfoSnapshot(Instant.now(),
            p.getName().getString(), "", p.getHealth(), p.getMaxHealth(), p.getArmor(), 0f,
            p.getHungerManager().getFoodLevel(), p.getHungerManager().getSaturationLevel(),
            p.experienceLevel, p.experienceProgress,
            ef, p.getX(), p.getY(), p.getZ(),
            w != null ? w.getRegistryKey().getValue().toString() : "unknown"));
    }

    public static MacroEngine getEngine() { return engine; }
}
