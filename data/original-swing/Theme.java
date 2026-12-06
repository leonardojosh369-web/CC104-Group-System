package boardinghouse;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.util.Locale;
import java.awt.*;

public final class Theme {
    // ---- Palette ----
    public static final Color NAVY = new Color(17, 24, 39);
    public static final Color NAVY2 = new Color(31, 41, 55);
    public static final Color ACCENT = new Color(79, 70, 229);
    public static final Color BG = new Color(246, 248, 252);
    public static final Color LINE = new Color(229, 233, 241);
    public static final Color TEXT = new Color(30, 41, 59);
    public static final Color MUTED = new Color(100, 116, 139);
    public static final Color GREEN = new Color(22, 163, 74);
    public static final Color ORANGE = new Color(234, 132, 20);
    public static final Color RED = new Color(220, 38, 38);
    public static final Color PURPLE = new Color(126, 34, 206);
    public static final Color GREEN_L = new Color(220, 252, 231);
    public static final Color BLUE_L = new Color(219, 234, 254);
    public static final Color ORANGE_L = new Color(254, 235, 200);
    public static final Color RED_L = new Color(254, 226, 226);
    public static final Color PURPLE_L = new Color(240, 225, 255);
    public static final Color GRAY_L = new Color(226, 232, 240);
    public static final Color HOVER_GLASS = new Color(255, 255, 255, 22);

    public static final Font TITLE = new Font("Segoe UI", Font.BOLD, 25);
    public static final Font H2 = new Font("Segoe UI", Font.BOLD, 15);
    public static final Font BODY = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font SMALL = new Font("Segoe UI", Font.PLAIN, 11);
    public static final int R = 14;
    public static final String CUR = "PHP ";

