
package alchemist.model;

import alchemist.ResourceManager;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
/**
 *
 * @author pawel
 */
public class Player extends GameObject{
    private boolean moveLeft, moveRight;
    private boolean facingRight = true;
    private double speed = 6.5;
    private int animTick = 0;
    private int cauldronColorIdx = 0;
    private int brewStageRow = 0;
    private boolean shieldActive = false;
    private int shieldTimer = 0;

    public Player(double x, double y) {
        super(x, y, 165, 105);
    }

    public void update(int screenWidth) {
        animTick++;
        if (moveLeft) {
            x -= speed;
            facingRight = false;
        }
        if (moveRight) {
            x += speed;
            facingRight = true;
        }
        if (x < 10) x = 10;
        if (x + width > screenWidth - 10) x = screenWidth - 10 - width;

        if (shieldActive) {
            shieldTimer--;
            if (shieldTimer <= 0) shieldActive = false;
        }
    }

    @Override
    public void update() {}

    @Override
    public void draw(Graphics2D g2d) {
        // Cykliczna animacja oddychania co ok. 3 sekundy
        int cycle = animTick % 200;
        int alchFrame = 0;
        if (cycle >= 140) {
            int step = Math.min(5, (cycle - 140) / 10);
            int[] seq = {0, 1, 2, 3, 2, 1};
            alchFrame = seq[step];
        }
        BufferedImage alchImg = ResourceManager.alchemistFrames[alchFrame];

        int cauldronFrame = brewStageRow * 3 + ((animTick / 14) % 3);
        BufferedImage cauldronImg = ResourceManager.cauldrons[cauldronColorIdx][cauldronFrame];

        int alchX = facingRight ? (int) x : (int) x + 75;
        int cauldronX = facingRight ? (int) x + 75 : (int) x;

        if (alchImg != null) {
            if (facingRight) {
                g2d.drawImage(alchImg, alchX, (int) y, 95, 105, null);
            } else {
                // Odbicie lustrzane postaci, gdy idzie w lewo
                g2d.drawImage(alchImg, alchX + 95, (int) y, -95, 105, null);
            }
        }

        if (cauldronImg != null) {
            g2d.drawImage(cauldronImg, cauldronX, (int) y + 18, 90, 90, null);
        }

        // Magiczna tarcza ochronna (PPM) rysowana z AlphaComposite
        if (shieldActive) {
            Composite old = g2d.getComposite();
            g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.35f));
            g2d.setColor(new Color(80, 200, 255));
            g2d.fillOval((int) x - 10, (int) y - 10, width + 20, height + 20);
            g2d.setComposite(old);
            g2d.setColor(new Color(140, 230, 255));
            g2d.setStroke(new BasicStroke(2f));
            g2d.drawOval((int) x - 10, (int) y - 10, width + 20, height + 20);
        }
    }

    // Hitbox samego kociołka (do łapania składników)
    public Rectangle getCauldronBounds() {
        int cx = facingRight ? (int) x + 82 : (int) x + 8;
        return new Rectangle(cx, (int) y + 25, 74, 75);
    }

    public double getWandX() { return facingRight ? x + 65 : x + 95; }
    public double getWandY() { return y + 45; }

    public void setMoveLeft(boolean moveLeft) { this.moveLeft = moveLeft; }
    public void setMoveRight(boolean moveRight) { this.moveRight = moveRight; }
    public void setCauldronAppearance(int colorIdx, int stageRow) {
        this.cauldronColorIdx = colorIdx % 4;
        this.brewStageRow = Math.min(3, Math.max(0, stageRow));
    }
    public void activateShield(int frames) {
        this.shieldActive = true;
        this.shieldTimer = frames;
    }
    public boolean isShieldActive() { return shieldActive; }
}
