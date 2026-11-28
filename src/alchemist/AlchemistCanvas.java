
package alchemist;

import alchemist.model.FallingEntity;
import alchemist.model.MagicBolt;
import alchemist.model.Player;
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
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;
import java.beans.Beans;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import javax.swing.JComponent;
import javax.swing.Timer;
/**
 *
 * @author pawel
 */
public class AlchemistCanvas extends JComponent implements ActionListener {
    
    private Timer gameTimer;
    private int animTick = 0;
    private final Random random = new Random();
    
    private Player player = new Player(370, 450);
    private final List<FallingEntity> fallingEntities = new ArrayList<>();
    private final List<MagicBolt> bolts = new ArrayList<>();
    private int mouseX = 450, mouseY = 300;
    
    // 4 paski stanu
    private int health = 100, maxHealth = 100;
    private int mana = 100, maxMana = 100;
    private int brewProgress = 25, maxBrew = 100;
    private int knowledgeXp = 20, maxKnowledge = 100;
    private String rankTitle = "Uczeń Alchemii";
    private int level = 1;
    private int score = 0;

    public AlchemistCanvas() {
        setPreferredSize(new Dimension(900, 600));
        setFocusable(true);
        initControls();
        ResourceManager.loadResources();
        // Nie uruchamiamy Timera w trybie podglądu edytora NetBeans Design
        if (!Beans.isDesignTime()) {
            gameTimer = new Timer(16, this);
            gameTimer.start();
        }
    }
    
    private void initControls() {
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                int code = e.getKeyCode();
                if (code == KeyEvent.VK_A || code == KeyEvent.VK_LEFT) player.setMoveLeft(true);
                if (code == KeyEvent.VK_D || code == KeyEvent.VK_RIGHT) player.setMoveRight(true);
            }

