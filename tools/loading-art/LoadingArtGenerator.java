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
 * PROD mark untouched.</p>
 *
 * <p>SKYRAT is rasterised with the same font and the same 210px size as the
 * original SIGMA word (SF UI Display Medium) and is <em>not</em> horizontally
 * compressed. The logo canvas grows to the right to fit the natural-width
 * word; its height stays 156px, so the loading screen keeps the original font
 * scale when drawing the logo at 78px high.</p>
 *
 * <p>Run from the repository root with JDK 25:</p>
 * <pre>java tools/loading-art/LoadingArtGenerator.java</pre>
 */
public final class LoadingArtGenerator {
    private static final Path RESOURCES = Path.of("src/main/resources/assets/minecraft/com/mentalfrostbyte/gui/resources");
    private static final Path FONT_FILE = RESOURCES.resolve("font/SF-UI-Display-Medium.ttf");
    private static final Path BACK_PNG = RESOURCES.resolve("loading/back.png");
    private static final Path BACK_LOADING_PNG = RESOURCES.resolve("loading/back_loading.png");
    private static final Path LOGO_SOURCE_PNG = Path.of("tools/loading-art/sigma-logo-source.png");
    private static final Path LOGO_PNG = RESOURCES.resolve("sigma/logo.png");

    /** Font size in pixels of the original SIGMA word in the 910x156 logo. */
    private static final float BIG_FONT_SIZE = 210.0F;
    private static final float SUPERSAMPLE = 2.0F;
    /** The original SIGMA wordmark ends before this column; PROD starts after it. */
    private static final int ORIGINAL_BIG_SPLIT_X = 652;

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
        BufferedImage original = ImageIO.read(LOGO_SOURCE_PNG.toFile());
        if (original == null) {
            throw new IllegalStateException("Unable to read " + LOGO_SOURCE_PNG);
        }
        int oldBigMinX = original.getWidth();
        int oldBigMinY = original.getHeight();
        int oldBigMaxX = -1;
        int oldBigMaxY = -1;
        int oldProdMinX = original.getWidth();
        int oldProdMinY = original.getHeight();
        int oldProdMaxX = -1;
        int oldProdMaxY = -1;
        for (int y = 0; y < original.getHeight(); y++) {
            for (int x = 0; x < original.getWidth(); x++) {
                if ((original.getRGB(x, y) >>> 24) == 0) {
                    continue;
                }
                if (x < ORIGINAL_BIG_SPLIT_X) {
                    oldBigMinX = Math.min(oldBigMinX, x);
                    oldBigMinY = Math.min(oldBigMinY, y);
                    oldBigMaxX = Math.max(oldBigMaxX, x);
                    oldBigMaxY = Math.max(oldBigMaxY, y);
                } else {
                    oldProdMinX = Math.min(oldProdMinX, x);
                    oldProdMinY = Math.min(oldProdMinY, y);
                    oldProdMaxX = Math.max(oldProdMaxX, x);
                    oldProdMaxY = Math.max(oldProdMaxY, y);
                }
            }
        }
        if (oldBigMaxX < oldBigMinX || oldProdMaxX < oldProdMinX) {
            throw new IllegalStateException("Could not find SIGMA/PROD regions in " + LOGO_SOURCE_PNG);
        }

        Font baseFont;
        try (InputStream input = Files.newInputStream(FONT_FILE)) {
            baseFont = Font.createFont(Font.TRUETYPE_FONT, input);
        }
        // SF UI Display Medium at 210px is the face/size of the original SIGMA
        // word. Render at 2x and downsample uniformly so the final glyphs are
        // 210px high with the same stroke and proportions, not condensed.
        Font bigFont = baseFont.deriveFont(BIG_FONT_SIZE * SUPERSAMPLE);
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
        int naturalWidth = Math.round(cropped.getWidth() / SUPERSAMPLE);
        int naturalHeight = Math.round(cropped.getHeight() / SUPERSAMPLE);
        BufferedImage natural = new BufferedImage(naturalWidth, naturalHeight, BufferedImage.TYPE_INT_ARGB);
        Graphics2D fit = natural.createGraphics();
        configure(fit);
        fit.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        fit.drawImage(cropped, 0, 0, naturalWidth, naturalHeight, null);
        fit.dispose();

        // Keep the original outer margins, the original gap between the big
        // word and PROD, and the original PROD pixels. The canvas grows to the
        // right to accommodate the natural-width SKYRAT word.
        int leftMargin = oldBigMinX;
        int gap = oldProdMinX - (oldBigMaxX + 1);
        int rightMargin = original.getWidth() - (oldProdMaxX + 1);
        int prodWidth = oldProdMaxX - oldProdMinX + 1;
        int newProdLeft = leftMargin + naturalWidth + gap;
        int newWidth = newProdLeft + prodWidth + rightMargin;
        if ((newWidth & 1) != 0) {
            newWidth++;
        }
        int newHeight = original.getHeight();
        int bigTop = oldBigMinY + Math.max(0, (oldBigMaxY - oldBigMinY + 1 - naturalHeight) / 2);

        BufferedImage result = new BufferedImage(newWidth, newHeight, BufferedImage.TYPE_INT_ARGB);
        for (int y = oldProdMinY; y <= oldProdMaxY; y++) {
            for (int x = oldProdMinX; x <= oldProdMaxX; x++) {
                result.setRGB(newProdLeft + (x - oldProdMinX), y, original.getRGB(x, y));
            }
        }
        Graphics2D compose = result.createGraphics();
        compose.setComposite(java.awt.AlphaComposite.SrcOver);
        compose.drawImage(natural, leftMargin, bigTop, null);
        compose.dispose();

        ImageIO.write(result, "png", LOGO_PNG.toFile());
        System.out.printf(
                "logo %s (%dx%d; SKYRAT natural %dx%d at %.0fpx, top=%d; PROD kept at %dx%d)%n",
                LOGO_PNG, result.getWidth(), result.getHeight(), naturalWidth, naturalHeight, BIG_FONT_SIZE, bigTop,
                prodWidth, oldProdMaxY - oldProdMinY + 1);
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
