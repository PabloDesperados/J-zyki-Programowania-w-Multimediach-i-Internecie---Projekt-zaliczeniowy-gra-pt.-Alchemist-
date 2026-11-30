
package alchemist;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
/**
 *
 * @author pawel
 */
public class ResourceManager {
    
    // Sprite arrays & textures
    public static BufferedImage background;
    public static BufferedImage[] alchemistFrames = new BufferedImage[8];
    public static BufferedImage[][] cauldrons = new BufferedImage[4][12];

    public static BufferedImage[] itemIcons = new BufferedImage[8];
    public static BufferedImage[] batFrames = new BufferedImage[6];
    public static BufferedImage[] spider1Frames = new BufferedImage[6];
    public static BufferedImage[] spider2Frames = new BufferedImage[6];
    public static BufferedImage floorTile;

    // Load all images & sprite sheets
    public static void loadResources() {
        background = loadImage("/alchemist/resources/bg.png");
        if (background == null) {
            background = createFallbackBackground(900, 600);
        }

        // Floor tile crop
        int tileW = Math.min(32, background.getWidth());
        int tileH = Math.min(32, background.getHeight());
        floorTile = background.getSubimage(0, background.getHeight() - tileH, tileW, tileH);

        // Alchemist sprite sheet (4x2)
        BufferedImage alchSheet = loadImage("/alchemist/resources/alchemist.png");
        if (alchSheet != null) {
            alchemistFrames = sliceAndTrimSheet(alchSheet, 4, 2);
        } else {
            BufferedImage fallback = createFallbackItemsSheet();
            for (int i = 0; i < 8; i++) alchemistFrames[i] = fallback.getSubimage(0, 0, 64, 64);
        }

        // Cauldron sprite sheets (3x4)
        for (int c = 0; c < 4; c++) {
            BufferedImage cSheet = loadImage("/alchemist/resources/cauldron" + (c + 1) + ".png");
            if (cSheet != null) {
                cauldrons[c] = sliceAndTrimSheet(cSheet, 3, 4);
            } else {
                BufferedImage fallback = createFallbackItemsSheet();
                for (int i = 0; i < 12; i++) cauldrons[c][i] = fallback.getSubimage(0, 0, 64, 64);
            }
        }

        // Items & enemy sprite strips
        BufferedImage itemsSheet = loadImage("/alchemist/resources/items.png");
        if (itemsSheet != null) {
            itemIcons = extractSpritesHorizontally(itemsSheet, 8);
        }

        BufferedImage batSheet = loadImage("/alchemist/resources/bat.png");
        if (batSheet != null) {
            batFrames = extractSpritesHorizontally(batSheet, 6);
        }

        BufferedImage sp1Sheet = loadImage("/alchemist/resources/spider1.png");
        if (sp1Sheet != null) {
            spider1Frames = extractSpritesHorizontally(sp1Sheet, 6);
        }

        BufferedImage sp2Sheet = loadImage("/alchemist/resources/spider2.png");
        if (sp2Sheet != null) {
            spider2Frames = extractSpritesHorizontally(sp2Sheet, 6);
        }
    }

