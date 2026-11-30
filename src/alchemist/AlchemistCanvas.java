
package alchemist;

import alchemist.model.FallingEntity;
import alchemist.model.MagicBolt;
import alchemist.model.Player;
import alchemist.model.Recipe;
import alchemist.model.VenomShot;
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
import java.util.Map;
import java.util.Random;
import javax.swing.JComponent;
import javax.swing.Timer;
/**
 *
 * @author pawel
 */
public class AlchemistCanvas extends JComponent implements ActionListener {
    // Stany gry (Menu, Legenda, Plansza fabularna, Rozgrywka, Pauza, Koniec gry)
    public enum GameState { MENU, LEGEND, STORY, PLAYING, PAUSED, GAME_OVER }

    // Poziomy trudności wpływające na szybkość spadania, obrażenia oraz tempo fal
    public enum Difficulty {
        EASY("Łatwy", 0.8, 0.75, 65),
        NORMAL("Normalny", 1.0, 1.0, 52),
        HARD("Trudny", 1.3, 1.4, 38);

        public final String label;
        public final double speedMult;
        public final double damageMult;
        public final int spawnInterval;

        Difficulty(String label, double speedMult, double damageMult, int spawnInterval) {
            this.label = label;
            this.speedMult = speedMult;
            this.damageMult = damageMult;
            this.spawnInterval = spawnInterval;
        }
    }

    private GameState state = GameState.MENU;
    private Difficulty difficulty = Difficulty.NORMAL;

    private Timer gameTimer;
    private int animTick = 0;
    private final Random random = new Random();

    private Player player = new Player(370, 450);
    private final List<FallingEntity> fallingEntities = new ArrayList<>();
    private final List<MagicBolt> bolts = new ArrayList<>();
    private final List<VenomShot> venomShots = new ArrayList<>();
    private int mouseX = 450, mouseY = 300;

    // 4 paski stanu + system rang alchemika
    private int health = 100, maxHealth = 100;
    private int mana = 100, maxMana = 100;
    private int brewProgress = 0, maxBrew = 100;
    private int knowledgeXp = 0, maxKnowledge = 100;
    private int rankIndex = 0;
    private final String[] ranks = {"Uczeń Alchemii", "Czeladnik", "Mistrz Alchemii", "Nadworny Arcymag"};

    private int level = 1;
    private int score = 0;
    private int cauldronColorIdx = 0;
    // Przyciski na ekranie Game Over
    private final Rectangle btnRetry = new Rectangle(230, 340, 200, 44);
    private final Rectangle btnToMenu = new Rectangle(470, 340, 200, 44);
    private Recipe currentRecipe;
    private String floatingMessage = "";
    private int floatingMsgTimer = 0;

    // Klikalne przyciski w Menu Głównym
    private final Rectangle btnStart = new Rectangle(330, 220, 240, 44);
    private final Rectangle btnDiff = new Rectangle(330, 278, 240, 44);
    private final Rectangle btnLegend = new Rectangle(330, 336, 240, 44);
    private final Rectangle btnExit = new Rectangle(330, 394, 240, 44);

    public AlchemistCanvas() {
        setPreferredSize(new Dimension(900, 600));
        setFocusable(true);
        initControls();
        ResourceManager.loadResources();

        // Nie uruchamiamy Timera i dźwięku w trybie podglądu edytora NetBeans Design
        if (!Beans.isDesignTime()) {
            SoundManager.startBackgroundMusic();
            gameTimer = new Timer(16, this);
            gameTimer.start();
        }
    }

    // Rozpoczęcie nowej rozgrywki od poziomu 1 i wyzerowanie statystyk
    private void startNewGame() {
        level = 1;
        score = 0;
        health = maxHealth;
        mana = maxMana;
        knowledgeXp = 0;
        rankIndex = 0;
        startLevel(1);
    }

