import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.image.ConvolveOp;
import java.awt.image.Kernel;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Generates the Slick/AWT-style glyph atlases used by SigmaFonts at runtime.
 *
 * <p>The legacy Sigma 1.16.4 client drew text with a vendored Slick
 * TrueTypeFont: Java AWT rendered one white glyph bitmap per character into a
 * texture atlas with anti-aliasing, and Slick then drew each glyph quad. The
 * migrated 26.4 client originally used Minecraft's TTF font renderer, which
 * looked visibly more jagged and blurred. This tool follows the legacy
 * TrueTypeFont glyph construction and packing closely so the runtime can draw
 * the exact same kind of AWT rasterised glyphs at Sigma's design-pixel sizes.</p>
 *
 * <p>Run from the repository root with:</p>
 * <pre>java tools/font-atlas/FontAtlasGenerator.java</pre>
 */
public final class FontAtlasGenerator {
    private static final Path FONT_DIR = Path.of("src/main/resources/assets/minecraft/com/mentalfrostbyte/gui/resources/font");
    private static final Path OUT_DIR = Path.of("src/main/resources/assets/minecraft/sigma/font/atlas");

    // Additional characters beyond Slick's original 0..255 range. U+2019 is
    // present in the retained main-menu strings; the other punctuation is
    // common in the same UI. Both are rendered from the same AWT face.
    private static final int[] EXTRA_CODEPOINTS = {
            0x2013, 0x2014, 0x2018, 0x2019, 0x201C, 0x201D, 0x2022, 0x2026
    };

    private record SpecEntry(String name, String file, float size, int glow) {
    }

    private static final List<SpecEntry> SPECS = List.of(
            new SpecEntry("jello_light_12", "helvetica-neue-light.ttf", 12.0F, 0),
            new SpecEntry("jello_light_14", "helvetica-neue-light.ttf", 14.0F, 0),
            new SpecEntry("jello_light_18", "helvetica-neue-light.ttf", 18.0F, 0),
            new SpecEntry("jello_light_20", "helvetica-neue-light.ttf", 20.0F, 0),
            new SpecEntry("jello_light_24", "helvetica-neue-light.ttf", 24.0F, 0),
            new SpecEntry("jello_light_25", "helvetica-neue-light.ttf", 25.0F, 0),
            new SpecEntry("jello_light_28", "helvetica-neue-light.ttf", 28.0F, 0),
            new SpecEntry("jello_light_36", "helvetica-neue-light.ttf", 36.0F, 0),
            new SpecEntry("jello_light_40", "helvetica-neue-light.ttf", 40.0F, 0),
            new SpecEntry("jello_light_50", "helvetica-neue-light.ttf", 50.0F, 0),
            new SpecEntry("jello_medium_14", "helvetica-neue medium.ttf", 14.0F, 0),
            new SpecEntry("jello_medium_20", "helvetica-neue medium.ttf", 20.0F, 0),
            new SpecEntry("jello_medium_25", "helvetica-neue medium.ttf", 25.0F, 0),
            new SpecEntry("jello_medium_28", "helvetica-neue medium.ttf", 28.0F, 0),
            new SpecEntry("jello_medium_40", "helvetica-neue medium.ttf", 40.0F, 0),
            new SpecEntry("jello_medium_50", "helvetica-neue medium.ttf", 50.0F, 0),
            new SpecEntry("jello_light_18_glow", "helvetica-neue-light.ttf", 18.0F, 18),
            new SpecEntry("jello_medium_20_glow", "helvetica-neue medium.ttf", 20.0F, 20),
            new SpecEntry("sf_regular_12", "SF-UI-Display-Regular.ttf", 12.0F, 0),
            new SpecEntry("sf_regular_15", "SF-UI-Display-Regular.ttf", 15.0F, 0),
            new SpecEntry("sf_regular_17", "SF-UI-Display-Regular.ttf", 17.0F, 0),
            new SpecEntry("sf_regular_20", "SF-UI-Display-Regular.ttf", 20.0F, 0),
            new SpecEntry("sf_regular_25", "SF-UI-Display-Regular.ttf", 25.0F, 0),
            new SpecEntry("sf_regular_28", "SF-UI-Display-Regular.ttf", 28.0F, 0),
            new SpecEntry("sf_regular_40", "SF-UI-Display-Regular.ttf", 40.0F, 0),
            new SpecEntry("sf_bold_14", "SF-UI-Display-Bold.ttf", 14.0F, 0),
            new SpecEntry("sf_bold_16", "SF-UI-Display-Bold.ttf", 16.0F, 0),
            new SpecEntry("sf_bold_18", "SF-UI-Display-Bold.ttf", 18.0F, 0),
            new SpecEntry("sf_bold_22", "SF-UI-Display-Bold.ttf", 22.0F, 0),
            new SpecEntry("sf_medium_17", "SF-UI-Display-Medium.ttf", 17.0F, 0),
            new SpecEntry("regular_20", "regular.ttf", 20.0F, 0),
            new SpecEntry("regular_40", "regular.ttf", 40.0F, 0)
    );

