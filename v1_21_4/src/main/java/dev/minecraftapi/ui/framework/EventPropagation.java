package dev.minecraftapi.ui.framework;

/** 事件传播策略 */
public enum EventPropagation {
    PASS,          // 允许冒泡到父级
    BLOCK,         // 始终阻止
    BLOCK_INSIDE   // 仅在鼠标在区域内阻止
}
