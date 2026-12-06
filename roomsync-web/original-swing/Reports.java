package boardinghouse;

/*
 * Reports module (BHMS).
 * Contains: ReportsPanel.
 * The class is package-private (no 'public') so the file name is free to be Reports.java.
 * This was previously part of Modules.java.
 */

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;

// ================= REPORTS =================
class ReportsPanel extends JPanel implements Refreshable {
    private static final DateTimeFormatter FMT =
            DateTimeFormatter.ofPattern("MMMM yyyy", java.util.Locale.ENGLISH);
    private final JComboBox<String> monthBox = new JComboBox<>();
    private final JTable payTable = new JTable(), roomTable = new JTable();
    private YearMonth month = YearMonth.now();
    private boolean populating = false;

    public ReportsPanel() { setBackground(Theme.BG); refresh(); }

    @Override public void refresh() {
        month = YearMonth.now();
        populating = true;                                   // prevent listener firing while repopulating
        monthBox.removeAllItems();
        for (int i = 0; i < 12; i++)
            monthBox.addItem(YearMonth.now().minusMonths(i).format(FMT));
        populating = false;
        monthBox.addActionListener(e -> { if (!populating) fill(); });

        removeAll();
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        JPanel north = new JPanel(new BorderLayout()); north.setOpaque(false);
        north.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        north.setAlignmentX(LEFT_ALIGNMENT);
        JLabel t = new JLabel("Reports"); t.setFont(Theme.TITLE);
        JPanel tools = new JPanel(new FlowLayout(FlowLayout.RIGHT)); tools.setOpaque(false);
        tools.add(new JLabel("Report Month:")); tools.add(monthBox);
        JButton print = Theme.button("Print Report", Theme.NAVY2, 130);
        print.addActionListener(e -> {
            try {
                boolean ok = payTable.print();
                JOptionPane.showMessageDialog(this, ok ? "Report sent to printer." : "Printing cancelled.",
                        "Print", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Printing failed.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
        tools.add(print);
        north.add(t, BorderLayout.WEST); north.add(tools, BorderLayout.EAST);
        add(north); add(Box.createVerticalStrut(12));

        DataStore d = DataStore.I;
        int occ = d.occupiedRoomCount(), total = d.rooms.size();
        double rate = total == 0 ? 0 : 100.0 * occ / total;
        JPanel stats = new JPanel(new GridLayout(2, 5, 14, 14));
        stats.setMaximumSize(new Dimension(Integer.MAX_VALUE, 160)); stats.setOpaque(false);
        stats.setAlignmentX(LEFT_ALIGNMENT);
        stats.add(card("Total Tenants", String.valueOf(d.tenants.size())));
        stats.add(card("Total Rooms", String.valueOf(total)));
        stats.add(card("Occupied Rooms", String.valueOf(occ)));
        stats.add(card("Available Rooms", String.valueOf(d.availableRoomCount())));
        stats.add(card("Occupancy Rate", String.format("%.1f%%", rate)));
        stats.add(card("Rental Income (month)", Theme.money(d.monthIncome(month))));
        stats.add(card("Total Unpaid Rent", Theme.money(d.totalOutstanding())));
        stats.add(card("Total Overdue Rent", Theme.money(d.monthOverdue(month))));
        stats.add(card("Upcoming Checkouts", String.valueOf(d.upcomingCheckouts().size())));
        stats.add(card("Rent Due (month)", Theme.money(d.monthDue(month))));
        add(stats); add(Box.createVerticalStrut(14));

        JPanel tables = new JPanel(new GridLayout(2, 1, 14, 14));
        tables.setMaximumSize(new Dimension(Integer.MAX_VALUE, 380)); tables.setOpaque(false);
        tables.setAlignmentX(LEFT_ALIGNMENT);
        tables.add(Theme.card("Monthly Payment Summary (per tenant)", new JScrollPane(payTable)));
        tables.add(Theme.card("Room Occupancy Report", new JScrollPane(roomTable)));
        add(tables);
        fill();
        revalidate(); repaint();
    }

    private JComponent card(String t, String v) {
        JPanel p = Theme.card(new BorderLayout());
        p.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        JLabel l = new JLabel(t); l.setFont(Theme.SMALL); l.setForeground(Theme.MUTED);
        JLabel n = new JLabel(v); n.setFont(new Font("Segoe UI", Font.BOLD, 18));
        p.add(l, BorderLayout.NORTH); p.add(n, BorderLayout.CENTER);
        return p;
    }

    private void fill() {
        Object sel = monthBox.getSelectedItem();
        if (sel == null) return;
        month = YearMonth.parse((String) sel, FMT);
        DataStore d = DataStore.I;
        DefaultTableModel m = new DefaultTableModel(new Object[]{"Tenant", "Room", "Amount Due", "Amount Paid",
                "Balance", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; } };
        for (Tenant t : d.tenants) {
            double due = 0, paid = 0;
            for (Payment p : d.payments) if (p.tenantId.equals(t.id) && YearMonth.from(p.dueDate).equals(month)) {
                due += p.amountDue; paid += p.amountPaid; }
            if (due > 0) m.addRow(new Object[]{t.name, t.roomNumber, Theme.money(due), Theme.money(paid),
                    Theme.money(Math.max(0, due - paid)), paid >= due ? "Paid" : "Unpaid"});
        }
        payTable.setModel(m); Theme.styleTable(payTable);

        DefaultTableModel rm = new DefaultTableModel(new Object[]{"Room", "Type", "Occupants", "Capacity",
                "Monthly Rate", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; } };
        for (Room r : DataStore.I.roomsSortedByRate())
            rm.addRow(new Object[]{r.roomNumber, r.type, r.occupants + "/" + r.capacity,
                    r.capacity, Theme.money(r.rate), r.status});
        roomTable.setModel(rm); Theme.styleTable(roomTable);
    }
}