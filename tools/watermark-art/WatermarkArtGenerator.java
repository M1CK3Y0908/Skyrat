import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Regenerates the Jello-mode in-game watermark for SkyRat.
 *
 * <p>The Sigma 1.16.4 Jello watermark is a low-opacity 170x104 mark: a large
 * "Sigma" word with the smaller "Jello" brand underneath. Its large word was
 * rendered with SF UI Display Regular at 56px, with the small word at 18px.
 * This tool keeps the original Jello subtext pixels and replaces only the large
 * Sigma word with SkyRat, using the same face and 56px size. SkyRat is rendered
 * at its natural width instead of being squeezed into the old Sigma rectangle;
 * the canvas widens from 170 to 202 pixels (and 340 to 404 at 2x), with the
 * original 104px height preserved.</p>
 *
 * <p>The 1x and 2x images are drawn at 202x104 design pixels by the Watermark
 * module; the 2x texture is selected when the framebuffer scale is above 1.</p>
 *
 * <p>Run from the repository root with JDK 25:</p>
 * <pre>java tools/watermark-art/WatermarkArtGenerator.java</pre>
 */
public final class WatermarkArtGenerator {
    private static final Path RESOURCES = Path.of("src/main/resources/assets/minecraft");
    private static final Path FONT_FILE = RESOURCES
            .resolve("com/mentalfrostbyte/gui/resources/font/SF-UI-Display-Regular.ttf");
    private static final Path WATERMARK_1X = RESOURCES
            .resolve("com/mentalfrostbyte/gui/resources/sigma/jello_watermark.png");
    private static final Path WATERMARK_2X = RESOURCES
            .resolve("com/mentalfrostbyte/gui/resources/sigma/jello_watermark@2x.png");
    private static final Path LEGACY_WATERMARK_2X = RESOURCES
            .resolve("sigma/textures/ui/legacy/jello_watermark_2x.png");

    private static final Path SOURCE_1X = Path.of("tools/watermark-art/jello_watermark_source.png");
    private static final Path SOURCE_2X = Path.of("tools/watermark-art/jello_watermark_source@2x.png");

    // Old Jello image geometry. Coordinates below are for the 1x 170x104 image.
    private static final float BIG_FONT_SIZE = 56.0F;
    private static final int BIG_ALPHA = 123;   // original Sigma watermark max alpha
    private static final int BIG_LEFT = 18;
    private static final int BIG_TOP = 23;
    private static final int RIGHT_MARGIN = 18;
    private static final int HEIGHT = 104;
    private static final int JELLO_KEEP_MAX_X = 54;
    private static final int JELLO_KEEP_MIN_Y = 70;

    private WatermarkArtGenerator() {
    }

    public static void main(String[] args) throws Exception {
        BufferedImage source1x = read(SOURCE_1X);
        BufferedImage source2x = read(SOURCE_2X);
        Font baseFont;
        try (InputStream input = Files.newInputStream(FONT_FILE)) {
            baseFont = Font.createFont(Font.TRUETYPE_FONT, input);
        }

        BufferedImage big1x = text(baseFont.deriveFont(BIG_FONT_SIZE), "SkyRat", BIG_ALPHA);
        BufferedImage big2x = text(baseFont.deriveFont(BIG_FONT_SIZE * 2.0F), "SkyRat", BIG_ALPHA);

        int width1x = BIG_LEFT + big1x.getWidth() + RIGHT_MARGIN;
        if ((width1x & 1) != 0) {
            width1x++;
        }
        int width2x = width1x * 2;
        int height1x = HEIGHT;
        int height2x = HEIGHT * 2;

        BufferedImage result1x = new BufferedImage(width1x, height1x, BufferedImage.TYPE_INT_ARGB);
        BufferedImage result2x = new BufferedImage(width2x, height2x, BufferedImage.TYPE_INT_ARGB);
        copyJello(source1x, result1x, 1);
        copyJello(source2x, result2x, 2);
        draw(result1x, big1x, BIG_LEFT, BIG_TOP);
        draw(result2x, big2x, BIG_LEFT * 2, BIG_TOP * 2);

        write(result1x, WATERMARK_1X);
        write(result2x, WATERMARK_2X);
        write(result2x, LEGACY_WATERMARK_2X);
        System.out.printf("watermark 1x=%dx%d 2x=%dx%d, SKYRAT ink=%dx%d (1x), alpha=%d%n",
                result1x.getWidth(), result1x.getHeight(), result2x.getWidth(), result2x.getHeight(),
                big1x.getWidth(), big1x.getHeight(), BIG_ALPHA);
    }