    private Theme() {
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); }
        catch (Exception ignored) {}
        UIManager.put("Panel.background", BG);
        UIManager.put("OptionPane.background", Color.WHITE);
        UIManager.put("OptionPane.messageFont", BODY);
        UIManager.put("TextField.font", BODY);
        UIManager.put("PasswordField.font", BODY);
        UIManager.put("ComboBox.font", BODY);
        UIManager.put("CheckBox.font", BODY);
        UIManager.put("Button.font", H2);
    }

    /** Consistent modern field styling used by all management forms. */
    public static void styleField(JComponent c) {
        c.setFont(BODY);
        c.setForeground(TEXT);
        c.setBackground(Color.WHITE);
        c.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(LINE, 1),
            BorderFactory.createEmptyBorder(8, 10, 8, 10)));
        if (c instanceof JTextField || c instanceof JPasswordField)
            c.setPreferredSize(new Dimension(190, 38));
    }

    public static String money(double v) { return CUR + String.format("%,.0f", v); }

    /** Smooth in-and-out easing — used for the tab slide. t in [0..1]. */
    public static double easeInOutCubic(double t) {
        return t < 0.5 ? 4 * t * t * t : 1 - Math.pow(-2 * t + 2, 3) / 2;
    }

    /** Rounded accent button with hover effect. */
    public static class RoundedButton extends JButton {
        private final Color bg;
        private boolean hover;
        public RoundedButton(String text, Color bg) {
            super(text); this.bg = bg;
            setFont(H2); setForeground(Color.WHITE); setFocusPainted(false);
            setContentAreaFilled(false); setBorderPainted(false); setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(120, 34));
            addMouseListener(new java.awt.event.MouseAdapter() {
                @Override public void mouseEntered(java.awt.event.MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(java.awt.event.MouseEvent e) { hover = false; repaint(); }
            });
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(hover ? bg.darker() : bg);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), R, R);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static JButton button(String text, Color bg, int w) {
        RoundedButton b = new RoundedButton(text, bg);
        b.setPreferredSize(new Dimension(w, 34));
        return b;
    }
    public static JButton button(String text, Color bg) { return button(text, bg, 120); }

    /** Rounded white card. */
    public static JPanel card(LayoutManager lm) {
        JPanel p = new JPanel(lm) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Color.WHITE); g2.fillRoundRect(0, 0, getWidth(), getHeight(), R, R);
                g2.setColor(LINE); g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, R, R);
                g2.dispose(); super.paintComponent(g);
            }
        };
        p.setOpaque(false); return p;
    }
    public static JPanel card() { return card(new BorderLayout(10, 10)); }

    /** Card with an inner title. */
    public static JPanel card(String title, JComponent body) {
        JPanel c = card(new BorderLayout(10, 8));
        c.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        JLabel t = new JLabel(title); t.setFont(H2);
        c.add(t, BorderLayout.NORTH); c.add(body, BorderLayout.CENTER);
        return c;
    }

    /** Polished table defaults shared by every management screen. */
    public static void styleTable(JTable t) {
        t.setRowHeight(42);
        t.setFont(BODY);
        t.setFillsViewportHeight(true);
        t.setShowVerticalLines(false);
        t.setShowHorizontalLines(true);
        t.setIntercellSpacing(new Dimension(0, 1));
        t.setBackground(Color.WHITE);
        t.setForeground(TEXT);
        t.setGridColor(new Color(239, 242, 248));
        t.setSelectionBackground(new Color(232, 239, 255));
        t.setSelectionForeground(TEXT);
        t.setFocusable(false);
        t.setRowMargin(1);
        t.setAutoResizeMode(JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);
        t.setOpaque(true);

        JTableHeader h = t.getTableHeader();
        h.setPreferredSize(new Dimension(0, 46));
        h.setFont(new Font("Segoe UI", Font.BOLD, 12));
        h.setBackground(NAVY);
        h.setForeground(Color.WHITE);
        h.setReorderingAllowed(false);
        h.setBorder(BorderFactory.createEmptyBorder());
        h.setDefaultRenderer(new HeaderRenderer());

        TableCellRenderer cell = new ModernCellRenderer();
        t.setDefaultRenderer(Object.class, cell);
        t.setDefaultRenderer(String.class, cell);
        t.setDefaultRenderer(Number.class, cell);
        t.setDefaultRenderer(Integer.class, cell);
        t.setDefaultRenderer(Double.class, cell);
        t.setDefaultRenderer(Boolean.class, cell);
    }

    /** Scroll container with a quiet border and consistent viewport background. */
    public static JScrollPane tableScrollPane(JTable table) {
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(LINE));
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.getHorizontalScrollBar().setUnitIncrement(16);
        return scroll;
    }

    private static final class HeaderRenderer extends DefaultTableCellRenderer {
        HeaderRenderer() {
            setOpaque(true);
            setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 12));
            setHorizontalAlignment(SwingConstants.LEFT);
        }
        @Override public Component getTableCellRendererComponent(JTable table, Object value,
                boolean selected, boolean focused, int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            setBackground(NAVY);
            setForeground(Color.WHITE);
            setFont(new Font("Segoe UI", Font.BOLD, 12));
            setText(value == null ? "" : value.toString().toUpperCase(Locale.ROOT));
            return this;
        }
    }

    private static final class ModernCellRenderer extends DefaultTableCellRenderer {
        ModernCellRenderer() {
            setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 12));
            setVerticalAlignment(SwingConstants.CENTER);
        }
        @Override public Component getTableCellRendererComponent(JTable table, Object value,
            boolean selected, boolean focused, int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, false, row, column);
            setFont(BODY);
            setForeground(TEXT);
            setBackground(selected ? new Color(232, 239, 255)
                    : (row % 2 == 0 ? Color.WHITE : new Color(248, 250, 253)));
            setToolTipText(value == null ? null : value.toString());
            if (value instanceof Number) setHorizontalAlignment(SwingConstants.RIGHT);
            else setHorizontalAlignment(SwingConstants.LEFT);
            return this;
        }
    }

    /** Two-column label/field form grid. */
    public static JPanel formPanel(String[] labels, JComponent[] fields) {
        JPanel p = new JPanel(new GridBagLayout()); p.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 8, 4, 8); g.anchor = GridBagConstraints.WEST;
        for (int i = 0; i < labels.length; i++) {
            JLabel l = new JLabel(labels[i]); l.setFont(BODY); l.setForeground(MUTED);
            g.gridx = 0; g.gridy = i; g.weightx = 0; g.fill = GridBagConstraints.NONE;
            p.add(l, g);
            styleField(fields[i]); fields[i].setPreferredSize(new Dimension(220, 38));
            g.gridx = 1; g.weightx = 1; g.fill = GridBagConstraints.HORIZONTAL;
            p.add(fields[i], g);
        }
        return p;
    }
}
