import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.image.ConvolveOp;
import java.awt.image.Kernel;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Generates the two art assets used by the retained 1.16.4 loading screen.
 *
 * <p>The old client loaded {@code sigma/logo.png} and processed
 * {@code loading/back.png} at runtime with
 * {@code Resources.createScaledAndProcessedTexture2(back, 0.25f, 25)}. 26.4
 * cannot run that legacy Slick texture path, so this tool bakes the processed
 * background into {@code loading/back_loading.png}. It also replaces the
 * {@code SIGMA} word in the old logo with {@code SKYRAT}, keeping the original
 * PROD mark untouched and the old 910x156 wordmark dimensions.</p>
 *
 * <p>Run from the repository root with JDK 25:</p>
 * <pre>java tools/loading-art/LoadingArtGenerator.java</pre>
 */
public final class LoadingArtGenerator {
    private static final Path RESOURCES = Path.of("src/main/resources/assets/minecraft/com/mentalfrostbyte/gui/resources");
    private static final Path FONT_FILE = RESOURCES.resolve("font/SF-UI-Display-Medium.ttf");
    private static final Path BACK_PNG = RESOURCES.resolve("loading/back.png");
    private static final Path BACK_LOADING_PNG = RESOURCES.resolve("loading/back_loading.png");
    private static final Path LOGO_PNG = RESOURCES.resolve("sigma/logo.png");

    // Dimensions of the original 1.16.4 loading wordmark.
    private static final int LOGO_WIDTH = 910;
    private static final int LOGO_HEIGHT = 156;
    private static final int BIG_TEXT_LEFT = 11;
    private static final int BIG_TEXT_TOP = 0;
    private static final int BIG_TEXT_WIDTH = 640;
    private static final int BIG_TEXT_HEIGHT = 156;
    private static final int PROD_LEFT = 652;

    private LoadingArtGenerator() {
    }

    public static void main(String[] args) throws Exception {
        generateBackground();
        generateLogo();
    }

    private static void generateBackground() throws Exception {
        BufferedImage source = ImageIO.read(BACK_PNG.toFile());
        if (source == null) {
            throw new IllegalStateException("Unable to read " + BACK_PNG);
        }
        int width = (int) (0.25F * source.getWidth());
        int height = (int) (0.25F * source.getHeight());
        BufferedImage scaled = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = scaled.createGraphics();
        graphics.scale(0.25, 0.25);
        graphics.drawImage(source, 0, 0, null);
        graphics.dispose();

        // Exact legacy Resources.createScaledAndProcessedTexture2 sequence:
        // scale to 25%, add 25px padding, Gaussian blur radius 25, then
        // saturation * 1.1.
        BufferedImage processed = applyBlur(addPadding(scaled, 25), 25);
        processed = adjustImageHSB(processed, 0.0F, 1.1F, 0.0F);

        Files.createDirectories(BACK_LOADING_PNG.getParent());
        ImageIO.write(processed, "png", BACK_LOADING_PNG.toFile());
        System.out.printf("background %s (%dx%d)%n", BACK_LOADING_PNG, processed.getWidth(), processed.getHeight());
    }

    private static void generateLogo() throws Exception {
        BufferedImage original = ImageIO.read(LOGO_PNG.toFile());
        if (original == null) {
            throw new IllegalStateException("Unable to read " + LOGO_PNG);
        }

        Font baseFont;
        try (InputStream input = Files.newInputStream(FONT_FILE)) {
            baseFont = Font.createFont(Font.TRUETYPE_FONT, input);
        }
        // The original wordmark matches SF UI Display Medium at 210px: this is
        // the size whose AWT/PIL "SIGMA" advance is the original 641px.
        Font bigFont = baseFont.deriveFont(420.0F);
        BufferedImage rendered = new BufferedImage(2600, 700, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = rendered.createGraphics();
        configure(graphics);
        graphics.setFont(bigFont);
        graphics.setColor(Color.WHITE);
        FontMetrics metrics = graphics.getFontMetrics();
        graphics.drawString("SKYRAT", 40, 40 + metrics.getAscent());
        graphics.dispose();

        int minX = rendered.getWidth();
        int minY = rendered.getHeight();
        int maxX = -1;
        int maxY = -1;
        for (int y = 0; y < rendered.getHeight(); y++) {
            for (int x = 0; x < rendered.getWidth(); x++) {
                if ((rendered.getRGB(x, y) >>> 24) != 0) {
                    minX = Math.min(minX, x);
                    minY = Math.min(minY, y);
                    maxX = Math.max(maxX, x);
                    maxY = Math.max(maxY, y);
                }
            }
        }
        if (maxX < minX || maxY < minY) {
            throw new IllegalStateException("Could not rasterise SKYRAT logo text");
        }
        BufferedImage cropped = rendered.getSubimage(minX, minY, maxX - minX + 1, maxY - minY + 1);

        // Fit the longer SKYRAT word into the exact rectangle occupied by the
        // old SIGMA word. This keeps the rest of the 910x156 mark and its
        // loading-screen placement unchanged; only the word is condensed.
        BufferedImage condensed = new BufferedImage(BIG_TEXT_WIDTH, BIG_TEXT_HEIGHT, BufferedImage.TYPE_INT_ARGB);
        Graphics2D fit = condensed.createGraphics();
        configure(fit);
        fit.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        fit.drawImage(cropped, 0, 0, BIG_TEXT_WIDTH, BIG_TEXT_HEIGHT, null);
        fit.dispose();

        BufferedImage result = new BufferedImage(LOGO_WIDTH, LOGO_HEIGHT, BufferedImage.TYPE_INT_ARGB);
        // Keep the original PROD mark pixel-for-pixel.
        for (int y = 0; y < LOGO_HEIGHT; y++) {
            for (int x = PROD_LEFT; x < LOGO_WIDTH; x++) {
                result.setRGB(x, y, original.getRGB(x, y));
            }
        }
        Graphics2D compose = result.createGraphics();
        compose.setComposite(java.awt.AlphaComposite.SrcOver);
        compose.drawImage(condensed, BIG_TEXT_LEFT, BIG_TEXT_TOP, null);
        compose.dispose();

        ImageIO.write(result, "png", LOGO_PNG.toFile());
        System.out.printf("logo %s (%dx%d; SKYRAT source ink %dx%d)%n", LOGO_PNG, result.getWidth(), result.getHeight(),
                cropped.getWidth(), cropped.getHeight());
    }

    private static void configure(Graphics2D graphics) {
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_OFF);
    }

