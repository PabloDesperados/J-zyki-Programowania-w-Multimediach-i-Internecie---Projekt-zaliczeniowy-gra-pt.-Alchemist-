
package alchemist.model;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.Point2D;
/**
 *
 * @author pawel
 */
public class VenomShot extends GameObject{
    private final int damage = 15;

    public VenomShot(double startX, double startY, double speedY) {
        super(startX - 5, startY, 10, 10);
        this.vy = speedY;
    }

    @Override
    public void update() {
        y += vy;
        if (y > 800) {
            active = false;
        }
    }

    @Override
    public void draw(Graphics2D g2d) {
        Point2D center = new Point2D.Float((float) (x + 5), (float) (y + 5));
        RadialGradientPaint rgp = new RadialGradientPaint(
                center, 6f,
                new float[]{0.0f, 0.6f, 1.0f},
                new Color[]{new Color(200, 255, 150), new Color(50, 220, 70), new Color(20, 120, 30, 0)}
        );
        g2d.setPaint(rgp);
        g2d.fillOval((int) x, (int) y, 10, 10);
    }

    public int getDamage() {
        return damage;
    }
}