            @Override
            public void keyReleased(KeyEvent e) {
                int code = e.getKeyCode();
                if (code == KeyEvent.VK_A || code == KeyEvent.VK_LEFT) player.setMoveLeft(false);
                if (code == KeyEvent.VK_D || code == KeyEvent.VK_RIGHT) player.setMoveRight(false);
            }
        });

        MouseAdapter mouseHandler = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                mouseX = e.getX();
                mouseY = e.getY();
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                mouseX = e.getX();
                mouseY = e.getY();
            }

            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                if (e.getButton() == MouseEvent.BUTTON1 && mana >= 12) {
                    // LPM: Strzał magiczną iskrą w kierunku kursora
                    mana -= 12;
                    bolts.add(new MagicBolt(player.getWandX(), player.getWandY(), e.getX(), e.getY()));
                } else if (e.getButton() == MouseEvent.BUTTON3 && mana >= 35 && !player.isShieldActive()) {
                    // PPM: Magiczna tarcza ochronna na 2.5 sekundy
                    mana -= 35;
                    player.activateShield(150);
                }
            }
        };
        addMouseListener(mouseHandler);
        addMouseMotionListener(mouseHandler);
    }
    
    @Override
    public void actionPerformed(ActionEvent e) {
        if (player == null) {
            player = new Player(370, 450);
        }
        if (!isFocusOwner()) {
            requestFocusInWindow();
        }
        animTick++;
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        // Powolna regeneracja Many
        if (animTick % 12 == 0 && mana < maxMana) {
            mana++;
        }

        // Aktualizacja pozycji gracza na linii podłogi
        player.setCauldronAppearance(level - 1, (brewProgress * 4) / maxBrew);
        player.update(w);

        // Generowanie spadających składników i przeciwników co ~55 klatek
        if (animTick % 55 == 0) {
            spawnRandomEntity(w);
        }

        // Aktualizacja pocisków i sprawdzanie trafień we wrogów/fiolki
        Iterator<MagicBolt> boltIt = bolts.iterator();
        while (boltIt.hasNext()) {
            MagicBolt b = boltIt.next();
            b.update();
            for (FallingEntity fe : fallingEntities) {
                if (fe.isActive() && !fe.getType().isIngredient && b.getBounds().intersects(fe.getBounds())) {
                    b.setActive(false);
                    if (fe.hit()) {
                        score += fe.getType().points;
                        knowledgeXp = Math.min(maxKnowledge, knowledgeXp + 10);
                    }
                    break;
                }
            }
            if (!b.isActive()) boltIt.remove();
        }

        // Aktualizacja spadających obiektów i kolizja z kociołkiem
        Iterator<FallingEntity> entIt = fallingEntities.iterator();
        while (entIt.hasNext()) {
            FallingEntity fe = entIt.next();
            fe.update();

            if (fe.isActive() && fe.getBounds().intersects(player.getCauldronBounds())) {
                if (fe.getType().isIngredient) {
                    score += fe.getType().points;
                    brewProgress = Math.min(maxBrew, brewProgress + 20);
                    if (fe.getType() == FallingEntity.Type.BLUE_CRYSTAL) {
                        mana = Math.min(maxMana, mana + 25);
                    }
                } else {
                    if (!player.isShieldActive()) {
                        health = Math.max(0, health - fe.getType().damage);
                    }
                }
                fe.setActive(false);
            }

            if (fe.getY() > h - 45 || !fe.isActive()) {
                entIt.remove();
            }
        }

        repaint(); // Wymusza odrysowanie komponentu w wątku EDT
    }
    
    private void spawnRandomEntity(int screenWidth) {
        int spawnX = 40 + random.nextInt(Math.max(100, screenWidth - 100));
        double speed = 2.2 + (level * 0.35) + random.nextDouble();
        int roll = random.nextInt(100);

        FallingEntity.Type chosen;
        if (roll < 55) {
            // Składniki alchemiczne (indeksy 0..5)
            FallingEntity.Type[] ingredients = {
                FallingEntity.Type.MUSHROOM, FallingEntity.Type.HERB, FallingEntity.Type.MANDRAKE,
                FallingEntity.Type.BLUE_CRYSTAL, FallingEntity.Type.RED_CRYSTAL, FallingEntity.Type.GOLDEN_FEATHER
            };
            chosen = ingredients[random.nextInt(ingredients.length)];
        } else if (roll < 72) {
            chosen = FallingEntity.Type.ACID_VIAL; // słabsza przeszkoda
        } else if (roll < 80) {
            chosen = FallingEntity.Type.POISON_VIAL; // mocniejsza przeszkoda
        } else if (roll < 90) {
            chosen = FallingEntity.Type.BAT;
        } else if (roll < 97) {
            chosen = FallingEntity.Type.SPIDER_COMMON;
        } else {
            chosen = FallingEntity.Type.SPIDER_VENOM; // rzadki zielony pająk!
        }

        fallingEntities.add(new FallingEntity(chosen, spawnX, 105, speed));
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
        
        try {
            if (ResourceManager.background == null) ResourceManager.loadResources();

            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;

            g2d.drawImage(ResourceManager.background, 0, 0, w, h, null);

            int floorY = h - 45;
            if (ResourceManager.floorTile != null) {
                TexturePaint floorPattern = new TexturePaint(ResourceManager.floorTile, new Rectangle(0, floorY, 32, 32));
                g2d.setPaint(floorPattern);
                g2d.fillRect(0, floorY, w, 45);
            }

            // Celownik laserowy od różdżki do kursora (przerywana linia BasicStroke)
            g2d.setColor(new Color(120, 220, 255, 90));
            g2d.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 0, new float[]{6, 6}, 0));
            g2d.draw(new Line2D.Double(player.getWandX(), player.getWandY(), mouseX, mouseY));

            for (FallingEntity fe : fallingEntities) fe.draw(g2d);
            for (MagicBolt b : bolts) b.draw(g2d);
            player.draw(g2d);

            drawHud(g2d, w);
        } catch (Exception ignored) {
        }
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

//        if (ResourceManager.mushroomIcon != null) g2d.drawImage(ResourceManager.mushroomIcon, 240, 40, 36, 36, null);
//        g2d.drawString("0/3", 280, 64);
//
//        if (ResourceManager.herbIcon != null) g2d.drawImage(ResourceManager.herbIcon, 330, 40, 36, 36, null);
//        g2d.drawString("0/2", 370, 64);

        if (ResourceManager.itemIcons[0] != null) g2d.drawImage(ResourceManager.itemIcons[0], 235, 42, 38, 38, null);
        g2d.drawString("Grzyby", 278, 66);

        if (ResourceManager.itemIcons[1] != null) g2d.drawImage(ResourceManager.itemIcons[1], 345, 42, 38, 38, null);
        g2d.drawString("Zioła", 388, 66);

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
