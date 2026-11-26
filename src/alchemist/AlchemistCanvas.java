
package alchemist;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.JComponent;
import javax.swing.Timer;
/**
 *
 * @author pawel
 */
public class AlchemistCanvas extends JComponent implements ActionListener {
    
    private Timer gameTimer;
    private int animTick = 0;

    public AlchemistCanvas() {
        setPreferredSize(new Dimension(900, 600));
        setFocusable(true);
        // Pętla gry działająca co 16 ms (~60 FPS)
        gameTimer = new Timer(16, this);
        gameTimer.start();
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

        // Wygładzanie krawędzi i tekstu (RenderingHints z wykładu)
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // Tymczasowe tło testowe
        g2d.setColor(new Color(30, 25, 45));
        g2d.fillRect(0, 0, getWidth(), getHeight());

        // Testowy napis potwierdzający działanie komponentu i Timera
        g2d.setColor(new Color(235, 200, 110));
        g2d.setFont(new Font("Serif", Font.BOLD, 28));
        g2d.drawString("Pracownia Alchemika - Komponent JComponent działa!", 40, 60);

        g2d.setColor(Color.WHITE);
        g2d.setFont(new Font("SansSerif", Font.PLAIN, 16));
        g2d.drawString("Klatka Timera: " + animTick, 40, 95);
    }
}