    // Horizontal strip slicer (alpha gap detection)
    private static BufferedImage[] extractSpritesHorizontally(BufferedImage sheet, int expectedCount) {
        int w = sheet.getWidth();
        int h = sheet.getHeight();
        boolean[] hasPixel = new boolean[w];

        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) {
                int alpha = (sheet.getRGB(x, y) >> 24) & 0xff;
                if (alpha > 20) {
                    hasPixel[x] = true;
                    break;
                }
            }
        }

        List<BufferedImage> found = new ArrayList<>();
        int startX = -1;
        for (int x = 0; x < w; x++) {
            if (hasPixel[x] && startX == -1) {
                startX = x;
            } else if (!hasPixel[x] && startX != -1) {
                if (x - startX >= 8) {
                    BufferedImage sub = sheet.getSubimage(startX, 0, x - startX, h);
                    found.add(centerSprite(sub));
                }
                startX = -1;
            }
        }
        if (startX != -1 && w - startX >= 8) {
            found.add(centerSprite(sheet.getSubimage(startX, 0, w - startX, h)));
        }

        if (found.size() == expectedCount) {
            return found.toArray(new BufferedImage[0]);
        }
        return sliceAndTrimSheet(sheet, expectedCount, 1);
    }

    // Grid sprite sheet slicer
    private static BufferedImage[] sliceAndTrimSheet(BufferedImage sheet, int cols, int rows) {
        BufferedImage[] frames = new BufferedImage[cols * rows];
        int frameW = sheet.getWidth() / cols;
        int frameH = sheet.getHeight() / rows;
        int idx = 0;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                BufferedImage raw = sheet.getSubimage(c * frameW, r * frameH, frameW, frameH);
                frames[idx++] = centerSprite(raw);
            }
        }
        return frames;
    }

    // Crop transparent padding & center sprite
    private static BufferedImage centerSprite(BufferedImage img) {
        int w = img.getWidth();
        int h = img.getHeight();
        int minX = w, minY = h, maxX = -1, maxY = -1;

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int alpha = (img.getRGB(x, y) >> 24) & 0xff;
                if (alpha > 15) {
                    if (x < minX) minX = x;
                    if (x > maxX) maxX = x;
                    if (y < minY) minY = y;
                    if (y > maxY) maxY = y;
                }
            }
        }
        if (maxX < minX || maxY < minY) return img;

        int spriteW = maxX - minX + 1;
        int spriteH = maxY - minY + 1;
        int boxSize = Math.max(spriteW, spriteH);

        BufferedImage centered = new BufferedImage(boxSize, boxSize, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = centered.createGraphics();
        int targetX = (boxSize - spriteW) / 2;
        int targetY = (boxSize - spriteH) / 2;
        g.drawImage(img.getSubimage(minX, minY, spriteW, spriteH), targetX, targetY, null);
        g.dispose();
        return centered;
    }

    private static BufferedImage loadImage(String path) {
        try {
            URL url = ResourceManager.class.getResource(path);
            if (url != null) {
                return ImageIO.read(url);
            }
        } catch (IOException e) {
            System.err.println("Błąd wczytywania: " + path);
        }
        return null;
    }

    // Fallback background generator
    private static BufferedImage createFallbackBackground(int w, int h) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setPaint(new GradientPaint(0, 0, new Color(35, 25, 45), 0, h, new Color(70, 45, 35)));
        g.fillRect(0, 0, w, h);
        g.dispose();
        return img;
    }

    // Fallback items sheet (256x128)
    private static BufferedImage createFallbackItemsSheet() {
        BufferedImage sheet = new BufferedImage(256, 128, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = sheet.createGraphics();

        // Mushroom
        g.setColor(new Color(235, 225, 200));
        g.fillRoundRect(24, 32, 16, 24, 6, 6);
        g.setColor(new Color(220, 45, 45));
        g.fillArc(10, 8, 44, 40, 0, 180);

        // Herb
        g.setColor(new Color(50, 200, 80));
        g.fillOval(82, 12, 16, 36);
        g.fillOval(94, 18, 16, 32);

        // Crystal
        g.setColor(new Color(60, 190, 255));
        g.fillPolygon(new int[]{160, 176, 160, 144}, new int[]{6, 32, 58, 32}, 4);

        // Golden feather
        g.setColor(new Color(255, 200, 40));
        g.fillOval(210, 10, 28, 44);

        // Bat frames
        for (int f = 0; f < 2; f++) {
            int ox = f * 64;
            g.setColor(new Color(140, 40, 90));
            int wy = (f == 0) ? 80 : 98;
            g.fillPolygon(new int[]{ox + 32, ox + 6, ox + 20}, new int[]{96, wy, 106}, 3);
            g.fillPolygon(new int[]{ox + 32, ox + 58, ox + 44}, new int[]{96, wy, 106}, 3);
            g.setColor(new Color(60, 20, 45));
            g.fillOval(ox + 24, 88, 16, 18);
        }

        // Spider
        g.setColor(new Color(30, 30, 35));
        g.fillOval(144, 82, 32, 28);
        g.setColor(Color.RED);
        g.fillOval(152, 92, 5, 5);
        g.fillOval(163, 92, 5, 5);

        // Acid vial
        g.setColor(new Color(170, 50, 230));
        g.fillOval(206, 84, 36, 36);
        g.setColor(Color.LIGHT_GRAY);
        g.fillRect(218, 72, 12, 14);

        g.dispose();
        return sheet;
    }
}