    // Przygotowanie konkretnego poziomu, receptury i planszy fabularnej
    private void startLevel(int lvl) {
        this.level = lvl;
        this.currentRecipe = Recipe.createForLevel(lvl);
        this.brewProgress = 0;
        this.fallingEntities.clear();
        this.bolts.clear();
        this.venomShots.clear();
        
        // Poziomy 1..4 mają przypisane 4 kolejne kolory kociołka, od poziomu 5 (Endless) kolor losuje się inny niż poprzedni
        if (lvl <= 4) {
            this.cauldronColorIdx = lvl - 1;
        } else {
            int nextColor;
            do {
                nextColor = random.nextInt(4);
            } while (nextColor == this.cauldronColorIdx);
            this.cauldronColorIdx = nextColor;
        }
        
        this.player = new Player(Math.max(100, getWidth() / 2 - 80), Math.max(300, getHeight() - 150));
        // Kociołek zawsze startuje od 1. wiersza (spokojne parowanie) i zmienia kolor wraz z poziomem
        this.player.setCauldronAppearance(lvl - 1, 0);
        this.player.setCauldronAppearance(cauldronColorIdx, 0);
        this.state = GameState.STORY;
    }

    // Wyświetlenie krótkiego komunikatu informacyjnego na ekranie
    private void showNotice(String msg) {
        floatingMessage = msg;
        floatingMsgTimer = 90;
    }

    // Dodawanie punktów Wiedzy (XP) i obsługa awansu rangi alchemika
    private void gainKnowledge(int xp) {
        knowledgeXp += xp;
        while (knowledgeXp >= maxKnowledge) {
            knowledgeXp -= maxKnowledge;
            if (rankIndex < ranks.length - 1) {
                rankIndex++;
                maxMana += 15;
                mana = maxMana;
                showNotice("Awans rangi: " + ranks[rankIndex] + "! (+15 Max Many)");
            } else {
                score += 100;
                showNotice("Mistrzowska wiedza! +100 pkt");
            }
        }
    }