    private static BufferedImage read(Path path) throws Exception {
        BufferedImage image = ImageIO.read(path.toFile());
        if (image == null) {
            throw new IllegalStateException("Unable to read " + path);
        }
        return image;
    }

    private static BufferedImage text(Font font, String value, int alpha) {
        BufferedImage canvas = new BufferedImage(1800, 500, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = canvas.createGraphics();
        configure(graphics);
        graphics.setFont(font);
        graphics.setColor(Color.WHITE);
        FontMetrics metrics = graphics.getFontMetrics();
        graphics.drawString(value, 40, 40 + metrics.getAscent());
        graphics.dispose();

        int minX = canvas.getWidth();
        int minY = canvas.getHeight();
        int maxX = -1;
        int maxY = -1;
        for (int y = 0; y < canvas.getHeight(); y++) {
            for (int x = 0; x < canvas.getWidth(); x++) {
                if ((canvas.getRGB(x, y) >>> 24) != 0) {
                    minX = Math.min(minX, x);
                    minY = Math.min(minY, y);
                    maxX = Math.max(maxX, x);
                    maxY = Math.max(maxY, y);
                }
            }
        }
        if (maxX < minX || maxY < minY) {
            throw new IllegalStateException("Could not rasterise watermark text: " + value);
        }
        BufferedImage cropped = canvas.getSubimage(minX, minY, maxX - minX + 1, maxY - minY + 1);
        BufferedImage result = new BufferedImage(cropped.getWidth(), cropped.getHeight(),
                BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < cropped.getHeight(); y++) {
            for (int x = 0; x < cropped.getWidth(); x++) {
                int argb = cropped.getRGB(x, y);
                int a = ((argb >>> 24) * alpha) / 255;
                result.setRGB(x, y, (a << 24) | 0x00FFFFFF);
            }
        }
        return result;
    }

    private static void configure(Graphics2D graphics) {
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS,
                RenderingHints.VALUE_FRACTIONALMETRICS_OFF);
    }

    /**
     * Keeps only the original lower-left Jello subtext (plus its local soft
     * halo) and drops the old large Sigma pixels and the rest of the image.
     */
    private static void copyJello(BufferedImage source, BufferedImage destination, int scale) {
        int maxX = JELLO_KEEP_MAX_X * scale;
        int minY = JELLO_KEEP_MIN_Y * scale;
        int copyWidth = Math.min(source.getWidth(), maxX + 1);
        int copyHeight = Math.min(source.getHeight(), destination.getHeight());
        for (int y = minY; y < copyHeight; y++) {
            for (int x = 0; x < copyWidth; x++) {
                destination.setRGB(x, y, source.getRGB(x, y));
            }
        }
    }

    private static void draw(BufferedImage canvas, BufferedImage text, int x, int y) {
        Graphics2D graphics = canvas.createGraphics();
        graphics.setComposite(java.awt.AlphaComposite.SrcOver);
        graphics.drawImage(text, x, y, null);
        graphics.dispose();
    }

    private static void write(BufferedImage image, Path path) throws Exception {
        Files.createDirectories(path.getParent());
        ImageIO.write(image, "png", path.toFile());
    }
}
