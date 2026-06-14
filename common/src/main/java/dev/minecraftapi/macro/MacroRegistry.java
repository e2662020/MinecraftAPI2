package dev.minecraftapi.macro;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 宏注册表 — 内存中所有已加载宏的注册。
 */
public final class MacroRegistry {

    private final Map<String, Macro> macros = new ConcurrentHashMap<>();

    /** 全量替换（热加载时使用） */
    public void replaceAll(Collection<Macro> loaded) {
        macros.clear();
        for (Macro m : loaded) {
            if (m.id() != null) {
                macros.put(m.id(), m);
            }
        }
    }

    /** 更新单个宏 */
    public void put(Macro macro) {
        macros.put(macro.id(), macro);
    }

    /** 删除 */
    public void remove(String id) {
        macros.remove(id);
    }

    public Macro get(String id) {
        return macros.get(id);
    }

    /** 所有已启用宏 */
    public Collection<Macro> enabled() {
        return macros.values().stream()
            .filter(Macro::enabled)
            .toList();
    }

    /** 所有宏（含禁用） */
    public Collection<Macro> all() {
        return Collections.unmodifiableCollection(macros.values());
    }

    /** 一键全启用（仅修改内存状态，不写回文件） */
    public void enableAll() {
        macros.values().forEach(m -> m.setEnabled(true));
    }

    /** 一键全禁用 */
    public void disableAll() {
        macros.values().forEach(m -> m.setEnabled(false));
    }

    public int size() {
        return macros.size();
    }
}
