
package alchemist;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;
import javax.imageio.ImageIO;
/**
 *
 * @author pawel
 */
public class ResourceManager {
    
    public static BufferedImage background;
    public static BufferedImage[] alchemistFrames = new BufferedImage[8];
    public static BufferedImage[][] cauldrons = new BufferedImage[4][12]; // 4 kolory x 12 klatek (3x4)

    // Wycięte fragmenty obrazu (klatki animacji i obiekty)
    public static BufferedImage[] batFrames = new BufferedImage[2];
    public static BufferedImage mushroomIcon;
    public static BufferedImage herbIcon;
    public static BufferedImage crystalIcon;
    public static BufferedImage featherIcon;
    public static BufferedImage poisonIcon;
    public static BufferedImage spiderIcon;
    public static BufferedImage floorTile;

    public static void loadResources() {
        background = loadImage("/alchemist/resources/bg.png");
        if (background == null) {
            background = createFallbackBackground(900, 600);
        }

        // Wycinanie fragmentu podłogi do TexturePaint
        int tileW = Math.min(32, background.getWidth());
        int tileH = Math.min(32, background.getHeight());
        floorTile = background.getSubimage(0, background.getHeight() - tileH, tileW, tileH);

        // Wczytanie alchemika (siatka 4 kolumny x 2 rzędy)
        BufferedImage alchSheet = loadImage("/alchemist/resources/alchemist.png");
        if (alchSheet != null) {
            alchemistFrames = sliceAndTrimSheet(alchSheet, 4, 2);
        } else {
            BufferedImage fallback = createFallbackItemsSheet();
            for (int i = 0; i < 8; i++) alchemistFrames[i] = fallback.getSubimage(0, 0, 64, 64);
        }

        // Wczytanie 4 kociołków (każdy siatka 3 kolumny x 4 rzędy = 12 klatek)
        for (int c = 0; c < 4; c++) {
            BufferedImage cSheet = loadImage("/alchemist/resources/cauldron" + (c + 1) + ".png");
            if (cSheet != null) {
                cauldrons[c] = sliceAndTrimSheet(cSheet, 3, 4);
            } else {
                BufferedImage fallback = createFallbackItemsSheet();
                for (int i = 0; i < 12; i++) cauldrons[c][i] = fallback.getSubimage(0, 0, 64, 64);
            }
        }
        
        // Wczytanie przedmiotów i przeciwników (opcjonalny arkusz items.png 4x2 lub generowany)
        BufferedImage itemsSheet = loadImage("/alchemist/resources/items.png");
        if (itemsSheet == null) {
            itemsSheet = createFallbackItemsSheet();
        }
        BufferedImage[] items = sliceAndTrimSheet(itemsSheet, 4, 2);
        mushroomIcon = items[0];
        herbIcon = items[1];
        crystalIcon = items[2];
        featherIcon = items[3];
        batFrames[0] = items[4];
        batFrames[1] = items[5];
        spiderIcon = items[6];
        poisonIcon = items[7];
    }

//        // Wycinek tła użyty później jako wzorzec TexturePaint dla kamiennej posadzki
//        floorTile = background.getSubimage(0, 0, 32, 32);
//    
//    }

    // Uniwersalna metoda wycinająca dowolną siatkę (cols x rows) za pomocą getSubimage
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
    
    // Znajduje nieprzezroczyste piksele sprite'a i centruje go w kadrze (wyrównanie do dołu i środka X)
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
        BufferedImage centered = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = centered.createGraphics();
        int targetX = (w - spriteW) / 2;
        int targetY = h - spriteH; // Wyrównanie do dolnej krawędzi (podłogi)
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

    private static BufferedImage createFallbackBackground(int w, int h) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setPaint(new GradientPaint(0, 0, new Color(35, 25, 45), 0, h, new Color(70, 45, 35)));
        g.fillRect(0, 0, w, h);
        g.dispose();
        return img;
    }

    // Generuje arkusz 256x128 (2 rzędy po 4 kafelki 64x64) do wycinania przez getSubimage
    private static BufferedImage createFallbackItemsSheet() {
        BufferedImage sheet = new BufferedImage(256, 128, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = sheet.createGraphics();

        // [0] Grzyb
        g.setColor(new Color(235, 225, 200));
        g.fillRoundRect(24, 32, 16, 24, 6, 6);
        g.setColor(new Color(220, 45, 45));
        g.fillArc(10, 8, 44, 40, 0, 180);

        // [1] Zioło
        g.setColor(new Color(50, 200, 80));
        g.fillOval(82, 12, 16, 36);
        g.fillOval(94, 18, 16, 32);

        // [2] Kryształ
        g.setColor(new Color(60, 190, 255));
        g.fillPolygon(new int[]{160, 176, 160, 144}, new int[]{6, 32, 58, 32}, 4);

        // [3] Złote pióro
        g.setColor(new Color(255, 200, 40));
        g.fillOval(210, 10, 28, 44);

        // [4] i [5] Nietoperz (2 klatki)
        for (int f = 0; f < 2; f++) {
            int ox = f * 64;
            g.setColor(new Color(140, 40, 90));
            int wy = (f == 0) ? 80 : 98;
            g.fillPolygon(new int[]{ox + 32, ox + 6, ox + 20}, new int[]{96, wy, 106}, 3);
            g.fillPolygon(new int[]{ox + 32, ox + 58, ox + 44}, new int[]{96, wy, 106}, 3);
            g.setColor(new Color(60, 20, 45));
            g.fillOval(ox + 24, 88, 16, 18);
        }

        // [6] Pająk
        g.setColor(new Color(30, 30, 35));
        g.fillOval(144, 82, 32, 28);
        g.setColor(Color.RED);
        g.fillOval(152, 92, 5, 5);
        g.fillOval(163, 92, 5, 5);

        // [7] Fiolka Kwasu
        g.setColor(new Color(170, 50, 230));
        g.fillOval(206, 84, 36, 36);
        g.setColor(Color.LIGHT_GRAY);
        g.fillRect(218, 72, 12, 14);

        g.dispose();
        return sheet;
    }
}
