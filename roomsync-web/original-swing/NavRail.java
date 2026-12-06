package boardinghouse;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/**
 * Dark sidebar with navigation buttons. The selection highlight (rounded
 * pill + accent bar) glides smoothly to the newly selected item.
 */
public class NavRail extends JPanel {

    private final List<NavButton> buttons = new ArrayList<NavButton>();
    private final IntConsumer onSelect;
    private final Timer animator;
    private int selected = -1;
    private double highlightY = -1;

    public NavRail(IntConsumer onSelect) {
        this.onSelect = onSelect;
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBackground(Theme.NAVY);
        setPreferredSize(new Dimension(250, 0));
        setBorder(BorderFactory.createEmptyBorder(26, 16, 18, 16));

        JPanel brand = new JPanel(new BorderLayout(10, 0));
        brand.setOpaque(false);
        JLabel mark = new JLabel("H");
        mark.setHorizontalAlignment(SwingConstants.CENTER);
        mark.setFont(new Font("Segoe UI", Font.BOLD, 22));
        mark.setForeground(Color.WHITE);
        mark.setOpaque(true);
        mark.setBackground(Theme.ACCENT);
        mark.setPreferredSize(new Dimension(42, 42));
        JLabel logo = new JLabel("<html><b>HOMESTEAD</b><br><font color='#AAB5CC' size='3'>BOARDING HOUSE</font></html>");
        logo.setFont(new Font("Segoe UI", Font.BOLD, 14));
        logo.setForeground(Color.WHITE);
        brand.add(mark, BorderLayout.WEST);
        brand.add(logo, BorderLayout.CENTER);
        brand.setAlignmentX(Component.LEFT_ALIGNMENT);
        brand.setMaximumSize(new Dimension(Integer.MAX_VALUE, 54));
        brand.setBorder(BorderFactory.createEmptyBorder(0, 2, 28, 2));
        add(brand);

        JLabel section = new JLabel("  MAIN MENU");
        section.setFont(new Font("Segoe UI", Font.BOLD, 10));
        section.setForeground(new Color(130, 146, 174));
        section.setAlignmentX(Component.LEFT_ALIGNMENT);
        section.setBorder(BorderFactory.createEmptyBorder(0, 8, 12, 0));
        add(section);

        animator = new Timer(16, new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { animateHighlight(); }
        });
    }

    public void addNavItem(final String icon, final String title) {
        final NavButton b = new NavButton(icon, title);
        b.addActionListener(new java.awt.event.ActionListener() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) {
                int index = buttons.indexOf(b);
                if (index >= 0 && index != selected) select(index);
            }
        });
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        buttons.add(b);
        add(b);
        add(Box.createVerticalStrut(6));
    }

    public void select(int index) {
        if (index < 0 || index >= buttons.size()) return;
        selected = index;
        for (int i = 0; i < buttons.size(); i++) {
            buttons.get(i).setActive(i == index);
        }
        animator.start();
        if (onSelect != null) onSelect.accept(index);
    }

    public int getSelected() { return selected; }

    private void animateHighlight() {
        Rectangle r = buttons.get(selected).getBounds();
        double target = r.y;
        if (highlightY < 0) highlightY = target;
        double diff = target - highlightY;
        if (Math.abs(diff) < 0.5) {
            highlightY = target;
            animator.stop();
        } else {
            highlightY += diff * 0.25;
        }
        repaint();
    }

    @Override protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (selected < 0 || selected >= buttons.size()) return;
        Rectangle r = buttons.get(selected).getBounds();
        if (!animator.isRunning() || highlightY < 0) highlightY = r.y;
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(Theme.NAVY2);
        g2.fillRoundRect(r.x, (int) highlightY, r.width, r.height, Theme.R, Theme.R);
        g2.setColor(Theme.ACCENT);
        g2.fillRoundRect(r.x - 2, (int) highlightY + 8, 4, r.height - 16, 2, 2);
        g2.dispose();
    }

    /** Transparent nav item with a soft hover glow. */
    private static class NavButton extends JButton {
        private boolean active;
        private boolean hover;

        NavButton(String icon, String text) {
            super((icon == null || icon.isEmpty()) ? text : icon + "  " + text);
            setFont(Theme.BODY);
            setForeground(Theme.MUTED);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setOpaque(false);
            setFocusPainted(false);
            setHorizontalAlignment(SwingConstants.LEFT);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
            setPreferredSize(new Dimension(204, 42));
            setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 12));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            });
        }

        void setActive(boolean a) {
            active = a;
            setForeground(a ? Color.WHITE : Theme.MUTED);
            setFont(a ? Theme.H2 : Theme.BODY);
            repaint();
        }

        @Override protected void paintComponent(Graphics g) {
            if (hover && !active) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.HOVER_GLASS);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), Theme.R, Theme.R);
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }
}
