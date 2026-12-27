package dev.staticmod;

import java.util.HashMap;
import java.util.Map;
import dev.staticmod.ui.Atlas;
import dev.staticmod.ui.Canvas;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** Draws the menu with Minecraft's own graphics. */
final class McCanvas implements Canvas {
    private static final Identifier SHAPES =
            Identifier.fromNamespaceAndPath("static", "textures/gui/shapes.png");

    private static final Map<String, Identifier> PICTURES = new HashMap<>();
    private final GuiGraphicsExtractor g;
    private final int scale;
    private final double opacity;

    McCanvas(GuiGraphicsExtractor g) {
        this(g, 1);
    }

    McCanvas(GuiGraphicsExtractor g, double opacity) {
        this.g = g;
        this.scale = Math.max(1, (int) Minecraft.getInstance().getWindow().getGuiScale());
        this.opacity = opacity;
    }

    @Override
    public int scale() {
        return scale;
    }

    @Override
    public void pixels(int x1, int y1, int x2, int y2, int argb) {
        if (x2 <= x1 || y2 <= y1) {
            return;
        }
        g.pose().pushMatrix();
        g.pose().scale(1f / scale);
        g.fill(x1, y1, x2, y2, fade(argb));
        g.pose().popMatrix();
    }

    @Override
    public void gradient(int x1, int y1, int x2, int y2, int top, int bottom) {
        g.pose().pushMatrix();
        g.pose().scale(1f / scale);
        g.fillGradient(x1, y1, x2, y2, fade(top), fade(bottom));
        g.pose().popMatrix();
    }

    @Override
    public void corner(int x, int y, int radius, int thickness, int which, int argb) {
        int[] at = Atlas.at(radius, thickness);
        g.pose().pushMatrix();
        g.pose().scale(1f / scale);
        g.blit(RenderPipelines.GUI_TEXTURED, SHAPES, x, y,
                at[0] + (which & 1) * radius, at[1] + (which >> 1) * radius,
                radius, radius, radius, radius, Atlas.WIDTH, Atlas.HEIGHT, fade(argb));
        g.pose().popMatrix();
    }

    @Override
    public void image(String name, int x, int y, int size, int alpha) {
        int pixels = size * scale;
        // pictures exist for GUI scales 1 to 4; bigger scales stretch the largest one
        int picture = size * Math.min(scale, 4);
        Identifier id = PICTURES.computeIfAbsent(name + "_" + picture,
                key -> Identifier.fromNamespaceAndPath("static", "textures/gui/" + key + ".png"));
        g.pose().pushMatrix();
        g.pose().scale(1f / scale);
        g.blit(RenderPipelines.GUI_TEXTURED, id, x * scale, y * scale, 0, 0,
                pixels, pixels, picture, picture, picture, picture, fade((alpha << 24) | 0xFFFFFF));
        g.pose().popMatrix();
    }

    @Override
    public void item(Object stack, int x, int y) {
        if (stack instanceof ItemStack item) {
            g.item(item, x, y);
        }
    }

    @Override
    public void text(String text, int x, int y, int argb) {
        int color = fade(argb);
        if ((color >>> 24) > 8) {
            g.text(Minecraft.getInstance().font, text, x, y, color, false);
        }
    }

    @Override
    public int textWidth(String text) {
        return Minecraft.getInstance().font.width(text);
    }

    @Override
    public void clip(int x1, int y1, int x2, int y2) {
        g.enableScissor(x1, y1, x2, y2);
    }

    @Override
    public void unclip() {
        g.disableScissor();
    }

    @Override
    public void zoom(double factor, double x, double y) {
        g.pose().pushMatrix();
        g.pose().translate((float) x, (float) y);
        g.pose().scale((float) factor);
        g.pose().translate((float) -x, (float) -y);
    }

    @Override
    public void unzoom() {
        g.pose().popMatrix();
    }

    private int fade(int argb) {
        return ((int) ((argb >>> 24) * opacity) << 24) | (argb & 0xFFFFFF);
    }
}
