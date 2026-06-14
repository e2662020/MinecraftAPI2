package dev.minecraftapi.ui.framework;

/** UI 元素接口 — 所有 UI 组件的基础契约 */
public interface IUIElement {

    Area area();

    /** 渲染 */
    void render(UIContext ctx);

    /** 鼠标点击 → null 表示未处理，继续传播 */
    IUIElement mouseClicked(UIContext ctx);

    /** 鼠标释放 */
    IUIElement mouseReleased(UIContext ctx);

    /** 按键 → null 表示未处理 */
    IUIElement keyPressed(UIContext ctx);

    /** 字符输入 */
    IUIElement charTyped(UIContext ctx);

    /** 滚轮 */
    IUIElement mouseScrolled(UIContext ctx);

    /** 鼠标移动 */
    void mouseMoved(UIContext ctx);
}