    private FontAtlasGenerator() {
    }

    public static void main(String[] args) throws Exception {
        Files.createDirectories(OUT_DIR);
        long totalPng = 0L;
        long totalJson = 0L;
        for (SpecEntry entry : SPECS) {
            Path fontFile = FONT_DIR.resolve(entry.file());
            Font baseFont;
            try {
                baseFont = Font.createFont(Font.TRUETYPE_FONT, fontFile.toFile());
            } catch (Exception exception) {
                System.err.println("Unable to load " + fontFile + ": " + exception);
                baseFont = new Font("Arial", Font.PLAIN, 1);
            }
            Font font = baseFont.deriveFont(Font.PLAIN, entry.size());

            List<RawGlyph> rawGlyphs = new ArrayList<>();
            for (int codePoint = 0; codePoint < 256; codePoint++) {
                rawGlyphs.add(renderGlyph(font, codePoint, entry.glow()));
            }
            for (int codePoint : EXTRA_CODEPOINTS) {
                rawGlyphs.add(renderGlyph(font, codePoint, entry.glow()));
            }

            Atlas atlas = pack(rawGlyphs, entry.glow());
            BufferedImage image = new BufferedImage(atlas.width, atlas.height, BufferedImage.TYPE_INT_ARGB);
            for (RawGlyph glyph : atlas.glyphs) {
                for (int y = 0; y < glyph.image.getHeight(); y++) {
                    for (int x = 0; x < glyph.image.getWidth(); x++) {
                        image.setRGB(glyph.x + x, glyph.y + y, glyph.image.getRGB(x, y));
                    }
                }
            }

            String pngName = entry.name() + ".png";
            Path pngPath = OUT_DIR.resolve(pngName);
            ImageIO.write(image, "png", pngPath.toFile());

            StringBuilder json = new StringBuilder();
            json.append("{\n");
            json.append("  \"format\": \"sigma-awt-atlas-1\",\n");
            json.append("  \"name\": \"").append(entry.name()).append("\",\n");
            json.append("  \"source\": \"").append(escape(entry.file())).append("\",\n");
            json.append("  \"fontSize\": ").append(entry.size()).append(",\n");
            json.append("  \"glow\": ").append(entry.glow()).append(",\n");
            json.append("  \"width\": ").append(atlas.width).append(",\n");
            json.append("  \"height\": ").append(atlas.height).append(",\n");
            json.append("  \"lineHeight\": ").append(atlas.lineHeight).append(",\n");
            json.append("  \"glyphs\": {\n");
            for (int i = 0; i < atlas.glyphs.size(); i++) {
                RawGlyph glyph = atlas.glyphs.get(i);
                json.append("    \"").append(glyph.codePoint).append("\": [")
                        .append(glyph.image.getWidth()).append(", ")
                        .append(glyph.image.getHeight()).append(", ")
                        .append(glyph.advance).append(", ")
                        .append(glyph.x).append(", ")
                        .append(glyph.y).append("]");
                if (i + 1 < atlas.glyphs.size()) {
                    json.append(',');
                }
                json.append('\n');
            }
            json.append("  }\n}\n");
            Path jsonPath = OUT_DIR.resolve(entry.name() + ".json");
            Files.writeString(jsonPath, json.toString(), StandardCharsets.UTF_8);

            totalPng += Files.size(pngPath);
            totalJson += Files.size(jsonPath);
            System.out.printf(Locale.ROOT, "%-24s atlas=%dx%d lineHeight=%d png=%dB json=%dB%n",
                    entry.name(), atlas.width, atlas.height, atlas.lineHeight,
                    Files.size(pngPath), Files.size(jsonPath));
        }
        System.out.printf(Locale.ROOT, "Generated %d atlases, png=%dB json=%dB%n",
                SPECS.size(), totalPng, totalJson);
    }

