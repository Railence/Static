package dev.staticmod;

import java.util.HashMap;
import java.util.Map;
import dev.staticmod.ui.Atlas;
import dev.staticmod.ui.Canvas;
import dev.staticmod.ui.Shapes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** Draws the menu with Minecraft's own graphics, in Static's font (Oxanium). */
final class McCanvas implements Canvas {
    private static final Identifier SHAPES =
            Identifier.fromNamespaceAndPath("static", "textures/gui/shapes.png");
    /** A soft round light, made by tools/make_glow.py. */
    private static final Identifier GLOW =
            Identifier.fromNamespaceAndPath("static", "textures/gui/glow.png");
    private static final int GLOW_SIZE = 256;
    /** One-letter texts, made once, for titles drawn letter by letter. */
    private static final String[] LETTERS = new String[128];

    static {
        for (char c = 0; c < 128; c++) {
            LETTERS[c] = String.valueOf(c);
        }
    }

    private static final Map<String, Identifier> PICTURES = new HashMap<>();
    /** The font is made once per GUI scale (1 to 4), so its letters stay sharp. */
    private static final Style[] BODY = fonts("ui_");
    private static final Style[] HEADING = fonts("title_");
    /** The bigger font's capitals are this much taller than 7 units, so it is drawn that much lower. */
    private static final float HEADING_DROP = 3.35f;
    /** Text ready to draw, kept so nothing new is made every frame. */
    private static final Map<String, Component> BODY_TEXT = new HashMap<>();
    private static final Map<String, Component> HEADING_TEXT = new HashMap<>();
    /** Where each letter of a waving title starts. */
    private static final Map<String, int[]> OFFSETS = new HashMap<>();
    private static int cachedScale;

    private final GuiGraphicsExtractor g;
    private final int scale;
    private final int font;
    private double opacity = 1;

    McCanvas(GuiGraphicsExtractor g) {
        this.g = g;
        this.scale = Math.max(1, (int) Minecraft.getInstance().getWindow().getGuiScale());
        this.font = Math.min(scale, 4) - 1;
        if (scale != cachedScale) {
            cachedScale = scale;
            BODY_TEXT.clear();
            HEADING_TEXT.clear();
            OFFSETS.clear();
        }
    }

    private static Style[] fonts(String name) {
        Style[] styles = new Style[4];
        for (int i = 0; i < 4; i++) {
            styles[i] = Style.EMPTY.withFont(new FontDescription.Resource(
                    Identifier.fromNamespaceAndPath("static", name + (i + 1))));
        }
        return styles;
    }

    private static Component styled(Map<String, Component> cache, Style style, String text) {
        Component component = cache.get(text);
        if (component == null) {
            if (cache.size() > 600) {
                cache.clear(); // numbers that change keep adding new ones
            }
            component = Component.literal(text).withStyle(style);
            cache.put(text, component);
        }
        return component;
    }

    @Override
    public void alpha(double factor) {
        opacity = Math.max(0, Math.min(1, factor));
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
        draw(styled(BODY_TEXT, BODY[font], text), x, y, argb);
    }

    @Override
    public int textWidth(String text) {
        return Minecraft.getInstance().font.width(styled(BODY_TEXT, BODY[font], text));
    }

    @Override
    public void title(String text, int x, int y, int argb) {
        g.pose().pushMatrix();
        g.pose().translate(x, y + HEADING_DROP);
        draw(styled(HEADING_TEXT, HEADING[font], text), 0, 0, argb);
        g.pose().popMatrix();
    }

    @Override
    public int titleWidth(String text) {
        return Minecraft.getInstance().font.width(styled(HEADING_TEXT, HEADING[font], text));
    }

    @Override
    public void wave(String text, int x, int y, int from, int to, double phase) {
        int[] at = OFFSETS.get(text);
        if (at == null) {
            at = new int[text.length()];
            for (int i = 0; i < at.length; i++) {
                at[i] = titleWidth(text.substring(0, i));
            }
            OFFSETS.put(text, at);
        }
        for (int i = 0; i < text.length(); i++) {
            title(LETTERS[text.charAt(i) & 127], x + at[i], y,
                    Shapes.mix(from, to, 0.5 + 0.5 * Math.sin(phase - i * 0.7)));
        }
    }

    private void draw(Component text, int x, int y, int argb) {
        int color = fade(argb);
        // nearly invisible text would be drawn solid by the game
        if ((color >>> 24) > 8) {
            g.text(Minecraft.getInstance().font, text, x, y, color, false);
        }
    }

    @Override
    public void across(int x1, int y1, int x2, int y2, int left, int right) {
        if (x2 <= x1 || y2 <= y1) {
            return;
        }
        g.pose().pushMatrix();
        g.pose().scale(1f / scale);
        // the game only fades top to bottom, so draw it lying on its side
        g.pose().translate(x1, y2);
        g.pose().rotate((float) (-Math.PI / 2));
        g.fillGradient(0, 0, y2 - y1, x2 - x1, fade(left), fade(right));
        g.pose().popMatrix();
    }

    @Override
    public void glow(double x, double y, double w, double h, double degrees, int argb) {
        g.pose().pushMatrix();
        g.pose().translate((float) x, (float) y);
        g.pose().rotate((float) Math.toRadians(degrees));
        g.pose().scale((float) (w / GLOW_SIZE), (float) (h / GLOW_SIZE));
        g.blit(RenderPipelines.GUI_TEXTURED, GLOW, -GLOW_SIZE / 2, -GLOW_SIZE / 2, 0, 0,
                GLOW_SIZE, GLOW_SIZE, GLOW_SIZE, GLOW_SIZE, fade(argb));
        g.pose().popMatrix();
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
