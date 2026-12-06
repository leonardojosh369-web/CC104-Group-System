package boardinghouse;

import javax.swing.*;
import java.awt.*;

/**
 * Content container that slides between pages with an eased 380ms animation.
 * Direction follows the tab index: forward slides left-to-right, back slides
 * right-to-left.
 *
 * Pages MUST be opaque(true) with Theme.BG background so the slide looks clean.
 */
public class TransitionPane extends JLayeredPane {

    private static final int DURATION = 380;

    private final Timer animator;
    private JComponent current;
    private JComponent incoming;
    private long startTime;
    private int direction = 1;
    private int lastIndex = 0;

    public TransitionPane() {
        setOpaque(true);
        setBackground(Theme.BG);
        animator = new Timer(16, new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { tick(); }
        });
    }

    public JComponent getCurrentPage() { return current; }

    public void showPage(JComponent page, int index) {
        if (page == null || page == current) {
            if (page instanceof Refreshable) ((Refreshable) page).refresh();
            return;
        }
        if (incoming != null) {                    // a switch is already running: cancel it
            animator.stop();
            remove(incoming);
            incoming = null;
            if (current != null) snap(current);
        }
        if (current == null) {                     // first page: show without animation
            current = page;
            add(page, Integer.valueOf(0));
            snap(page);
            revalidate();
            repaint();
            return;
        }
        direction = (index >= lastIndex) ? 1 : -1;
        lastIndex = index;
        incoming = page;
        if (incoming instanceof Refreshable) ((Refreshable) incoming).refresh();
        add(incoming, Integer.valueOf(0));
        startTime = System.currentTimeMillis();
        animator.start();
        position(0.0);
        revalidate();
    }

    private void snap(JComponent page) {
        page.setBounds(0, 0, getWidth(), getHeight());
    }

    private double progress() {
        long elapsed = System.currentTimeMillis() - startTime;
        return Math.min(1.0, elapsed / (double) DURATION);
    }

    private void position(double p) {
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        double e = Theme.easeInOutCubic(p);
        if (incoming != null && current != null) {
            current.setBounds((int) (-direction * e * w), 0, w, h);
            incoming.setBounds((int) (direction * (1.0 - e) * w), 0, w, h);
        } else if (current != null) {
            snap(current);
        }
        repaint();
    }

    private void tick() {
        double p = progress();
        position(p);
        if (p >= 1.0) {
            animator.stop();
            if (current != null) remove(current);
            current = incoming;
            incoming = null;
            if (current != null) snap(current);
            revalidate();
            repaint();
        }
    }

    @Override public void doLayout() {
        if (animator.isRunning() && current != null && incoming != null) {
            position(progress());
        } else if (current != null) {
            snap(current);
        }
    }
}
