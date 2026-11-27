
package alchemist;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.TexturePaint;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.Beans;
import javax.swing.JComponent;
import javax.swing.Timer;
/**
 *
 * @author pawel
 */
public class AlchemistCanvas extends JComponent implements ActionListener {
    
    private Timer gameTimer;
    private int animTick = 0;
    
    // Tymczasowe zmienne stanu do wizualizacji 4 pasków
    private int health = 85, maxHealth = 100;
    private int mana = 70, maxMana = 100;
    private int brewProgress = 40, maxBrew = 100;
    private int knowledgeXp = 25, maxKnowledge = 100;
    private String rankTitle = "Uczeń Alchemii";
    private int level = 1;

    public AlchemistCanvas() {
        setPreferredSize(new Dimension(900, 600));
        setFocusable(true);
        ResourceManager.loadResources();
        // Nie uruchamiamy Timera w trybie podglądu edytora NetBeans Design
        if (!Beans.isDesignTime()) {
            gameTimer = new Timer(16, this);
            gameTimer.start();
        }
    }
    
    @Override
    public void actionPerformed(ActionEvent e) {
        animTick++;
        repaint(); // Wymusza odrysowanie komponentu w wątku EDT
    }
    
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;

        // Bezpieczny podgląd w kreatorze NetBeans Design (eliminuje NullPointerException w edytorze)
        if (Beans.isDesignTime()) {
            g2d.setColor(new Color(40, 30, 55));
            g2d.fillRect(0, 0, getWidth(), getHeight());
            g2d.setColor(new Color(235, 200, 110));
            g2d.setFont(new Font("Serif", Font.BOLD, 22));
            g2d.drawString("AlchemistCanvas (Podgląd komponentu JComponent)", 30, 50);
            return;
        }
        
        if (ResourceManager.background == null) {
            ResourceManager.loadResources();
        }

        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();

        // 1. Tło pracowni
        if (ResourceManager.background != null) {
            g2d.drawImage(ResourceManager.background, 0, 0, w, h, null);
        }

        // 2. Pasek posadzki wypełniony wzorcem TexturePaint
        int floorY = h - 45;
        if (ResourceManager.floorTile != null) {
            TexturePaint floorPattern = new TexturePaint(ResourceManager.floorTile, new Rectangle(0, floorY, 32, 32));
            g2d.setPaint(floorPattern);
            g2d.fillRect(0, floorY, w, 45);
        }

        // 3. Animowany Alchemik (klatki 0..3) i Kociołek (kolor zależny od poziomu, wiersz zależny od postępu wywaru!)
        int cycle = animTick % 200;
        int alchFrame = 0;
        if (cycle >= 140) {
            int breathStep = (cycle - 140) / 10; // wartości 0..5
            int[] breathSequence = {0, 1, 2, 3, 2, 1};
            alchFrame = breathSequence[Math.min(5, breathStep)];
        }
        BufferedImage alchImg = ResourceManager.alchemistFrames[alchFrame];

        // 4. Stabilny kociołek (wycentrowany w centerSprite, dzięki czemu nie skacze na boki!)
        int cauldronColorIdx = (level - 1) % 4;
        int brewStageRow = Math.min(3, (brewProgress * 4) / maxBrew);
        int cauldronFrame = brewStageRow * 3 + ((animTick / 14) % 3);
        BufferedImage cauldronImg = ResourceManager.cauldrons[cauldronColorIdx][cauldronFrame];

        int playerX = w / 2 - 75;
        if (alchImg != null) {
            g2d.drawImage(alchImg, playerX, floorY - 105, 95, 105, null);
        }
        if (cauldronImg != null) {
            g2d.drawImage(cauldronImg, playerX + 75, floorY - 85, 90, 90, null);
        }

        // 5. Panel HUD z 4 paskami
        drawHud(g2d, w);
    }

    private void drawHud(Graphics2D g2d, int width) {
        Composite originalComposite = g2d.getComposite();
        g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.80f));
        g2d.setColor(new Color(18, 14, 28));
        g2d.fillRoundRect(10, 10, width - 20, 95, 16, 16);
        g2d.setComposite(originalComposite);

        g2d.setColor(new Color(180, 150, 90));
        g2d.setStroke(new BasicStroke(2f));
        g2d.drawRoundRect(10, 10, width - 20, 95, 16, 16);

        // 4 paski stanu rysowane z GradientPaint (kryterium 2b)
        drawStatBar(g2d, 25, 22, 180, 16, health, maxHealth, new Color(180, 30, 30), new Color(255, 90, 90), "Zdrowie");
        drawStatBar(g2d, 25, 44, 180, 16, mana, maxMana, new Color(25, 80, 190), new Color(80, 180, 255), "Mana");
        drawStatBar(g2d, 25, 66, 180, 16, brewProgress, maxBrew, new Color(40, 150, 60), new Color(110, 240, 120), "Wywar");
        drawStatBar(g2d, 25, 86, 180, 12, knowledgeXp, maxKnowledge, new Color(180, 130, 20), new Color(255, 215, 70), "Wiedza");

        // Podgląd wyciętych ikon receptury na środku HUD
        g2d.setColor(new Color(240, 225, 190));
        g2d.setFont(new Font("Serif", Font.BOLD, 15));
        g2d.drawString("Receptura (Poziom " + level + "):", 240, 32);

        if (ResourceManager.mushroomIcon != null) g2d.drawImage(ResourceManager.mushroomIcon, 240, 40, 36, 36, null);
        g2d.drawString("0/3", 280, 64);

        if (ResourceManager.herbIcon != null) g2d.drawImage(ResourceManager.herbIcon, 330, 40, 36, 36, null);
        g2d.drawString("0/2", 370, 64);

        // Informacja o randze i autorze po prawej
        g2d.setColor(new Color(255, 215, 100));
        g2d.drawString("Ranga: " + rankTitle, width - 240, 35);
        g2d.setColor(Color.LIGHT_GRAY);
        g2d.setFont(new Font("SansSerif", Font.PLAIN, 12));
        g2d.drawString("Sterowanie: A/D - ruch | LPM - iskra", width - 240, 60);
    }

    private void drawStatBar(Graphics2D g2d, int x, int y, int w, int h, int val, int max, Color c1, Color c2, String label) {
        g2d.setColor(new Color(40, 35, 50));
        g2d.fillRoundRect(x, y, w, h, 8, 8);

        int fillW = (int) ((double) val / max * w);
        if (fillW > 0) {
            GradientPaint gp = new GradientPaint(x, y, c1, x + w, y, c2);
            g2d.setPaint(gp);
            g2d.fill(new RoundRectangle2D.Float(x, y, fillW, h, 8, 8));
        }

        g2d.setColor(new Color(200, 190, 210));
        g2d.setStroke(new BasicStroke(1.2f));
        g2d.drawRoundRect(x, y, w, h, 8, 8);

        g2d.setColor(Color.WHITE);
        g2d.setFont(new Font("SansSerif", Font.BOLD, 10));
        g2d.drawString(label + ": " + val + "/" + max, x + 8, y + h - 3);
    }
}
