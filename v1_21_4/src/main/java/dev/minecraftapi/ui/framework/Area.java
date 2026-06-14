package dev.minecraftapi.ui.framework;

/** 不可变位置尺寸数据 */
public record Area(int x, int y, int w, int h) {

    public static final Area ZERO = new Area(0, 0, 0, 0);

    public boolean contains(int px, int py) {
        return px >= x && px < x + w && py >= y && py < y + h;
    }

    public Area inset(int d) {
        return new Area(x + d, y + d, w - d * 2, h - d * 2);
    }
}
