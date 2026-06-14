package dev.minecraftapi.ui.screens;

import dev.minecraftapi.ui.elements.*;
import dev.minecraftapi.ui.framework.*;
import net.minecraft.client.MinecraftClient;

public class SettingsMenu extends UIBaseMenu {

    @Override
    public void init() {
        MinecraftClient mc = MinecraftClient.getInstance();
        int sw = mc.getWindow().getScaledWidth();
        int sh = mc.getWindow().getScaledHeight();

        int cw = Math.min(400, sw - 40);
        int ch = Math.min(240, sh - 40);
        int cx = (sw - cw) / 2;
        int cy = (sh - ch) / 2;

        UIPanel panel = new UIPanel();
        panel.area(new Area(cx, cy, cw, ch));
        panel.framed(true);

        UILabel title = new UILabel(); title.text("MinecraftAPI 设置").color(Colors.TEXT_PRIMARY);
        title.area(new Area(cx, cy + 10, cw, 30));
        panel.add(title);

        UIPanel accent = new UIPanel(); accent.bg(Colors.ACCENT);
        accent.area(new Area(cx + 10, cy + 45, cw - 20, 2));
        panel.add(accent);

        int fy = cy + 58;
        UILabel l1 = new UILabel(); l1.text("宏目录: config/minecraftapi/macros");
        l1.color(Colors.TEXT_SECONDARY).centered(false).area(new Area(cx + 10, fy, cw - 20, 22));
        panel.add(l1);

        UILabel l2 = new UILabel(); l2.text("轮询间隔: 5000ms");
        l2.color(Colors.TEXT_SECONDARY).centered(false).area(new Area(cx + 10, fy + 36, cw - 20, 22));
        panel.add(l2);

        UILabel l3 = new UILabel(); l3.text("输出格式: json / text");
        l3.color(Colors.TEXT_SECONDARY).centered(false).area(new Area(cx + 10, fy + 72, cw - 20, 22));
        panel.add(l3);

        UILabel l4 = new UILabel(); l4.text("错误日志: config/minecraftapi/error.log");
        l4.color(Colors.TEXT_MUTED).centered(false).area(new Area(cx + 10, fy + 100, cw - 20, 20));
        panel.add(l4);

        UIButton backBtn = new UIButton(); backBtn.label("返回");
        backBtn.onClick(() -> MinecraftClient.getInstance().setScreen(null));
        backBtn.area(new Area(cx + cw - 170, cy + ch - 36, 80, 24));
        panel.add(backBtn);

        UIButton saveBtn = new UIButton(); saveBtn.label("保存");
        saveBtn.onClick(() -> System.out.println("[MinecraftAPI] Saved"));
        saveBtn.area(new Area(cx + cw - 84, cy + ch - 36, 80, 24));
        panel.add(saveBtn);

        root().add(panel);
    }
}