    private void initControls() {
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                int code = e.getKeyCode();
                if (code == KeyEvent.VK_A || code == KeyEvent.VK_LEFT) player.setMoveLeft(true);
                if (code == KeyEvent.VK_D || code == KeyEvent.VK_RIGHT) player.setMoveRight(true);

                // Klawisz M: Wyciszenie / włączenie muzyki i efektów dźwiękowych
                if (code == KeyEvent.VK_M) {
                    SoundManager.toggleMute();
                    showNotice(SoundManager.isMuted() ? "Dźwięk wyciszony" : "Dźwięk włączony");
                }

                // Obsługa Spacji / P (start z planszy fabularnej oraz pauza w trakcie gry)
                if (code == KeyEvent.VK_SPACE || code == KeyEvent.VK_P) {
                    if (state == GameState.STORY) {
                        state = GameState.PLAYING;
                    } else if (state == GameState.PLAYING) {
                        state = GameState.PAUSED;
                    } else if (state == GameState.PAUSED) {
                        state = GameState.PLAYING;
                    }
                } else if (code == KeyEvent.VK_R && (state == GameState.GAME_OVER || state == GameState.PAUSED)) {
                    startNewGame();
                } else if (code == KeyEvent.VK_ESCAPE) {
                    if (state == GameState.PLAYING || state == GameState.PAUSED || state == GameState.LEGEND) {
                        state = GameState.MENU;
                    }
                }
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
                int mx = e.getX();
                int my = e.getY();

                // Kliknięcia przycisków w Menu Głównym
                if (state == GameState.MENU) {
                    if (btnStart.contains(mx, my)) {
                        startNewGame();
                    } else if (btnDiff.contains(mx, my)) {
                        Difficulty[] vals = Difficulty.values();
                        difficulty = vals[(difficulty.ordinal() + 1) % vals.length];
                    } else if (btnLegend.contains(mx, my)) {
                        state = GameState.LEGEND;
                    } else if (btnExit.contains(mx, my)) {
                        System.exit(0);
                    }
                    return;
                }

                // Powrót z ekranu Legendy do Menu
                if (state == GameState.LEGEND) {
                    state = GameState.MENU;
                    return;
                }

                // Przejście z ekranu fabularnego do rozgrywki
                if (state == GameState.STORY) {
                    state = GameState.PLAYING;
                    return;
                }

                // Restart po przegranej
                if (state == GameState.GAME_OVER) {
                    if (btnRetry.contains(mx, my)) {
                        startNewGame();
                    } else if (btnToMenu.contains(mx, my)) {
                        state = GameState.MENU;
                    }
                    return;
                }

                if (state == GameState.PLAYING) {
                    if (e.getButton() == MouseEvent.BUTTON1 && mana >= 10) {
                        mana -= 10;
                        bolts.add(new MagicBolt(player.getWandX(), player.getWandY(), mx, my));
                        SoundManager.playEvent("shoot");
                    } else if (e.getButton() == MouseEvent.BUTTON3 && mana >= 35 && !player.isShieldActive()) {
                        mana -= 35;
                        player.activateShield(150);
                        SoundManager.playEvent("catch");
                        showNotice("Tarcza aktywna!");
                    }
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
        if (floatingMsgTimer > 0) floatingMsgTimer--;

        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        if (state != GameState.PLAYING) {
            repaint();
            return;
        }

        // Powolna regeneracja Many (przyspiesza wraz z wyższą rangą alchemika)
        int manaRegenRate = Math.max(6, 13 - rankIndex * 2);
        if (animTick % manaRegenRate == 0 && mana < maxMana) {
            mana++;
        }

        // Aktualizacja pozycji gracza oraz stopnia wrzenia wywaru w kociołku (wiersz 0..3)
        brewProgress = currentRecipe.getProgressPercent();
        int stageRow = Math.min(3, (brewProgress * 4) / 100);
        player.setCauldronAppearance(cauldronColorIdx, stageRow);
        player.update(w);

        // Generowanie spadających składników i przeciwników zależnie od trudności i poziomu
        int interval = Math.max(22, difficulty.spawnInterval - (level * 2));
        if (animTick % interval == 0) {
            spawnSmartEntity(w);
        }

        // Aktualizacja pocisków i sprawdzanie trafień we wrogów/fiolki
        Iterator<MagicBolt> boltIt = bolts.iterator();
        while (boltIt.hasNext()) {
            MagicBolt b = boltIt.next();
            b.update();
            for (FallingEntity fe : fallingEntities) {
                if (fe.isActive() && !fe.getType().isIngredient && b.getBounds().intersects(fe.getBounds())) {
                    b.setActive(false);
                    SoundManager.playEvent("hit");
                    if (fe.hit()) {
                        score += fe.getType().points;
                        gainKnowledge(12);
                    }
                    break;
                }
            }
            if (!b.isActive()) boltIt.remove();
        }
        
        Iterator<VenomShot> venomIt = venomShots.iterator();
        while (venomIt.hasNext()) {
            VenomShot vs = venomIt.next();
            vs.update();
            if (vs.isActive() && vs.getBounds().intersects(player.getBounds())) {
                vs.setActive(false);
                SoundManager.playEvent("hit");
                if (!player.isShieldActive()) {
                    int dmg = (int) Math.round(vs.getDamage() * difficulty.damageMult);
                    health = Math.max(0, health - dmg);
                    showNotice("Trafienie jadem! -" + dmg + " HP");
                } else {
                    showNotice("Tarcza zablokowała jad!");
                }
            }
            if (vs.getY() > h - 45 || !vs.isActive()) {
                venomIt.remove();
            }
        }

        // Aktualizacja spadających obiektów i kolizja z kociołkiem
        Iterator<FallingEntity> entIt = fallingEntities.iterator();
        while (entIt.hasNext()) {
            FallingEntity fe = entIt.next();
            fe.update();
            
            if (fe.isActive() && fe.getType() == FallingEntity.Type.SPIDER_VENOM && animTick % 95 == 0 && fe.getY() < h - 180) {
                venomShots.add(new VenomShot(fe.getX() + fe.getWidth() / 2.0, fe.getY() + fe.getHeight(), 5.2 * difficulty.speedMult));
            }

            if (fe.isActive() && fe.getBounds().intersects(player.getCauldronBounds())) {
                FallingEntity.Type t = fe.getType();
                if (t.isIngredient) {
                    SoundManager.playEvent("catch");
                    if (currentRecipe.needsIngredient(t)) {
                        currentRecipe.collect(t);
                        score += t.points;
                        gainKnowledge(8);
                        if (t == FallingEntity.Type.BLUE_CRYSTAL) mana = Math.min(maxMana, mana + 25);
                        if (t == FallingEntity.Type.HERB) health = Math.min(maxHealth, health + 10);
                    } else if (currentRecipe.isPartOfRecipe(t)) {
                        score += 5;
                    } else {
                        score = Math.max(0, score - 10);
                        showNotice("Zły składnik! (-10 pkt)");
                    }
                } else {
                    SoundManager.playEvent("hit");
                    if (!player.isShieldActive()) {
                        int dmg = (int) Math.round(t.damage * difficulty.damageMult);
                        health = Math.max(0, health - dmg);
                        showNotice("Trafienie! -" + dmg + " HP");
                    } else {
                        showNotice("Tarcza zablokowała atak!");
                    }
                }
                fe.setActive(false);
            }

            if (fe.getY() > h - 45 || !fe.isActive()) {
                entIt.remove();
            }
        }

        // Sprawdzenie czy cała receptura została uwarzona -> awans na kolejny poziom fabularny
        if (currentRecipe.isComplete()) {
            SoundManager.playEvent("levelup");
            score += 100 * level;
            gainKnowledge(35);
            startLevel(level + 1);
        }

        // Sprawdzenie warunku przegranej
        if (health <= 0) {
            SoundManager.playEvent("hit");
            state = GameState.GAME_OVER;
        }

        repaint();
    }

    private void spawnSmartEntity(int screenWidth) {
        int spawnX = 40 + random.nextInt(Math.max(100, screenWidth - 100));
        double speed = (2.1 + (level * 0.3) + random.nextDouble()) * difficulty.speedMult;
        int roll = random.nextInt(100);

        FallingEntity.Type chosen;
        if (roll < 58) {
            List<FallingEntity.Type> needed = new ArrayList<>();
            for (FallingEntity.Type t : currentRecipe.getRequired().keySet()) {
                if (currentRecipe.needsIngredient(t)) needed.add(t);
            }
            if (!needed.isEmpty() && random.nextInt(100) < 65) {
                chosen = needed.get(random.nextInt(needed.size()));
            } else {
                FallingEntity.Type[] allIng = {
                    FallingEntity.Type.MUSHROOM, FallingEntity.Type.HERB, FallingEntity.Type.MANDRAKE,
                    FallingEntity.Type.BLUE_CRYSTAL, FallingEntity.Type.RED_CRYSTAL, FallingEntity.Type.GOLDEN_FEATHER
                };
                chosen = allIng[random.nextInt(allIng.length)];
            }
        } else if (roll < 73) {
            chosen = FallingEntity.Type.ACID_VIAL;
        } else if (roll < 81) {
            chosen = FallingEntity.Type.POISON_VIAL;
        } else if (roll < 91) {
            chosen = FallingEntity.Type.BAT;
        } else if (roll < 97) {
            chosen = FallingEntity.Type.SPIDER_COMMON;
        } else {
            chosen = FallingEntity.Type.SPIDER_VENOM;
        }

        fallingEntities.add(new FallingEntity(chosen, spawnX, 105, speed));
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;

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

            // Tło pracowni i kamienna posadzka (wzorzec TexturePaint)
            g2d.drawImage(ResourceManager.background, 0, 0, w, h, null);
            int floorY = h - 45;
            if (ResourceManager.floorTile != null) {
                TexturePaint floorPattern = new TexturePaint(ResourceManager.floorTile, new Rectangle(0, floorY, 32, 32));
                g2d.setPaint(floorPattern);
                g2d.fillRect(0, floorY, w, 45);
            }

            if (state == GameState.MENU) {
                drawMenuScreen(g2d, w, h);
                return;
            }

            if (state == GameState.LEGEND) {
                drawLegendScreen(g2d, w, h);
                return;
            }

            // Celownik laserowy od różdżki do kursora (przerywana linia BasicStroke)
            if (state == GameState.PLAYING) {
                g2d.setColor(new Color(120, 220, 255, 90));
                g2d.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 0, new float[]{6, 6}, 0));
                g2d.draw(new Line2D.Double(player.getWandX(), player.getWandY(), mouseX, mouseY));
            }