    private static RawGlyph renderGlyph(Font font, int codePoint, int glow) {
        BufferedImage probe = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        Graphics2D probeGraphics = probe.createGraphics();
        configure(probeGraphics);
        probeGraphics.setFont(font);
        FontMetrics metrics = probeGraphics.getFontMetrics();
        int charWidth = metrics.charWidth((char) codePoint);
        if (charWidth <= 0) {
            charWidth = 1;
        }
        int charHeight = metrics.getHeight();
        if (charHeight <= 0) {
            charHeight = Math.max(1, (int) font.getSize2D());
        }
        int ascent = metrics.getAscent();
        probeGraphics.dispose();

        BufferedImage glyph = new BufferedImage(charWidth + glow * 2, charHeight + glow * 2,
                BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = glyph.createGraphics();
        configure(graphics);
        graphics.setFont(font);
        graphics.setColor(Color.WHITE);
        graphics.drawString(new String(Character.toChars(codePoint)), glow, glow + ascent);
        graphics.dispose();

        if (glow > 0) {
            glyph = applyGaussianBlur(glyph, glow);
        }
        return new RawGlyph(codePoint, glyph, charWidth);
    }

    private static void configure(Graphics2D graphics) {
        // Slick's TrueTypeFont enables shape anti-aliasing. Modern JDKs also
        // expose text anti-aliasing separately, so request it explicitly to
        // keep the glyph edges smooth instead of aliased.
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS,
                RenderingHints.VALUE_FRACTIONALMETRICS_OFF);
    }

    private static Atlas pack(List<RawGlyph> glyphs, int glow) {
        int width = glow > 0 ? 1024 : 512;
        int height = glow > 0 ? 1024 : 512;
        if (glyphs.get(0).image.getHeight() > 60) {
            width *= 2;
            height *= 2;
        }
        while (true) {
            int positionX = 0;
            int positionY = 0;
            int rowHeight = 0;
            boolean fits = true;
            for (RawGlyph glyph : glyphs) {
                int glyphWidth = glyph.image.getWidth();
                int glyphHeight = glyph.image.getHeight();
                if (positionX + glyphWidth >= width) {
                    positionX = 0;
                    positionY += rowHeight;
                    rowHeight = 0;
                }
                if (positionX + glyphWidth > width || positionY + glyphHeight > height) {
                    fits = false;
                    break;
                }
                glyph.x = positionX;
                glyph.y = positionY;
                if (glyphHeight > rowHeight) {
                    rowHeight = glyphHeight + 1;
                }
                positionX += glyphWidth + 1;
            }
            if (fits) {
                int lineHeight = 0;
                for (RawGlyph glyph : glyphs) {
                    lineHeight = Math.max(lineHeight, glyph.image.getHeight());
                }
                return new Atlas(width, height, lineHeight, glyphs);
            }
            width *= 2;
            height *= 2;
            if (width > 8192 || height > 8192) {
                throw new IllegalStateException("Font atlas does not fit in 8192x8192");
            }
        }
    }

    // The following blur code is copied from the old Sigma ImageUtil so the
    // two legacy glow/shadow fonts (JelloLightFont18_1/MediumFont20_1) use the
    // same AWT kernel and padding as in the 1.16.4 client.
    private static BufferedImage applyGaussianBlur(BufferedImage image, int blurRadius) {
        if (image == null) {
            return image;
        }
        ConvolveOp blurOperation = new ConvolveOp(createGaussianKernel((float) blurRadius),
                ConvolveOp.EDGE_NO_OP, null);
        int imageWidth = image.getWidth();
        int imageHeight = image.getHeight();
        BufferedImage extendedImage = new BufferedImage(imageWidth + blurRadius * 2,
                imageHeight + blurRadius * 2, image.getType());
        for (int x = 0; x < imageWidth; x++) {
            for (int y = 0; y < imageHeight; y++) {
                extendedImage.setRGB(x + blurRadius, y + blurRadius / 2, image.getRGB(x, y));
            }
        }
        BufferedImage blurredImage = blurOperation.filter(extendedImage, null);
        blurredImage = blurOperation.filter(applyEdgeWrap(blurredImage), null);
        blurredImage = applyEdgeWrap(blurredImage);
        return blurredImage.getSubimage(blurRadius, blurRadius,
                extendedImage.getWidth() - blurRadius * 2,
                extendedImage.getHeight() - blurRadius * 2);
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

    private static String escape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static final class RawGlyph {
        private final int codePoint;
        private final BufferedImage image;
        private final int advance;
        private int x;
        private int y;

        private RawGlyph(int codePoint, BufferedImage image, int advance) {
            this.codePoint = codePoint;
            this.image = image;
            this.advance = advance;
        }
    }

    private record Atlas(int width, int height, int lineHeight, List<RawGlyph> glyphs) {
    }
}
