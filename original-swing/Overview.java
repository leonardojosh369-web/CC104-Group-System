package boardinghouse;

/*
 * Overview (Dashboard) module (BHMS).
 * Contains: DashboardPanel.
 * The class is package-private (no 'public') so the file name is free to be Overview.java.
 * Replace the original DashboardPanel.java.
 */

import javax.swing.*;
import java.awt.*;

// ================= OVERVIEW (DASHBOARD) =================
class DashboardPanel extends JPanel implements Refreshable {

    public DashboardPanel() {
        setOpaque(true);               // required for clean slide transitions
        setBackground(Theme.BG);
        setLayout(new BorderLayout(16, 16));

        JPanel stats = new JPanel(new GridLayout(1, 4, 16, 16));
        stats.setOpaque(false);
        stats.add(stat("Monthly Revenue", Theme.money(184500), "+8.2%", Theme.GREEN, Theme.GREEN_L));
        stats.add(stat("Occupied Rooms", "36 / 40", "90% occupancy", Theme.ACCENT, Theme.BLUE_L));
        stats.add(stat("Pending", "7 tenants", "3 overdue", Theme.ORANGE, Theme.ORANGE_L));
        stats.add(stat("Maintenance", "2 open", "1 urgent", Theme.RED, Theme.RED_L));
        add(stats, BorderLayout.NORTH);

        String[] cols = {"Tenant", "Room", "Amount", "Status"};
        Object[][] rows = {
                {"Maria Santos", "204", Theme.money(5500), "Paid"},
                {"John Cruz", "105", Theme.money(4800), "Pending"},
                {"Ana Reyes", "312", Theme.money(6200), "Overdue"},
                {"Leo Tan", "108", Theme.money(5500), "Paid"}
        };
        JTable table = new JTable(rows, cols);
        Theme.styleTable(table);
        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.getViewport().setBackground(Color.WHITE);
        add(Theme.card("Recent Payments", sp), BorderLayout.CENTER);
    }

    private JComponent stat(String label, String value, String delta, Color fg, Color bg) {
        JPanel c = Theme.card(new BorderLayout(8, 4));
        c.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        JLabel l = new JLabel(label); l.setFont(Theme.SMALL); l.setForeground(Theme.MUTED);
        JLabel v = new JLabel(value); v.setFont(Theme.TITLE); v.setForeground(Theme.TEXT);
        JLabel d = new JLabel(delta); d.setFont(Theme.SMALL); d.setForeground(fg);
        d.setOpaque(true); d.setBackground(bg);
        d.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(bg, 4, true),
                BorderFactory.createEmptyBorder(2, 6, 2, 6)));
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        bottom.setOpaque(false); bottom.add(d);
        c.add(l, BorderLayout.NORTH);
        c.add(v, BorderLayout.CENTER);
        c.add(bottom, BorderLayout.SOUTH);
        return c;
    }

    @Override public void refresh() {
        // Reload data from DB here â€” called automatically on every tab switch.
    }
}