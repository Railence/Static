import dev.staticmod.ui.Atlas;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Builds the picture of smooth circles used by the menu. */
public class MakeAtlas {
    public static void main(String[] args) throws Exception {
        BufferedImage image = new BufferedImage(Atlas.WIDTH, Atlas.HEIGHT, BufferedImage.TYPE_INT_ARGB);
        for (int kind = 0; kind < Atlas.KINDS; kind++) {
            for (int radius = 1; radius <= Atlas.MAX_RADIUS; radius++) {
                int[] at = Atlas.at(radius, kind);
                for (int x = 0; x < 2 * radius; x++) {
                    for (int y = 0; y < 2 * radius; y++) {
                        int alpha = (int) Math.round(255 * Atlas.coverage(radius, kind, x, y));
                        image.setRGB(at[0] + x, at[1] + y, (alpha << 24) | 0xFFFFFF);
                    }
                }
            }
        }
        File file = new File(args[0]);
        file.getParentFile().mkdirs();
        ImageIO.write(image, "png", file);
    }
}
