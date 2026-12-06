package boardinghouse;

/*
 * Rooms module (BHMS).
 * Contains: RoomPanel.
 * The class is package-private (no 'public') so the file name is free to be Rooms.java.
 * Replace the original RoomPanel.java.
 */

import javax.swing.*;
import javax.swing.border.Border;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

// ================= ROOMS =================
class RoomPanel extends JPanel implements Refreshable {
    private static final String SORT_NUMBER = "Room Number (Bubble Sort)";
    private static final String SORT_RATE = "Monthly Rate (Selection Sort)";

    private final JTextField fSearch = new JTextField(12);
    private final JComboBox<String> sortBox = new JComboBox<>(new String[]{SORT_NUMBER, SORT_RATE});
    private final JPanel grid = new JPanel(new GridLayout(0, 4, 14, 14));
    private Room selected;
    private JComponent selectedCard;

    public RoomPanel() {
        setBackground(Theme.BG);
        buildUI();      // built ONCE (previously rebuilt on every refresh, stacking duplicate listeners)
        refresh();
    }

    private void buildUI() {
        setLayout(new BorderLayout(14, 12));
        setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        JLabel title = new JLabel("Room Management"); title.setFont(Theme.TITLE);
        JPanel tools = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0)); tools.setOpaque(false);
        JButton add = Theme.button("Add Room", Theme.ACCENT); add.addActionListener(e -> roomDialog(null));
        JButton upd = Theme.button("Update", Theme.ORANGE); upd.addActionListener(e -> {
            if (selected == null) { msg("Select a room card first.", true); return; }
            roomDialog(selected); });
        JButton del = Theme.button("Delete", Theme.RED); del.addActionListener(e -> deleteRoom());
        JButton search = Theme.button("Search", Theme.ACCENT, 90);
        search.addActionListener(e -> applyFilters());
        fSearch.addActionListener(e -> applyFilters());          // Enter key also searches
        sortBox.addActionListener(e -> applyFilters());          // sort now keeps the current search
        tools.add(new JLabel("Search:")); tools.add(fSearch); tools.add(search);
        tools.add(new JLabel("Sort:")); tools.add(sortBox); tools.add(add); tools.add(upd); tools.add(del);
        JPanel north = new JPanel(new BorderLayout()); north.setOpaque(false);
        north.add(title, BorderLayout.WEST); north.add(tools, BorderLayout.EAST);
        add(north, BorderLayout.NORTH);

        grid.setOpaque(false);
        // wrapper keeps cards at their natural height instead of stretching when there are few rooms
        JPanel wrap = new JPanel(new BorderLayout()); wrap.setOpaque(false);
        wrap.add(grid, BorderLayout.NORTH);
        JScrollPane sc = new JScrollPane(wrap);
        sc.getVerticalScrollBar().setUnitIncrement(16);
        sc.setBorder(null);
        sc.getViewport().setOpaque(false);
        sc.setOpaque(false);

        // FIX: Theme.card(...) takes a LayoutManager, so build the card panel first,
        // then add the scroll pane INTO it (a JScrollPane is a Component, not a LayoutManager).
        JPanel card = Theme.card(new BorderLayout());
        card.add(sc, BorderLayout.CENTER);
        add(card, BorderLayout.CENTER);
    }

    @Override public void refresh() {
        if (selected != null && !DataStore.I.rooms.contains(selected)) selected = null;
        applyFilters();
    }

    /** Search (linear) then sort (bubble / selection), so both controls work together. */
    private void applyFilters() {
        List<Room> found = DataStore.I.searchRooms(fSearch.getText());
        List<Room> list = SORT_RATE.equals(sortBox.getSelectedItem())
                ? DataStore.I.roomsSortedByRate(found) : DataStore.I.roomsSortedByNumber(found);
        grid.removeAll();
        selectedCard = null;
        for (Room r : list) grid.add(roomCard(r));
        grid.revalidate(); grid.repaint();
    }

    private static final Border NORMAL_BORDER = BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(226, 232, 240), 1),
            BorderFactory.createEmptyBorder(2, 2, 2, 2));
    private static Border selectedBorder() { return BorderFactory.createLineBorder(Theme.ACCENT, 3); }

    private void select(Room r, JComponent card) {
        if (selectedCard != null) selectedCard.setBorder(NORMAL_BORDER);
        selected = r; selectedCard = card;
        card.setBorder(selectedBorder());
    }

    /** Color-coded visual room card. */
    private JComponent roomCard(Room r) {
        Color c = "Available".equals(r.status) ? Theme.GREEN
                : "Occupied".equals(r.status) ? Theme.ACCENT
                : "Reserved".equals(r.status) ? Theme.ORANGE : Theme.MUTED;
        JPanel card = Theme.card(new BorderLayout(8, 6));
        card.setBorder(NORMAL_BORDER);
        JPanel head = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        head.setBackground(c);
        JLabel num = new JLabel("Room " + r.roomNumber); num.setForeground(Color.WHITE); num.setFont(Theme.H2);
        head.add(num);
        JPanel body = new JPanel(); body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        body.add(line("Type: " + r.type));
        body.add(line("Monthly Rate: " + Theme.money(r.rate)));
        body.add(line("Occupants: " + r.occupants + " / " + r.capacity));
        JLabel st = new JLabel(r.status.toUpperCase()); st.setFont(Theme.H2); st.setForeground(c);
        body.add(Box.createVerticalStrut(6)); body.add(st);
        card.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                select(r, card);
                if (e.getClickCount() == 2) viewRoom(r);
            }
        });
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        card.add(head, BorderLayout.NORTH); card.add(body, BorderLayout.CENTER);
        if (r == selected) select(r, card);     // keep the highlight after a refresh
        return card;
    }

    private JLabel line(String s) { JLabel l = new JLabel(s); l.setFont(Theme.BODY); l.setForeground(Theme.TEXT); return l; }

    private void viewRoom(Room r) {
        JOptionPane.showMessageDialog(this, "Room ID: " + r.id + "\nRoom Number: " + r.roomNumber +
                        "\nType: " + r.type + "\nCapacity: " + r.capacity + "\nCurrent Occupants: " + r.occupants +
                        "\nMonthly Rate: " + Theme.money(r.rate) + "\nStatus: " + r.status,
                "Room Details", JOptionPane.INFORMATION_MESSAGE);
    }

    /** Shows 2500 for 2500.0 but keeps 2500.5 (the old (int) cast silently dropped decimals on update). */
    private static String num(double v) { return v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(v); }

    private void roomDialog(Room existing) {
        JTextField num = new JTextField(existing == null ? "" : existing.roomNumber);
        JTextField cap = new JTextField(existing == null ? "1" : String.valueOf(existing.capacity));
        JTextField rate = new JTextField(existing == null ? "" : num(existing.rate));
        JComboBox<String> type = new JComboBox<>(new String[]{"Single", "Shared", "Dormitory"});
        JComboBox<String> st = new JComboBox<>(new String[]{"Available", "Occupied", "Reserved", "Maintenance"});
        if (existing != null) { type.setSelectedItem(existing.type); st.setSelectedItem(existing.status); }
        JPanel form = Theme.formPanel(new String[]{"Room Number", "Room Type", "Capacity", "Monthly Rate", "Status"},
                new JComponent[]{num, type, cap, rate, st});
        String title = existing == null ? "Add Room" : "Update Room " + existing.roomNumber;

        while (true) {   // re-show the dialog on invalid input so the user doesn't lose what they typed
            if (JOptionPane.showConfirmDialog(this, form, title, JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION)
                return;
            String number = num.getText().trim();
            String status = (String) st.getSelectedItem();
            int capacity; double r;
            try {
                capacity = Integer.parseInt(cap.getText().trim());
                r = Double.parseDouble(rate.getText().trim());
            } catch (NumberFormatException ex) { msg("Capacity and Rate must be numbers.", true); continue; }
            String error = validateRoom(existing, number, capacity, r, status);
            if (error != null) { msg(error, true); continue; }

            if (existing == null) {
                DataStore.I.rooms.add(new Room(DataStore.I.nextRoomId(), number,
                        (String) type.getSelectedItem(), capacity, 0, r, status));
                DataStore.I.log("Added new room " + number);
            } else {
                existing.roomNumber = number; existing.type = (String) type.getSelectedItem();
                existing.capacity = capacity; existing.rate = r; existing.status = status;
                DataStore.I.log("Updated room " + existing.roomNumber);
            }
            msg(existing == null ? "Room added successfully." : "Room updated successfully.", false);
            refresh();
            return;
        }
    }

    /** @return an error message, or null when the input is valid. */
    private String validateRoom(Room existing, String number, int capacity, double rate, String status) {
        if (number.isEmpty()) return "Room Number is required.";
        Room dup = DataStore.I.findRoomByNumber(number);
        if (dup != null && dup != existing) return "Room number already exists.";
        if (capacity < 1) return "Capacity must be at least 1.";
        if (Double.isNaN(rate) || Double.isInfinite(rate) || rate <= 0) return "Monthly Rate must be greater than zero.";
        int occupants = existing == null ? 0 : existing.occupants;
        if (existing != null && !existing.roomNumber.equalsIgnoreCase(number) && occupants > 0)
            return "Cannot change the number of a room that has occupants (tenant and payment records use it).";
        if (capacity < occupants) return "Capacity cannot be lower than the current occupants (" + occupants + ").";
        if ("Occupied".equals(status) && occupants == 0) return "A room becomes Occupied through Check-In (it has no occupants).";
        if ("Available".equals(status) && occupants > 0) return "A room with occupants cannot be marked Available.";
        return null;
    }

    private void deleteRoom() {
        if (selected == null) { msg("Select a room card first.", true); return; }
        if ("Occupied".equals(selected.status) || selected.occupants > 0) {
            msg("Cannot delete a room that has occupants.", true); return; }
        if (JOptionPane.showConfirmDialog(this, "Delete Room " + selected.roomNumber + "?",
                "Confirm Delete", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            DataStore.I.rooms.remove(selected);
            DataStore.I.log("Deleted room record " + selected.roomNumber);
            msg("Room deleted.", false); selected = null; refresh();
        }
    }

    private void msg(String m, boolean err) {
        JOptionPane.showMessageDialog(this, m, err ? "Error" : "Success",
                err ? JOptionPane.ERROR_MESSAGE : JOptionPane.INFORMATION_MESSAGE);
    }
}