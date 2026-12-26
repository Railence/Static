package dev.staticmod.ui;

/** Where the menu sits and how big it is, as chosen on the resize screen. */
public record MenuBox(int x, int y, int w, int h) {
    static final int MIN_W = 280;
    static final int MIN_H = 190;

    static MenuBox load(HudEditor.Store store, int screenW, int screenH) {
        int w = clamp((int) store.get("menu.w", Math.min(screenW - 16, 430)), Math.min(MIN_W, screenW - 8), screenW - 8);
        int h = clamp((int) store.get("menu.h", Math.min(screenH - 10, 256)), Math.min(MIN_H, screenH - 8), screenH - 8);
        int x = (int) Math.round(store.get("menu.x", 0.5) * (screenW - w));
        int y = (int) Math.round(store.get("menu.y", 0.5) * (screenH - h));
        return new MenuBox(clamp(x, 0, screenW - w), clamp(y, 0, screenH - h), w, h);
    }

    void store(HudEditor.Store store, int screenW, int screenH) {
        store.set("menu.w", w);
        store.set("menu.h", h);
        store.set("menu.x", screenW > w ? x / (double) (screenW - w) : 0.5);
        store.set("menu.y", screenH > h ? y / (double) (screenH - h) : 0.5);
    }

    static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(value, max));
    }
}
