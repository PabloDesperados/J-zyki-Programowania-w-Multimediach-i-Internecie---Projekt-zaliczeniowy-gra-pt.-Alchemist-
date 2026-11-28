
package alchemist.model;

import alchemist.ResourceManager;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Line2D;
import java.awt.image.BufferedImage;
/**
 *
 * @author pawel
 */
public class FallingEntity extends GameObject{
    
    public enum Type {
        // 6 składników alchemicznych (indeksy 0..5 w items.png)
        MUSHROOM(0, true, false, 0, 15),
        HERB(1, true, false, 0, 15),
        MANDRAKE(2, true, false, 0, 20),
        BLUE_CRYSTAL(3, true, false, 0, 20),
        RED_CRYSTAL(4, true, false, 0, 25),
        GOLDEN_FEATHER(5, true, false, 0, 30),
        // 2 fiolki przeszkody (indeksy 6..7 w items.png)
        ACID_VIAL(6, false, false, 15, 10),
        POISON_VIAL(7, false, false, 30, 20),
        // 3 żywych wrogów (animowanych z bat.png, spider1.png, spider2.png)
        BAT(-1, false, true, 20, 25),
        SPIDER_COMMON(-1, false, true, 20, 25),
        SPIDER_VENOM(-1, false, true, 35, 45);

        public final int itemIndex;
        public final boolean isIngredient;
        public final boolean isCreature;
        public final int damage;
        public final int points;

        Type(int itemIndex, boolean isIngredient, boolean isCreature, int damage, int points) {
            this.itemIndex = itemIndex;
            this.isIngredient = isIngredient;
            this.isCreature = isCreature;
            this.damage = damage;
            this.points = points;
        }
    }

    private final Type type;
    private double startX;
    private double angle = 0;
    private double rotSpeed;
    private int animTick = 0;
    private int hp;

    public FallingEntity(Type type, double x, double y, double speedY) {
        super(x, y, type.isCreature ? 56 : 44, type.isCreature ? 56 : 44);
        this.type = type;
        this.startX = x;
        this.vy = speedY;
        this.rotSpeed = (type == Type.ACID_VIAL || type == Type.POISON_VIAL) ? 0.06 : 0.02;
        this.hp = (type == Type.SPIDER_VENOM) ? 2 : 1; // Rzadszy zielony pająk wymaga 2 trafień!
    }

    @Override
    public void update() {
        animTick++;
        y += vy;

        // Proste AI: Nietoperz leci zygzakiem sinusoidalnym, zielony pająk lekko faluje
        if (type == Type.BAT) {
            x = startX + Math.sin(animTick * 0.07) * 45;
        } else if (type == Type.SPIDER_VENOM) {
            x = startX + Math.sin(animTick * 0.05) * 25;
        }

        if (!type.isCreature) {
            angle += rotSpeed;
        }
    }

    @Override
    public void draw(Graphics2D g2d) {
        // Dla pająków rysujemy pajęczą nić z sufitu za pomocą Line2D i BasicStroke (kryterium 2b)
        if (type == Type.SPIDER_COMMON || type == Type.SPIDER_VENOM) {
            g2d.setColor(new Color(220, 220, 230, 160));
            g2d.setStroke(new BasicStroke(1.5f));
            g2d.draw(new Line2D.Double(x + width / 2.0, 105, x + width / 2.0, y + 10));
        }

        BufferedImage img = getCurrentSprite();
        if (img == null) return;

        if (type.isCreature) {
            g2d.drawImage(img, (int) x, (int) y, width, height, null);
        } else {
            // Obrót składników i fiolek podczas spadania z AffineTransform (kryterium 3a)
            AffineTransform old = g2d.getTransform();
            g2d.rotate(angle, x + width / 2.0, y + height / 2.0);
            g2d.drawImage(img, (int) x, (int) y, width, height, null);
            g2d.setTransform(old);
        }
    }

    private BufferedImage getCurrentSprite() {
        int frame = (animTick / 7) % 6;
        return switch (type) {
            case BAT -> ResourceManager.batFrames[frame];
            case SPIDER_COMMON -> ResourceManager.spider1Frames[frame];
            case SPIDER_VENOM -> ResourceManager.spider2Frames[frame];
            default -> (type.itemIndex >= 0) ? ResourceManager.itemIcons[type.itemIndex] : null;
        };
    }

    public boolean hit() {
        hp--;
        if (hp <= 0) {
            active = false;
            return true;
        }
        return false;
    }

    public Type getType() { return type; }
}
