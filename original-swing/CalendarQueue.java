package boardinghouse;

/*
 * Calendar + Queue modules (BHMS).
 * Contains: CalendarPanel, QueuePanel.
 * Classes are package-private (no 'public') because a Java file may declare at most
 * one public class. Replace the original CalendarPanel.java and QueuePanel.java.
 */

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

// ================= RENT CALENDAR =================
class CalendarPanel extends JPanel implements Refreshable {
    private YearMonth shown = YearMonth.now();
    private LocalDate selected = LocalDate.now();
    private final JComboBox<String> view = new JComboBox<>(new String[]{"Monthly", "Weekly", "Daily"});
    private final JComboBox<String> tenantFilter = new JComboBox<>();
    private final JComboBox<String> roomFilter = new JComboBox<>();
    private final JComboBox<String> statusFilter = new JComboBox<>(
            new String[]{"All", "Paid", "Upcoming", "Due Today", "Overdue", "Move-in/Checkout"});

    public CalendarPanel() { setBackground(Theme.BG); refresh(); }

    private static class CalEvent {
        LocalDate date; String kind, title, details; Color color, colorBg; Payment payment;
        String paymentOrTenant() { return title.split(" â€” ")[0]; }
    }

    @Override public void refresh() {
        removeAll();
        setLayout(new BorderLayout(14, 12));
        setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        JPanel top = new JPanel(new BorderLayout(10, 6)); top.setOpaque(false);
        JPanel left = new JPanel(); left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS)); left.setOpaque(false);
        JLabel title = new JLabel("Rent Calendar"); title.setFont(Theme.TITLE);
        JLabel sub = new JLabel(shown.format(DateTimeFormatter.ofPattern("MMMM yyyy")));
        sub.setFont(Theme.H2); sub.setForeground(Theme.ACCENT);
        left.add(title); left.add(sub);
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0)); controls.setOpaque(false);
        JButton prev = Theme.button("< Prev", Theme.NAVY2, 80); prev.addActionListener(e -> { shown = shown.minusMonths(1); refresh(); });
        JButton today = Theme.button("Today", Theme.ACCENT, 80); today.addActionListener(e -> { shown = YearMonth.now(); selected = LocalDate.now(); refresh(); });
        JButton next = Theme.button("Next >", Theme.NAVY2, 80); next.addActionListener(e -> { shown = shown.plusMonths(1); refresh(); });
        JButton addSch = Theme.button("Add Rent Schedule", Theme.GREEN, 150); addSch.addActionListener(e -> addSchedule());
        ActionListener reload = e -> refresh();
        view.addActionListener(reload); statusFilter.addActionListener(reload);
        tenantFilter.addActionListener(reload); roomFilter.addActionListener(reload);
        tenantFilter.removeAllItems(); tenantFilter.addItem("All Tenants");
        for (Tenant t : DataStore.I.tenants) if (!"Checked Out".equals(t.status)) tenantFilter.addItem(t.name);
        roomFilter.removeAllItems(); roomFilter.addItem("All Rooms");
        for (Room r : DataStore.I.rooms) roomFilter.addItem(r.roomNumber);
        controls.add(prev); controls.add(today); controls.add(next); controls.add(new JLabel("View:"));
        controls.add(view); controls.add(tenantFilter); controls.add(roomFilter);
        controls.add(statusFilter); controls.add(addSch);
        top.add(left, BorderLayout.WEST); top.add(controls, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        // Summary cards
        JPanel sum = new JPanel(new GridLayout(1, 4, 14, 14)); sum.setOpaque(false);
        sum.setBorder(BorderFactory.createEmptyBorder(6, 0, 6, 0));
        sum.add(card("Total Rent Due (" + shown.getMonth().name() + ")", Theme.money(DataStore.I.monthDue(shown)), Theme.ORANGE));
        sum.add(card("Total Paid", Theme.money(DataStore.I.monthIncome(shown)), Theme.GREEN));
        sum.add(card("Total Overdue", Theme.money(DataStore.I.monthOverdue(shown)), Theme.RED));
        long up = events(shown).stream().filter(e -> "Upcoming".equals(e.kind) || "Due Today".equals(e.kind)).count();
        sum.add(card("Upcoming Payments", String.valueOf(up), Theme.ACCENT));
        add(sum, BorderLayout.SOUTH);

        // Calendar body
        String v = (String) view.getSelectedItem();
        JComponent body = "Monthly".equals(v) ? monthly() : "Weekly".equals(v) ? weekly() : daily();
        add(Theme.card(v + " View â€” click an event for details", new JScrollPane(body)), BorderLayout.CENTER);
        revalidate(); repaint();
    }

    private JComponent card(String t, String val, Color c) {
        JPanel p = Theme.card(new BorderLayout());
        p.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        JLabel l = new JLabel(t); l.setFont(Theme.SMALL); l.setForeground(Theme.MUTED);
        JLabel n = new JLabel(val); n.setFont(new Font("Segoe UI", Font.BOLD, 19)); n.setForeground(c);
        p.add(l, BorderLayout.NORTH); p.add(n, BorderLayout.CENTER);
        return p;
    }

    /** Builds all calendar events for a month, with tenant/room/status filters applied. */
    private List<CalEvent> events(YearMonth m) {
        List<CalEvent> out = new ArrayList<>();
        String tf = (String) tenantFilter.getSelectedItem(), rf = (String) roomFilter.getSelectedItem(),
                sf = (String) statusFilter.getSelectedItem();
        for (Payment p : DataStore.I.payments) {
            if (tf != null && !"All Tenants".equals(tf) && !p.tenantName.equals(tf)) continue;
            if (rf != null && !"All Rooms".equals(rf) && !p.roomNumber.equals(rf)) continue;
            String st = p.status();
            if (YearMonth.from(p.dueDate).equals(m)) {
                CalEvent e = new CalEvent(); e.payment = p; e.date = p.dueDate;
                switch (st) {
                    case "Paid": e.kind = "Paid"; e.color = Theme.GREEN; e.colorBg = Theme.GREEN_L; break;
                    case "Overdue": e.kind = "Overdue"; e.color = Theme.RED; e.colorBg = Theme.RED_L; break;
                    default:
                        if (p.dueDate.equals(LocalDate.now())) { e.kind = "Due Today"; e.color = Theme.ORANGE; e.colorBg = Theme.ORANGE_L; }
                        else { e.kind = "Upcoming"; e.color = Theme.ACCENT; e.colorBg = Theme.BLUE_L; }
                }
                e.title = p.tenantName + " â€” rent due " + Theme.money(p.remainingBalance() > 0 ? p.amountDue : p.amountDue);
                e.details = paymentDetails(p, "Rent Due Date: " + p.dueDate);
                out.add(e);
            }
            if (p.paymentDate != null && YearMonth.from(p.paymentDate).equals(m) && p.amountPaid > 0) {
                CalEvent e = new CalEvent(); e.payment = p; e.date = p.paymentDate;
                e.kind = "Paid"; e.color = Theme.GREEN; e.colorBg = Theme.GREEN_L;
                e.title = p.tenantName + " â€” paid " + Theme.money(p.amountPaid);
                e.details = paymentDetails(p, "Payment Date: " + p.paymentDate);
                out.add(e);
            }
        }
        for (Tenant t : DataStore.I.tenants) {
            if (t.moveIn != null && YearMonth.from(t.moveIn).equals(m)) addMove(out, t, t.moveIn, "Move-in: " + t.name);
            if (t.expectedCheckout != null && YearMonth.from(t.expectedCheckout).equals(m))
                addMove(out, t, t.expectedCheckout, "Checkout: " + t.name);
        }
        // status filter
        if (sf != null && !"All".equals(sf))
            out.removeIf(e -> "Move-in/Checkout".equals(sf) ? !"Move-in/Checkout".equals(e.kind)
                    : !e.kind.equals(sf));
        return out;
    }

    private void addMove(List<CalEvent> out, Tenant t, LocalDate d, String title) {
        String tf = (String) tenantFilter.getSelectedItem(), rf = (String) roomFilter.getSelectedItem();
        if (tf != null && !"All Tenants".equals(tf) && !t.name.equals(tf)) return;
        if (rf != null && !"All Rooms".equals(rf) && !t.roomNumber.equals(rf)) return;
        CalEvent e = new CalEvent(); e.date = d; e.kind = "Move-in/Checkout";
        e.color = Theme.PURPLE; e.colorBg = Theme.PURPLE_L; e.title = title;
        e.details = "Tenant: " + t.name + "\nTenant ID: " + t.id + "\nRoom: " + t.roomNumber +
                "\nMonthly Rent: " + Theme.money(t.monthlyRent) + "\nMove-in Date: " + DateUtil.fmt(t.moveIn) +
                "\nCheckout Date: " + DateUtil.fmt(t.expectedCheckout) + "\nStatus: " + t.status +
                "\nOutstanding Balance: " + Theme.money(DataStore.I.tenantBalance(t));
        out.add(e);
    }

    private String paymentDetails(Payment p, String firstLine) {
        return "Tenant: " + p.tenantName + "\nTenant ID: " + p.tenantId + "\nRoom: " + p.roomNumber +
                "\nMonthly Rent: " + Theme.money(p.amountDue) + "\n" + firstLine +
                "\nPayment Status: " + p.status() + "\nAmount Paid: " + Theme.money(p.amountPaid) +
                "\nRemaining Balance: " + Theme.money(p.remainingBalance()) + "\nPayment Method: " + p.method;
    }

    private JComponent monthly() {
        List<CalEvent> evs = events(shown);
        JPanel wrap = new JPanel(new GridLayout(0, 7, 6, 6)); wrap.setOpaque(false);
        wrap.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        for (String d : new String[]{"Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"}) {
            JLabel h = new JLabel(d, SwingConstants.CENTER); h.setFont(Theme.H2); h.setForeground(Theme.MUTED);
            wrap.add(h);
        }
        LocalDate first = shown.atDay(1);
        for (int i = 0; i < first.getDayOfWeek().getValue() % 7; i++) wrap.add(new JPanel());
        for (int day = 1; day <= shown.lengthOfMonth(); day++) {
            LocalDate date = shown.atDay(day);
            JPanel cell = new JPanel(); cell.setLayout(new BoxLayout(cell, BoxLayout.Y_AXIS));
            cell.setBackground(Color.WHITE);
            cell.setPreferredSize(new Dimension(160, 96));
            JLabel dl = new JLabel(day + (date.equals(LocalDate.now()) ? "  (Today)" : ""));
            dl.setFont(Theme.H2); dl.setForeground(date.equals(LocalDate.now()) ? Theme.ACCENT : Theme.TEXT);
            dl.setAlignmentX(Component.LEFT_ALIGNMENT);
            dl.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 6));
            cell.add(dl);
            for (CalEvent e : evs) {
                if (!e.date.equals(date)) continue;
                if (cell.getComponentCount() > 4) { JLabel more = new JLabel("  + moreâ€¦"); more.setFont(Theme.SMALL); more.setAlignmentX(Component.LEFT_ALIGNMENT); cell.add(more); break; }
                JLabel chip = new JLabel("  " + e.kind + ": " + e.title.split(" â€” ")[0] + "  ");
                chip.setOpaque(true); chip.setBackground(e.colorBg); chip.setForeground(e.color.darker());
                chip.setFont(Theme.SMALL); chip.setAlignmentX(Component.LEFT_ALIGNMENT);
                chip.setBorder(BorderFactory.createEmptyBorder(1, 2, 1, 2));
                chip.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                chip.addMouseListener(new MouseAdapter() {
                    @Override public void mouseClicked(MouseEvent me) { showDetails(e); }
                });
                cell.add(chip);
            }
            cell.addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent me) { selected = date; }
            });
            wrap.add(cell);
        }
        return wrap;
    }

    private JComponent weekly() {
        JPanel wrap = new JPanel(new GridLayout(1, 7, 6, 6)); wrap.setOpaque(false);
        LocalDate start = selected.withDayOfYear(selected.getDayOfYear() - (selected.getDayOfWeek().getValue() % 7));
        for (int i = 0; i < 7; i++) {
            LocalDate d = start.plusDays(i);
            if (!YearMonth.from(d).equals(shown)) { wrap.add(new JPanel()); continue; }
            JPanel col = new JPanel(); col.setLayout(new BoxLayout(col, BoxLayout.Y_AXIS));
            col.setBackground(Color.WHITE);
            JLabel h = new JLabel(d.getDayOfWeek() + " " + d.getDayOfMonth());
            h.setFont(Theme.H2); h.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6)); h.setAlignmentX(Component.LEFT_ALIGNMENT);
            col.add(h);
            for (CalEvent e : events(YearMonth.from(d)))
                if (e.date.equals(d)) {
                    JLabel chip = new JLabel("  " + e.kind + " â€” " + e.paymentOrTenant() + "  ");
                    chip.setOpaque(true); chip.setBackground(e.colorBg); chip.setForeground(e.color.darker());
                    chip.setFont(Theme.SMALL); chip.setAlignmentX(Component.LEFT_ALIGNMENT);
                    chip.addMouseListener(new MouseAdapter() {
                        @Override public void mouseClicked(MouseEvent me) { showDetails(e); }
                    });
                    col.add(chip);
                }
            wrap.add(col);
        }
        return wrap;
    }

    private JComponent daily() {
        List<CalEvent> evs = new ArrayList<>();
        for (CalEvent e : events(YearMonth.from(selected))) if (e.date.equals(selected)) evs.add(e);
        JPanel list = new JPanel(); list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS)); list.setOpaque(false);
        JLabel h = new JLabel(selected.format(DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy")) +
                (selected.equals(LocalDate.now()) ? "  (Today)" : ""));
        h.setFont(Theme.H2); list.add(h); list.add(Box.createVerticalStrut(8));
        if (evs.isEmpty()) { JLabel none = new JLabel("No rent events for this day."); none.setForeground(Theme.MUTED); list.add(none); }
        for (CalEvent e : evs) {
            JLabel chip = new JLabel("  " + e.kind + " â€” " + e.title + "  ");
            chip.setOpaque(true); chip.setBackground(e.colorBg); chip.setForeground(e.color.darker());
            chip.setFont(Theme.BODY); chip.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
            chip.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
            chip.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            chip.addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent me) { showDetails(e); }
            });
            list.add(chip); list.add(Box.createVerticalStrut(4));
        }
        return list;
    }

    /** Clickable event details + editable due date for unpaid schedules. */
    private void showDetails(CalEvent e) {
        Object[] options = (e.payment != null && e.payment.remainingBalance() > 0)
                ? new Object[]{"Edit Rent Schedule", "Close"} : new Object[]{"Close"};
        int r = JOptionPane.showOptionDialog(this, e.details, e.kind + " â€” " + e.title,
                JOptionPane.DEFAULT_OPTION, JOptionPane.INFORMATION_MESSAGE, null, options, "Close");
        if (r == 0 && e.payment != null && e.payment.remainingBalance() > 0) {
            String nd = JOptionPane.showInputDialog(this, "New due date (yyyy-mm-dd):", e.payment.dueDate.toString());
            LocalDate parsed = DateUtil.parse(nd, null);
            if (parsed != null) {
                e.payment.dueDate = parsed;
                DataStore.I.log("Updated rent due date for " + e.payment.tenantName + " to " + parsed);
                JOptionPane.showMessageDialog(this, "Due date updated.", "Success", JOptionPane.INFORMATION_MESSAGE);
                refresh();
            } else if (nd != null) JOptionPane.showMessageDialog(this, "Invalid date format.", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void addSchedule() {
        JComboBox<String> tb = new JComboBox<>();
        for (Tenant t : DataStore.I.tenants) if (!"Checked Out".equals(t.status)) tb.addItem(t.id + " â€” " + t.name);
        JTextField due = new JTextField(LocalDate.now().plusMonths(1).withDayOfMonth(1).toString());
        JTextField amount = new JTextField();
        JPanel form = Theme.formPanel(new String[]{"Tenant", "Due Date (yyyy-mm-dd)", "Amount Due"},
                new JComponent[]{tb, due, amount});
        if (JOptionPane.showConfirmDialog(this, form, "Add Rent Schedule",
                JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            try {
                Tenant t = DataStore.I.binaryFindTenant(((String) tb.getSelectedItem()).split(" â€” ")[0]);
                Payment p = new Payment(DataStore.I.nextPaymentId(), t.id, t.name, t.roomNumber,
                        Double.parseDouble(amount.getText().trim()), 0,
                        LocalDate.parse(due.getText().trim()), null, "Cash", "Monthly");
                DataStore.I.payments.add(p);
                DataStore.I.log("Added rent schedule " + p.id + " for " + t.name + " due " + p.dueDate);
                JOptionPane.showMessageDialog(this, "Rent schedule added.", "Success", JOptionPane.INFORMATION_MESSAGE);
                refresh();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Check amount and date (yyyy-mm-dd).", "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
}

// ================= TENANT QUEUE (FIFO) =================
class QueuePanel extends JPanel implements Refreshable {
    private final JTable table = new JTable();

    public QueuePanel() { setBackground(Theme.BG); refresh(); }

    @Override public void refresh() {
        removeAll();
        setLayout(new BorderLayout(14, 12));
        setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        JLabel title = new JLabel("Tenant Queue / Reservation (FIFO)"); title.setFont(Theme.TITLE);
        JLabel sub = new JLabel("Applicants are served in First-In-First-Out order.");
        sub.setFont(Theme.SMALL); sub.setForeground(Theme.MUTED);
        JPanel left = new JPanel(); left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS)); left.setOpaque(false);
        left.add(title); left.add(sub);
        JPanel tools = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0)); tools.setOpaque(false);
        JButton add = Theme.button("Add Reservation", Theme.ACCENT, 140); add.addActionListener(e -> addDialog());
        JButton serve = Theme.button("Serve Next", Theme.GREEN, 110); serve.addActionListener(e -> serveNext());
        JButton approve = Theme.button("Approve Selected", Theme.ORANGE, 150); approve.addActionListener(e -> approve());
        JButton remove = Theme.button("Remove Selected", Theme.RED, 140); remove.addActionListener(e -> remove());
        tools.add(add); tools.add(serve); tools.add(approve); tools.add(remove);
        JPanel north = new JPanel(new BorderLayout()); north.setOpaque(false);
        north.add(left, BorderLayout.WEST); north.add(tools, BorderLayout.EAST);
        add(north, BorderLayout.NORTH);
        add(Theme.card("Waiting List", new JScrollPane(table)), BorderLayout.CENTER);
        fill();
        revalidate(); repaint();
    }

    private List<Reservation> snapshot() { return new ArrayList<>(DataStore.I.queue); }

    private void fill() {
        DefaultTableModel m = new DefaultTableModel(new Object[]{"Queue #", "Applicant Name", "Contact Number",
                "Preferred Room Type", "Reservation Date", "Expected Move-in", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; } };
        int pos = 1;
        for (Reservation r : DataStore.I.queue)
            m.addRow(new Object[]{r.queueNumber, r.name, r.contact, r.preferredType,
                    r.reservationDate, DateUtil.fmt(r.expectedMoveIn), r.status + "  (position " + pos++ + ")"});
        table.setModel(m); Theme.styleTable(table);
    }

    private void addDialog() {
        JTextField name = new JTextField(), contact = new JTextField();
        JComboBox<String> type = new JComboBox<>(new String[]{"Single", "Shared", "Dormitory"});
        JTextField moveIn = new JTextField(LocalDate.now().plusDays(7).toString());
        JPanel form = Theme.formPanel(new String[]{"Applicant Name", "Contact Number", "Preferred Room Type",
                "Expected Move-in (yyyy-mm-dd)"}, new JComponent[]{name, contact, type, moveIn});
        if (JOptionPane.showConfirmDialog(this, form, "Add Reservation",
                JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            if (name.getText().trim().isEmpty()) { msg("Applicant name is required.", true); return; }
            int qn = DataStore.I.queue.isEmpty() ? 1
                    : DataStore.I.queue.stream().mapToInt(x -> x.queueNumber).max().getAsInt() + 1;
            DataStore.I.queue.add(new Reservation(qn, name.getText().trim(), contact.getText().trim(),
                    (String) type.getSelectedItem(), LocalDate.now(), DateUtil.parse(moveIn.getText(), LocalDate.now().plusDays(7))));
            DataStore.I.log("Added reservation for " + name.getText().trim() + " (Queue #" + qn + ")");
            msg("Reservation added. Queue #" + qn, false); refresh();
        }
    }

    /** FIFO: serve the first Waiting applicant and assign an available room. */
    private void serveNext() {
        Reservation next = null;
        for (Reservation r : DataStore.I.queue) if ("Waiting".equals(r.status)) { next = r; break; }
        if (next == null) { msg("No waiting applicant in the queue.", true); return; }
        List<Room> free = new ArrayList<>();
        for (Room r : DataStore.I.rooms) if ("Available".equals(r.status)) free.add(r);
        if (free.isEmpty()) { msg("No available rooms to assign.", true); return; }
        JComboBox<String> roomBox = new JComboBox<>();
        for (Room r : free) roomBox.addItem(r.roomNumber + " â€” " + r.type + " â€” " + Theme.money(r.rate));
        JPanel form = Theme.formPanel(new String[]{"Applicant", "Assign Available Room"},
                new JComponent[]{new JLabel(next.name), roomBox});
        if (JOptionPane.showConfirmDialog(this, form, "Serve Next Applicant (Queue #" + next.queueNumber + ")",
                JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            Room room = DataStore.I.findRoomByNumber(((String) roomBox.getSelectedItem()).split(" â€” ")[0]);
            if (room.occupants >= room.capacity) { msg("Room " + room.roomNumber + " is already full.", true); return; }
            Tenant t = new Tenant(DataStore.I.nextTenantId(), next.name, next.contact, "Other",
                    room.roomNumber, room.rate, LocalDate.now(), LocalDate.now().plusMonths(6),
                    LocalDate.now().getDayOfMonth(), "Active");
            DataStore.I.tenants.add(t);
            room.occupants++; room.status = "Occupied";
            DataStore.I.rentals.add(new Rental(DataStore.I.nextRentalId(), t.id, t.name, room.roomNumber,
                    room.rate, room.rate, LocalDate.now(), LocalDate.now(),
                    LocalDate.now().plusMonths(6), LocalDate.now().plusMonths(6)));
            next.status = "Served";
            DataStore.I.queue.remove(next);
            DataStore.I.log("Served applicant " + next.name + " and assigned Room " + room.roomNumber);
            msg(next.name + " checked in to Room " + room.roomNumber + ".", false); refresh();
        }
    }

    private void approve() {
        int r = table.getSelectedRow();
        if (r < 0) { msg("Select a reservation first.", true); return; }
        Reservation res = snapshot().get(r);
        res.status = "Approved";
        DataStore.I.log("Approved reservation for " + res.name);
        msg("Reservation approved for " + res.name, false); refresh();
    }

    private void remove() {
        int r = table.getSelectedRow();
        if (r < 0) { msg("Select a reservation first.", true); return; }
        Reservation res = snapshot().get(r);
        if (JOptionPane.showConfirmDialog(this, "Remove reservation of " + res.name + "?",
                "Confirm", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            DataStore.I.queue.remove(res);
            DataStore.I.log("Removed reservation of " + res.name);
            refresh();
        }
    }

    private void msg(String m, boolean err) {
        JOptionPane.showMessageDialog(this, m, err ? "Error" : "Success",
                err ? JOptionPane.ERROR_MESSAGE : JOptionPane.INFORMATION_MESSAGE);
    }
}