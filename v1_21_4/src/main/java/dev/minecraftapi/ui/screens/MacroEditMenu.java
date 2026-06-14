package dev.minecraftapi.ui.screens;

import dev.minecraftapi.engine.MacroEngine;
import dev.minecraftapi.macro.Macro;
import dev.minecraftapi.ui.elements.*;
import dev.minecraftapi.ui.framework.*;
import dev.minecraftapi.ui.notifications.UINotifications;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

public class MacroEditMenu extends UIBaseMenu {

    private static final int SW = 160, HH = 36, TH = 28;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private UIMacroListSidebar sidebar;
    private UITabBar tabBar;
    private UIJsonEditor jsonEditor;
    private UIStepEditor stepEditor;
    private UINotifications notifications;
    private String selectedId;

    @Override
    public void init() {
        notifications = new UINotifications();
        notifications.area(new Area(SW + 10, 4, 300, 160));
        root().add(notifications);

        sidebar = new UIMacroListSidebar();
        sidebar.area(new Area(0, 0, SW, 480));
        sidebar.onSelect(this::select).onNew(this::newMacro).onDelete(this::deleteMacro);
        sidebar.refresh();
        root().add(sidebar);

        UIPanel header = new UIPanel(); header.bg(Colors.CHROME);
        header.area(new Area(SW, 0, 640 - SW, HH));

        UIButton saveBtn = new UIButton(); saveBtn.label("保存");
        saveBtn.onClick(this::save); saveBtn.area(new Area(570, 4, 50, 28));
        header.add(saveBtn);

        UIButton closeBtn = new UIButton(); closeBtn.label("关闭");
        closeBtn.onClick(() -> net.minecraft.client.MinecraftClient.getInstance().setScreen(null));
        closeBtn.area(new Area(510, 4, 50, 28));
        header.add(closeBtn);
        root().add(header);

        tabBar = new UITabBar(new String[]{"文本编辑", "图形编辑"}, this::switchTab);
        tabBar.area(new Area(SW, HH, 640 - SW, TH));
        root().add(tabBar);

        int ey = HH + TH, eh = 480 - ey, ew = 640 - SW - 4;
        jsonEditor = new UIJsonEditor();
        jsonEditor.area(new Area(SW + 2, ey, ew, eh));
        jsonEditor.onSave(this::save);
        root().add(jsonEditor);

        stepEditor = new UIStepEditor();
        stepEditor.area(new Area(SW + 2, ey, ew, eh));
    }

    private void select(String id) {
        selectedId = id;
        Macro m = MacroEngine.getInstance().registry().get(id);
        if (m == null) return;
        jsonEditor.setText(GSON.toJson(m));
        stepEditor.clearAll();
        if (m.triggers() != null && m.triggers().conditions() != null)
            m.triggers().conditions().forEach(stepEditor::addCondition);
        if (m.actions() != null)
            m.actions().forEach(a -> stepEditor.addAction(
                a.type() + (a.template() != null ? ": " + a.template() : "")));
    }

    private void newMacro() {
        Macro m = new Macro(); m.setId("new-" + System.currentTimeMillis());
        m.setName("新建宏"); m.setEnabled(true);
        MacroEngine.getInstance().registry().put(m);
        sidebar.refresh(); select(m.id());
    }

    private void deleteMacro() {
        if (selectedId == null) return;
        MacroEngine.getInstance().registry().remove(selectedId);
        sidebar.refresh(); selectedId = null; jsonEditor.setText("");
        notifications.ok("已删除");
    }

    private void save() {
        if (selectedId == null) return;
        try {
            Macro m = GSON.fromJson(jsonEditor.getText(), Macro.class);
            MacroEngine.getInstance().registry().put(m);
            sidebar.refresh(); notifications.ok("已保存");
        } catch (Exception e) {
            notifications.err("JSON 错误: " + e.getMessage());
        }
    }

    private void switchTab(int idx) {
        root().remove(jsonEditor); root().remove(stepEditor);
        root().add(idx == 0 ? jsonEditor : stepEditor);
    }

    @Override public void onClose() { MacroEngine.getInstance().shutdown(); }

    public static void open() { UIScreen.open(new MacroEditMenu()); }
}
