
package alchemist.model;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.Point2D;
/**
 *
 * @author pawel
 */
public class MagicBolt extends GameObject{
    private int life = 90;

    public MagicBolt(double startX, double startY, double targetX, double targetY) {
        super(startX - 8, startY - 8, 16, 16);
        double dx = targetX - startX;
        double dy = targetY - startY;
        double dist = Math.hypot(dx, dy);
        double speed = 11.0;
        if (dist > 0) {
            this.vx = (dx / dist) * speed;
            this.vy = (dy / dist) * speed;
        } else {
            this.vy = -speed;
        }
    }

    @Override
    public void update() {
        x += vx;
        y += vy;
        life--;
        if (life <= 0 || y < 95 || x < 0 || x > 1200) {
            active = false;
        }
    }

    @Override
    public void draw(Graphics2D g2d) {
        Point2D center = new Point2D.Float((float) (x + 8), (float) (y + 8));
        RadialGradientPaint rgp = new RadialGradientPaint(
                center, 10f,
                new float[]{0.0f, 0.5f, 1.0f},
                new Color[]{Color.WHITE, new Color(80, 210, 255), new Color(40, 100, 255, 0)}
        );
        g2d.setPaint(rgp);
        g2d.fillOval((int) x - 2, (int) y - 2, 20, 20);
    }
}