    // ---- Exact copies of the old ImageUtil background helpers ----

    private static BufferedImage addPadding(BufferedImage image, int padding) {
        int paddedWidth = image.getWidth() + padding * 2;
        int paddedHeight = image.getHeight() + padding * 2;
        BufferedImage padded = scaleImage(image,
                (float) paddedWidth / (float) image.getWidth(),
                (float) paddedHeight / (float) image.getHeight());
        for (int x = 0; x < image.getWidth(); x++) {
            for (int y = 0; y < image.getHeight(); y++) {
                padded.setRGB(padding + x, padding + y, image.getRGB(x, y));
            }
        }
        return padded;
    }

    private static BufferedImage scaleImage(BufferedImage image, double scaleX, double scaleY) {
        int height = (int) (image.getHeight() * scaleY);
        int width = (int) (image.getWidth() * scaleX);
        BufferedImage scaled = new BufferedImage(width, height, image.getType());
        Graphics2D graphics = scaled.createGraphics();
        graphics.drawRenderedImage(image, java.awt.geom.AffineTransform.getScaleInstance(scaleX, scaleY));
        graphics.dispose();
        return scaled;
    }

    private static BufferedImage applyBlur(BufferedImage image, int amount) {
        if (image != null && image.getWidth() > amount + amount && image.getHeight() > amount + amount) {
            ConvolveOp operation = new ConvolveOp(createGaussianKernel((float) amount));
            BufferedImage filtered = operation.filter(image, null);
            filtered = operation.filter(applyEdgeWrap(filtered), null);
            filtered = applyEdgeWrap(filtered);
            return filtered.getSubimage(amount, amount, image.getWidth() - amount - amount,
                    image.getHeight() - amount - amount);
        }
        return image;
    }

    private static BufferedImage applyEdgeWrap(BufferedImage inputImage) {
        int width = inputImage.getWidth();
        int height = inputImage.getHeight();
        BufferedImage wrappedImage = new BufferedImage(height, width, inputImage.getType());
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                wrappedImage.setRGB(height - 1 - y, width - 1 - x, inputImage.getRGB(x, y));
            }
        }
        return wrappedImage;
    }

    private static Kernel createGaussianKernel(float radius) {
        int kernelRadius = (int) Math.ceil(radius);
        int kernelSize = kernelRadius * 2 + 1;
        float[] kernelData = new float[kernelSize];
        float standardDeviation = radius / 3.0F;
        float twoSigmaSquared = 2.0F * standardDeviation * standardDeviation;
        float normalizationFactor = (float) ((Math.PI * 2) * (double) standardDeviation);
        normalizationFactor = (float) Math.sqrt(normalizationFactor);
        float maxDistanceSquared = radius * radius;
        float sum = 0.0F;
        int index = 0;
        for (int offset = -kernelRadius; offset <= kernelRadius; offset++) {
            float distanceSquared = (float) (offset * offset);
            if (!(distanceSquared > maxDistanceSquared)) {
                kernelData[index] = (float) Math.exp(-distanceSquared / twoSigmaSquared) / normalizationFactor;
            } else {
                kernelData[index] = 0.0F;
            }
            sum += kernelData[index];
            index++;
        }
        for (int i = 0; i < kernelSize; i++) {
            kernelData[i] /= sum;
        }
        return new Kernel(kernelSize, 1, kernelData);
    }

    private static BufferedImage adjustImageHSB(BufferedImage image, float hueShift, float saturationScale,
            float brightnessShift) {
        int width = image.getWidth();
        int height = image.getHeight();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int rgb = image.getRGB(x, y);
                int red = rgb >> 16 & 0xFF;
                int green = rgb >> 8 & 0xFF;
                int blue = rgb & 0xFF;
                float[] hsb = Color.RGBtoHSB(red, green, blue, null);
                float hue = Math.max(0.0F, Math.min(1.0F, hsb[0] + hueShift));
                float saturation = Math.max(0.0F, Math.min(1.0F, hsb[1] * saturationScale));
                float brightness = Math.max(0.0F, Math.min(1.0F, hsb[2] + brightnessShift));
                int adjusted = Color.HSBtoRGB(hue, saturation, brightness);
                image.setRGB(x, y, adjusted);
            }
        }
        return image;
    }
}