            for (FallingEntity fe : fallingEntities) fe.draw(g2d);
            for (MagicBolt b : bolts) b.draw(g2d);
            for (VenomShot vs : venomShots) vs.draw(g2d);
            player.draw(g2d);

            drawHud(g2d, w);

            if (floatingMsgTimer > 0 && !floatingMessage.isEmpty()) {
                g2d.setFont(new Font("SansSerif", Font.BOLD, 16));
                g2d.setColor(new Color(255, 230, 120));
                g2d.drawString(floatingMessage, w / 2 - 110, 135);
            }

            if (state == GameState.STORY) {
                drawStoryOverlay(g2d, w, h);
            } else if (state == GameState.PAUSED) {
                drawCenterModal(g2d, w, h, "PAUZA", "Naciśnij SPACJĘ aby wznowić, R aby zrestartować lub ESC do Menu.");
            } else if (state == GameState.GAME_OVER) {
                drawGameOverOverlay(g2d, w, h);
            }
        } catch (Exception ignored) {
        }
    }

    // Rysowanie Menu Głównego z przyciskami
    private void drawMenuScreen(Graphics2D g2d, int w, int h) {
        Composite old = g2d.getComposite();
        g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.72f));
        g2d.setColor(new Color(15, 10, 25));
        g2d.fillRect(0, 0, w, h);
        g2d.setComposite(old);

        int cx = w / 2 - 120;
        btnStart.setLocation(cx, 215);
        btnDiff.setLocation(cx, 273);
        btnLegend.setLocation(cx, 331);
        btnExit.setLocation(cx, 389);

        g2d.setColor(new Color(255, 210, 90));
        g2d.setFont(new Font("Serif", Font.BOLD, 44));
        g2d.drawString("ALCHEMIK I KOCIOŁEK", w / 2 - 245, 120);

        g2d.setColor(new Color(210, 200, 220));
        g2d.setFont(new Font("SansSerif", Font.PLAIN, 16));
        g2d.drawString("Uwarz królewskie eliksiry i obroń pracownię przed plagą!", w / 2 - 205, 158);

        drawButton(g2d, btnStart, "NOWA GRA");
        drawButton(g2d, btnDiff, "Trudność: " + difficulty.label);
        drawButton(g2d, btnLegend, "LEGENDA / OBIEKTY");
        drawButton(g2d, btnExit, "WYJŚCIE");

        g2d.setColor(new Color(180, 170, 150));
        g2d.setFont(new Font("SansSerif", Font.ITALIC, 13));
        g2d.drawString("Autor: Paweł Plaskacz | A/D: Ruch | LPM: Iskra | PPM: Tarcza | M: Dźwięk", w / 2 - 235, h - 30);
    }
    
    private void drawGameOverOverlay(Graphics2D g2d, int w, int h) {
        String summary = "Twój wynik: " + score + " pkt (Osiągnięty poziom: " + level + ")";
        drawCenterModal(g2d, w, h, "KONIEC GRY", summary);

        btnRetry.setLocation(w / 2 - 215, h / 2 + 32);
        btnToMenu.setLocation(w / 2 + 15, h / 2 + 32);

        drawButton(g2d, btnRetry, "ZAGRAJ PONOWNIE (R)");
        drawButton(g2d, btnToMenu, "MENU GŁÓWNE (ESC)");
    }

    // Ekran Legendy prezentujący wszystkie składniki oraz przeciwników z gry
    private void drawLegendScreen(Graphics2D g2d, int w, int h) {
        Composite old = g2d.getComposite();
        g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.88f));
        g2d.setColor(new Color(18, 14, 28));
        g2d.fillRoundRect(50, 40, w - 100, h - 80, 20, 20);
        g2d.setComposite(old);

        g2d.setColor(new Color(210, 175, 95));
        g2d.setStroke(new BasicStroke(2.5f));
        g2d.drawRoundRect(50, 40, w - 100, h - 80, 20, 20);

        g2d.setColor(new Color(255, 215, 100));
        g2d.setFont(new Font("Serif", Font.BOLD, 28));
        g2d.drawString("KSIĘGA ALCHEMIKA — LEGENDA OBIEKTÓW", w / 2 - 285, 85);

        // Lewa kolumna: 6 składników alchemicznych
        g2d.setFont(new Font("Serif", Font.BOLD, 18));
        g2d.setColor(new Color(120, 240, 140));
        g2d.drawString("Składniki (łap do kociołka wg receptury):", 85, 130);

        String[] ingDesc = {
            "Grzyb Leśny — podstawa wywarów (+15 pkt)",
            "Zielone Zioło — leczy +10 HP (+15 pkt)",
            "Korzeń Mandragory — do silniejszych eliksirów (+20 pkt)",
            "Niebieski Kryształ — odnawia +25 Many (+20 pkt)",
            "Czerwony Kryształ — składnik królewski (+25 pkt)",
            "Złote Pióro — rzadki składnik mistrzowski (+30 pkt)"
        };
        g2d.setFont(new Font("SansSerif", Font.PLAIN, 13));
        g2d.setColor(Color.WHITE);
        for (int i = 0; i < 6; i++) {
            int rowY = 150 + i * 52;
            if (ResourceManager.itemIcons[i] != null) {
                g2d.drawImage(ResourceManager.itemIcons[i], 85, rowY, 38, 38, null);
            }
            g2d.drawString(ingDesc[i], 135, rowY + 24);
        }

        // Prawa kolumna: Przeszkody i przeciwnicy
        int rightX = w / 2 + 25;
        g2d.setFont(new Font("Serif", Font.BOLD, 18));
        g2d.setColor(new Color(255, 110, 110));
        g2d.drawString("Zagrożenia (unikaj lub zestrzel LPM):", rightX, 130);

        g2d.setFont(new Font("SansSerif", Font.PLAIN, 13));
        g2d.setColor(Color.WHITE);

        if (ResourceManager.itemIcons[6] != null) g2d.drawImage(ResourceManager.itemIcons[6], rightX, 150, 38, 38, null);
        g2d.drawString("Fiolka Kwasu — słabsza trucizna (-15 HP)", rightX + 50, 174);

        if (ResourceManager.itemIcons[7] != null) g2d.drawImage(ResourceManager.itemIcons[7], rightX, 205, 38, 38, null);
        g2d.drawString("Fiolka Trucizny — silny jad (-30 HP)", rightX + 50, 229);

        int animIdx = (animTick / 8) % 6;
        if (ResourceManager.batFrames[animIdx] != null) g2d.drawImage(ResourceManager.batFrames[animIdx], rightX, 260, 42, 42, null);
        g2d.drawString("Nietoperz — leci zygzakiem (-20 HP)", rightX + 50, 286);

        if (ResourceManager.spider1Frames[animIdx] != null) g2d.drawImage(ResourceManager.spider1Frames[animIdx], rightX, 318, 42, 42, null);
        g2d.drawString("Pająk Jaskiniowy — opuszcza się na nici (-20 HP)", rightX + 50, 344);

        if (ResourceManager.spider2Frames[animIdx] != null) g2d.drawImage(ResourceManager.spider2Frames[animIdx], rightX, 376, 42, 42, null);
        g2d.drawString("Pająk Jadowity — 2 trafienia, pluje jadem (-35 HP)", rightX + 50, 402);

        g2d.setColor(new Color(255, 220, 110));
        g2d.setFont(new Font("SansSerif", Font.BOLD, 14));
        g2d.drawString("[ Kliknij myszą lub naciśnij ESC, aby wrócić do Menu ]", w / 2 - 185, h - 62);
    }

    private void drawButton(Graphics2D g2d, Rectangle rect, String text) {
        boolean hovered = rect.contains(mouseX, mouseY);
        GradientPaint gp = hovered
                ? new GradientPaint(rect.x, rect.y, new Color(110, 75, 150), rect.x + rect.width, rect.y, new Color(160, 110, 60))
                : new GradientPaint(rect.x, rect.y, new Color(45, 35, 65), rect.x + rect.width, rect.y, new Color(75, 55, 95));
        g2d.setPaint(gp);
        g2d.fillRoundRect(rect.x, rect.y, rect.width, rect.height, 14, 14);

        g2d.setColor(hovered ? new Color(255, 220, 110) : new Color(180, 150, 90));
        g2d.setStroke(new BasicStroke(2f));
        g2d.drawRoundRect(rect.x, rect.y, rect.width, rect.height, 14, 14);

        g2d.setColor(Color.WHITE);
        g2d.setFont(new Font("Serif", Font.BOLD, 16));
        int textW = g2d.getFontMetrics().stringWidth(text);
        g2d.drawString(text, rect.x + (rect.width - textW) / 2, rect.y + 28);
    }

    private void drawStoryOverlay(Graphics2D g2d, int w, int h) {
        drawCenterModal(g2d, w, h, currentRecipe.getStoryTitle(), currentRecipe.getStoryText());
        g2d.setColor(new Color(130, 240, 150));
        g2d.setFont(new Font("SansSerif", Font.BOLD, 14));
        String prompt = "[ Kliknij myszą lub naciśnij SPACJĘ, aby rozpocząć warzenie ]";
        int pw = g2d.getFontMetrics().stringWidth(prompt);
        g2d.drawString(prompt, (w - pw) / 2, h / 2 + 65);
    }

    private void drawCenterModal(Graphics2D g2d, int w, int h, String title, String desc) {
        Composite old = g2d.getComposite();
        g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.85f));
        g2d.setColor(new Color(20, 15, 30));
        g2d.fillRoundRect(w / 2 - 310, h / 2 - 90, 620, 180, 20, 20);
        g2d.setComposite(old);

        g2d.setColor(new Color(210, 175, 95));
        g2d.setStroke(new BasicStroke(2.5f));
        g2d.drawRoundRect(w / 2 - 310, h / 2 - 90, 620, 180, 20, 20);

        g2d.setColor(new Color(255, 215, 100));
        g2d.setFont(new Font("Serif", Font.BOLD, 24));
        int tw = g2d.getFontMetrics().stringWidth(title);
        g2d.drawString(title, (w - tw) / 2, h / 2 - 42);

        g2d.setColor(Color.WHITE);
        g2d.setFont(new Font("SansSerif", Font.PLAIN, 14));
        if (desc.length() > 75) {
            int split = desc.lastIndexOf(' ', 75);
            String l1 = desc.substring(0, split);
            String l2 = desc.substring(split + 1);
            g2d.drawString(l1, (w - g2d.getFontMetrics().stringWidth(l1)) / 2, h / 2 - 5);
            g2d.drawString(l2, (w - g2d.getFontMetrics().stringWidth(l2)) / 2, h / 2 + 20);
        } else {
            g2d.drawString(desc, (w - g2d.getFontMetrics().stringWidth(desc)) / 2, h / 2 + 5);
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
        
        if (currentRecipe != null) {
            g2d.setColor(new Color(240, 225, 190));
            g2d.setFont(new Font("Serif", Font.BOLD, 15));
            g2d.drawString(currentRecipe.getPotionName() + ":", 225, 32);

            int count = currentRecipe.getRequired().size();
            int stepX = (count >= 5) ? 74 : (count == 4 ? 82 : 90);
            int ix = 225;

            for (Map.Entry<FallingEntity.Type, Integer> entry : currentRecipe.getRequired().entrySet()) {
                FallingEntity.Type type = entry.getKey();
                int req = entry.getValue();
                int col = currentRecipe.getCollected().get(type);

                if (type.itemIndex >= 0 && ResourceManager.itemIcons[type.itemIndex] != null) {
                    g2d.drawImage(ResourceManager.itemIcons[type.itemIndex], ix, 42, 34, 34, null);
                }
                g2d.setFont(new Font("Serif", Font.BOLD, 14));
                g2d.setColor(col >= req ? new Color(100, 255, 120) : Color.WHITE);
                g2d.drawString(col + "/" + req, ix + 37, 64);
                ix += stepX;
            }
        }

        // Informacja o randze, wyniku i sterowaniu po prawej (dopasowana do szerokości ramki)
        g2d.setColor(new Color(255, 215, 100));
        g2d.setFont(new Font("Serif", Font.BOLD, 14));
        g2d.drawString("Ranga: " + ranks[rankIndex], width - 265, 32);
        g2d.setColor(Color.WHITE);
        g2d.drawString("Wynik: " + score + " pkt | " + difficulty.label, width - 265, 55);
        g2d.setColor(Color.LIGHT_GRAY);
        g2d.setFont(new Font("SansSerif", Font.PLAIN, 11));
        g2d.drawString("A/D: Ruch | LPM: Iskra | PPM: Tarcza | M: Dźwięk", width - 265, 82);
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
