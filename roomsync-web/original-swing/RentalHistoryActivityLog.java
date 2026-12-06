package boardinghouse;

/*
 * Rental History + Activity Log modules (BHMS).
 * Contains: HistoryPanel, ActivityLogPanel.
 * Classes are package-private (no 'public') because a Java file may declare at most
 * one public class. These were previously part of Modules.java.
 */

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

// ================= RENTAL HISTORY =================
class HistoryPanel extends JPanel implements Refreshable {
    private final JTable table = new JTable();
    private final JTextField search = new JTextField(12);
    private final JComboBox<String> sortBox = new JComboBox<>(
            new String[]{"Recent First", "Months Stayed (Bubble Sort)"});

    public HistoryPanel() { setBackground(Theme.BG); refresh(); }

    @Override public void refresh() {
        removeAll();
        setLayout(new BorderLayout(14, 12));
        setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        JLabel t = new JLabel("Rental History"); t.setFont(Theme.TITLE);
        JButton find = Theme.button("Search", Theme.ACCENT, 90);
        find.addActionListener(e -> fill());
        sortBox.addActionListener(e -> fill());
        JPanel tools = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0)); tools.setOpaque(false);
        tools.add(new JLabel("Search:")); tools.add(search); tools.add(find);
        tools.add(new JLabel("Sort:")); tools.add(sortBox);
        JPanel north = new JPanel(new BorderLayout()); north.setOpaque(false);
        north.add(t, BorderLayout.WEST); north.add(tools, BorderLayout.EAST);
        add(north, BorderLayout.NORTH);
        add(Theme.card("Previous Rental Records", new JScrollPane(table)), BorderLayout.CENTER);
        fill();
        revalidate(); repaint();
    }

    private void fill() {
        List<RentalHistoryEntry> list = new ArrayList<>();
        for (Iterator<RentalHistoryEntry> it = DataStore.I.history.descendingIterator(); it.hasNext(); )
            list.add(it.next());
        String k = search.getText().trim().toLowerCase();
        List<RentalHistoryEntry> filtered = new ArrayList<>();
        for (RentalHistoryEntry h : list)                                   // linear search
            if (k.isEmpty() || h.tenantName.toLowerCase().contains(k) || h.roomNumber.toLowerCase().contains(k))
                filtered.add(h);
        if ("Months Stayed (Bubble Sort)".equals(sortBox.getSelectedItem())) { // manual bubble sort
            for (int i = 0; i < filtered.size() - 1; i++) { boolean sw = false;
                for (int j = 0; j < filtered.size() - 1 - i; j++) {
                    RentalHistoryEntry a = filtered.get(j), b = filtered.get(j + 1);
                    if (a.monthsStayed > b.monthsStayed) { filtered.set(j, b); filtered.set(j + 1, a); sw = true; } }
                if (!sw) break; }
        }
        DefaultTableModel m = new DefaultTableModel(new Object[]{"Tenant Name", "Room", "Move-in Date",
                "Checkout Date", "Months Stayed", "Total Rent Paid", "Rental Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; } };
        for (RentalHistoryEntry h : filtered) m.addRow(new Object[]{h.tenantName, h.roomNumber,
                DateUtil.fmt(h.moveIn), DateUtil.fmt(h.checkout), h.monthsStayed, Theme.money(h.totalRentPaid), h.status});
        table.setModel(m); Theme.styleTable(table);
    }
}

// ================= ACTIVITY LOG (Stack) =================
class ActivityLogPanel extends JPanel implements Refreshable {
    private final JTable table = new JTable();

    public ActivityLogPanel() { setBackground(Theme.BG); refresh(); }

    @Override public void refresh() {
        removeAll();
        setLayout(new BorderLayout(14, 12));
        setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        JLabel t = new JLabel("Activity Log"); t.setFont(Theme.TITLE);
        add(t, BorderLayout.NORTH);
        add(Theme.card("Most Recent Administrator Activities (Stack)", new JScrollPane(table)), BorderLayout.CENTER);
        DefaultTableModel m = new DefaultTableModel(new Object[]{"Date & Time", "Activity"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; } };
        for (ActivityEntry a : DataStore.I.recentActivity(100))   // stack top = most recent first
            m.addRow(new Object[]{a.timeStr(), a.text});
        table.setModel(m); Theme.styleTable(table);
        revalidate(); repaint();
    }
}