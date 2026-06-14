package dev.minecraftapi;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import dev.minecraftapi.engine.MacroEngine;
import dev.minecraftapi.event.ChatEvent;
import dev.minecraftapi.event.PlayerInfoSnapshot;
import dev.minecraftapi.macro.Macro;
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
    private static KeyBinding keyMacroEditor;
    private static KeyBinding keySettings;
    private static boolean errorLogRunning;

    @Override
    public void onInitializeClient() {
        engine = MacroEngine.getInstance();

        Path gameDir = MinecraftClient.getInstance().runDirectory.toPath();
        Path macrosDir = gameDir.resolve("config/minecraftapi/macros");
        engine.initialize(macrosDir);

        // 聊天事件
        ClientReceiveMessageEvents.GAME.register(this::onGameMessage);
        ClientReceiveMessageEvents.CHAT.register((m, s, p, params, t) -> onGameMessage(m, false));
        ClientReceiveMessageEvents.SYSTEM.register((m, overlay) -> onGameMessage(m, overlay));

        // 玩家轮询
        ClientTickEvents.START_CLIENT_TICK.register(this::onClientTick);

        // 按键绑定 F7/F8
        keyMacroEditor = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.minecraftapi.macro_editor", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_F7,
            "key.category.minecraftapi"));
        keySettings = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.minecraftapi.settings", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_F8,
            "key.category.minecraftapi"));

        // 按键处理
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            boolean canOpen = client.currentScreen == null
                || client.currentScreen instanceof net.minecraft.client.gui.screen.TitleScreen;
            if (canOpen) {
                while (keyMacroEditor.wasPressed()) MacroEditMenu.open();
                while (keySettings.wasPressed()) UIScreen.open(new SettingsMenu());
            }
        });

        // 聊天指令
        registerCommands();

        // 定时写 error.log
        if (!errorLogRunning) {
            errorLogRunning = true;
            new Thread(this::errorLogLoop, "MinecraftAPI-error-log").start();
        }

        System.out.println("[MinecraftAPI] Initialized v1.0.0");
    }

    private void registerCommands() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(ClientCommandManager.literal("macro")
                .executes(ctx -> {
                    ctx.sendFeedback(Text.literal(
                        "§aMinecraftAPI §7/edit §rs | §7/settings §rs | §7/reload §rs | §7/toggle-all §rs | §7/toggle <id>"));
                    return 1;
                })
                .then(ClientCommandManager.literal("edit").executes(ctx -> {
                    MacroEditMenu.open(); return 1;
                }))
                .then(ClientCommandManager.literal("settings").executes(ctx -> {
                    UIScreen.open(new SettingsMenu()); return 1;
                }))
                .then(ClientCommandManager.literal("reload").executes(ctx -> {
                    engine.reloadAll();
                    ctx.sendFeedback(Text.literal("§a已重载 " + engine.registry().size() + " 个宏"));
                    return 1;
                }))
                .then(ClientCommandManager.literal("toggle-all").executes(ctx -> {
                    boolean anyOn = !engine.registry().enabled().isEmpty();
                    if (anyOn) engine.registry().disableAll();
                    else engine.registry().enableAll();
                    ctx.sendFeedback(Text.literal(anyOn ? "§6已全部禁用" : "§a已全部启用"));
                    return 1;
                }))
                .then(ClientCommandManager.literal("toggle")
                    .then(ClientCommandManager.argument("id", net.minecraft.command.argument.TextArgumentType.text())
                        .executes(ctx -> {
                            String id = ctx.getArgument("id", net.minecraft.text.Text.class).getString();
                            Macro m = engine.registry().get(id);
                            if (m == null) { ctx.sendFeedback(Text.literal("§c宏不存在: " + id)); return 0; }
                            m.setEnabled(!m.enabled());
                            ctx.sendFeedback(Text.literal("§a" + m.name() + (m.enabled() ? " 已启用" : " 已禁用")));
                            return 1;
                        }))
                )
            );
        });
    }

    private void errorLogLoop() {
        while (true) {
            try { Thread.sleep(30000); } catch (InterruptedException e) { break; }
            writeErrors();
        }
    }

    private void writeErrors() {
        try {
            Path gameDir = MinecraftClient.getInstance().runDirectory.toPath();
            Path logFile = gameDir.resolve("config/minecraftapi/error.log");
            var errors = engine.errorBuffer().getAll();
            if (errors.isEmpty()) return;
            StringBuilder sb = new StringBuilder();
            for (var e : errors) {
                sb.append(String.format("[%s] [%s] %s%n", e.timestamp(), e.macroId(), e.message()));
            }
            Files.writeString(logFile, sb.toString());
        } catch (Exception ignored) {}
    }

    private void onGameMessage(Text message, boolean overlay) {
        if (engine == null) return;
        String plain = message.getString();
        engine.onChat(new ChatEvent(Instant.now(), ChatEvent.SYSTEM_PLAYER, "", plain, plain));
    }

    private void onClientTick(MinecraftClient client) {
        if (engine == null || client.player == null) return;
        ClientPlayerEntity player = client.player;
        World world = client.world;
        String dim = world != null ? world.getRegistryKey().getValue().toString() : "unknown";

        List<String> effects = new ArrayList<>();
        player.getActiveStatusEffects().forEach((effect, inst) ->
            effects.add(effect.getIdAsString()));

        PlayerInfoSnapshot snap = new PlayerInfoSnapshot(
            Instant.now(), player.getName().getString(), player.getUuidAsString(),
            player.getHealth(), player.getMaxHealth(), player.getArmor(), 0.0f,
            player.getHungerManager().getFoodLevel(),
            player.getHungerManager().getSaturationLevel(),
            player.experienceLevel, player.experienceProgress,
            effects, player.getX(), player.getY(), player.getZ(), dim
        );
        engine.playerPollTick(snap);
    }

    public static MacroEngine getEngine() { return engine; }
}
