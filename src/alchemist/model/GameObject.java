
package alchemist.model;

import java.awt.Graphics2D;
import java.awt.Rectangle;
/**
 *
 * @author pawel
 */
public abstract class GameObject {
    protected double x, y;
    protected int width, height;
    protected double vx, vy;
    protected boolean active = true;

    public GameObject(double x, double y, int width, int height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    public abstract void update();
    public abstract void draw(Graphics2D g2d);

    public Rectangle getBounds() {
        return new Rectangle((int) x, (int) y, width, height);
    }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public double getX() { return x; }
    public double getY() { return y; }
    public int getWidth() { return width; }
    public int getHeight() { return height; }
}
