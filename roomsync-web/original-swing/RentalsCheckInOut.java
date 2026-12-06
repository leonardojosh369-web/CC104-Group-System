package boardinghouse;

/*
 * Rentals + Check-In + Check-Out modules (BHMS).
 * Contains: RentalPanel, Modules (shared checkout logic), CheckInPanel, CheckOutPanel.
 * Classes are package-private (no 'public') because a Java file may declare at most
 * one public class. Replace the original Modules.java if it still exists.
 */

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

// ================= RENTAL MANAGEMENT =================
class RentalPanel extends JPanel implements Refreshable {
    private final JTable table = new JTable();
    private final JTextField search = new JTextField(12);

    public RentalPanel() { setBackground(Theme.BG); refresh(); }

    @Override public void refresh() {
        removeAll();
        setLayout(new BorderLayout(14, 12));
        setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        JLabel t = new JLabel("Rental Management"); t.setFont(Theme.TITLE);
        JPanel tools = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0)); tools.setOpaque(false);
        JButton add = Theme.button("Add Agreement", Theme.ACCENT, 140); add.addActionListener(e -> addRental());
        JButton ext = Theme.button("Extend Rental", Theme.ORANGE, 130); ext.addActionListener(e -> extend());
        JButton out = Theme.button("Record Checkout", Theme.RED, 150); out.addActionListener(e -> checkout());
        JButton find = Theme.button("Search", Theme.ACCENT, 90);
        find.addActionListener(e -> fill(DataStore.I.searchRentals(search.getText())));
        tools.add(new JLabel("Search:")); tools.add(search); tools.add(find);
        tools.add(add); tools.add(ext); tools.add(out);
        JPanel north = new JPanel(new BorderLayout()); north.setOpaque(false);
        north.add(t, BorderLayout.WEST); north.add(tools, BorderLayout.EAST);
        add(north, BorderLayout.NORTH);
        add(Theme.card("Rental Agreements (Days Left auto-computed)", new JScrollPane(table)), BorderLayout.CENTER);
        fill(DataStore.I.rentals);
        revalidate(); repaint();
    }

    private void fill(List<Rental> list) {
        DefaultTableModel m = new DefaultTableModel(new Object[]{"Rental ID", "Tenant", "Room", "Monthly Rent",
                "Contract Start", "Contract End", "Expected Checkout", "Deposit", "Days Left", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; } };
        for (Rental r : list) m.addRow(new Object[]{r.id, r.tenantName, r.roomNumber, Theme.money(r.monthlyRent),
                r.contractStart, r.contractEnd, r.expectedCheckout, Theme.money(r.deposit), r.remainingDays(), r.status});
        table.setModel(m); Theme.styleTable(table);
    }

    private Rental selected() {
        int r = table.getSelectedRow();
        return r < 0 ? null : DataStore.I.binaryFindRental((String) table.getValueAt(r, 0));
    }

    private void addRental() {
        JComboBox<String> tb = new JComboBox<>(), rb = new JComboBox<>();
        for (Tenant t : DataStore.I.tenants) if (!"Checked Out".equals(t.status)) tb.addItem(t.id + " â€” " + t.name);
        for (Room r : DataStore.I.rooms) if ("Available".equals(r.status)) rb.addItem(r.roomNumber);
        JTextField dep = new JTextField("1000");
        JTextField end = new JTextField(LocalDate.now().plusMonths(6).toString());
        JPanel form = Theme.formPanel(new String[]{"Tenant", "Room (Available)", "Deposit",
                "Contract End (yyyy-mm-dd)"}, new JComponent[]{tb, rb, dep, end});
        if (JOptionPane.showConfirmDialog(this, form, "Add Rental Agreement",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        if (tb.getSelectedItem() == null || rb.getSelectedItem() == null);
        double deposit;
        try { deposit = Double.parseDouble(dep.getText().trim()); }
        catch (NumberFormatException ex) { msg("Deposit must be a number.", true); return; }
        LocalDate endD = DateUtil.parse(end.getText(), null);
        if (endD == null) { msg("Contract End must be yyyy-mm-dd.", true); return; }
        Tenant t = DataStore.I.binaryFindTenant(((String) tb.getSelectedItem()).split(" â€” ")[0]);
        Room room = DataStore.I.findRoomByNumber((String) rb.getSelectedItem());
        Rental r = new Rental(DataStore.I.nextRentalId(), t.id, t.name, room.roomNumber, room.rate,
                deposit, LocalDate.now(), LocalDate.now(), endD, endD);
        DataStore.I.rentals.add(r);
        t.roomNumber = room.roomNumber; t.monthlyRent = room.rate; t.status = "Active";
        t.moveIn = LocalDate.now(); t.expectedCheckout = endD;
        room.occupants++; room.status = "Occupied";
        DataStore.I.log("Added rental agreement " + r.id + " for " + t.name + " (Room " + room.roomNumber + ")");
        msg("Rental agreement created.", false); refresh();
    }

    private void extend() {
        Rental r = selected();
        if (r == null) { msg("Select a rental first.", true); return; }
        if (!"Active".equals(r.status)) { msg("Only active rentals can be extended.", true); return; }
        String nd = JOptionPane.showInputDialog(this, "New contract end date (yyyy-mm-dd):", r.contractEnd.toString());
        LocalDate d = DateUtil.parse(nd, null);
        if (d == null) { if (nd != null) msg("Invalid date format.", true); return; }
        r.contractEnd = d; r.expectedCheckout = d;
        Tenant t = DataStore.I.binaryFindTenant(r.tenantId);
        if (t != null) t.expectedCheckout = d;
        DataStore.I.log("Extended rental " + r.id + " for " + r.tenantName + " until " + d);
        msg("Rental extended to " + d + ".", false); refresh();
    }

    private void checkout() {
        Rental r = selected();
        if (r == null) { msg("Select a rental first.", true); return; }
        if (!"Active".equals(r.status)) { msg("This rental is already completed.", true); return; }
        Tenant t = DataStore.I.binaryFindTenant(r.tenantId);
        if (t == null) { msg("Tenant not found.", true); return; }
        double outstanding = DataStore.I.tenantBalance(t);
        double refund = Math.max(0, r.deposit - outstanding);
        if (JOptionPane.showConfirmDialog(this, "Check out " + r.tenantName + " from Room " + r.roomNumber +
                        "?\nOutstanding rent: " + Theme.money(outstanding) +
                        "\nRefundable deposit: " + Theme.money(refund), "Confirm Checkout",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        Modules.checkOutTenant(t, r, LocalDate.now(), 0, "Good");
        msg("Checkout recorded. Deposit refund: " + Theme.money(refund), false);
        refresh();
    }

    private void msg(String m, boolean err) {
        JOptionPane.showMessageDialog(this, m, err ? "Error" : "Success",
                err ? JOptionPane.ERROR_MESSAGE : JOptionPane.INFORMATION_MESSAGE);
    }
}

/** Shared check-out logic (used by Rental and Check-Out modules). */
class Modules {
    static void checkOutTenant(Tenant t, Rental r, LocalDate actual, double damages, String condition) {
        double outstanding = DataStore.I.tenantBalance(t);
        double refund = Math.max(0, r.deposit - outstanding - damages);
        t.status = "Checked Out"; t.expectedCheckout = actual;
        r.status = "Completed";
        Room room = DataStore.I.findRoomByNumber(r.roomNumber);
        if (room != null) { room.occupants = Math.max(0, room.occupants - 1);
            if (room.occupants == 0) room.status = "Available"; }   // room ready for occupancy again
        CheckoutRecord c = new CheckoutRecord();
        c.id = "C-" + String.format("%03d", DataStore.I.checkouts.size() + 1);
        c.tenantName = t.name; c.roomNumber = r.roomNumber; c.checkin = r.moveIn;
        c.actual = actual; c.expected = r.expectedCheckout; c.outstanding = outstanding;
        c.damages = damages; c.refund = refund; c.finalAmount = outstanding + damages; c.condition = condition;
        DataStore.I.checkouts.add(c);                                    // LinkedList
        long months = r.moveIn == null ? 0 : Math.max(1, ChronoUnit.MONTHS.between(r.moveIn, actual));
        double paid = 0;
        for (Payment p : DataStore.I.payments) if (p.tenantId.equals(t.id)) paid += p.amountPaid;
        DataStore.I.history.add(new RentalHistoryEntry(t.name, r.roomNumber, r.moveIn, actual, months, paid, "Completed"));
        DataStore.I.log("Checked out tenant " + t.name + " from Room " + r.roomNumber +
                " (refund: " + Theme.money(refund) + ")");
    }
}

// ================= CHECK-IN =================
class CheckInPanel extends JPanel implements Refreshable {
    private final JComboBox<String> tenantBox = new JComboBox<>(), roomBox = new JComboBox<>();
    private final JTextField dep = new JTextField("1000"), initial = new JTextField("0"),
            moveIn = new JTextField(LocalDate.now().toString()),
            checkout = new JTextField(LocalDate.now().plusMonths(6).toString());
    private final JTable table = new JTable();

    public CheckInPanel() { setBackground(Theme.BG); refresh(); }

    @Override public void refresh() {
        removeAll();
        setLayout(new BorderLayout(14, 12));
        setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        JLabel t = new JLabel("Check-In Management"); t.setFont(Theme.TITLE);
        JPanel north = new JPanel(new BorderLayout()); north.setOpaque(false); north.add(t, BorderLayout.WEST);
        add(north, BorderLayout.NORTH);

        JPanel form = Theme.card(new BorderLayout(10, 10));
        form.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        tenantBox.removeAllItems();
        for (Tenant x : DataStore.I.tenants)
            if ("Reserved".equals(x.status) || ("Active".equals(x.status) && "-".equals(x.roomNumber)))
                tenantBox.addItem(x.id + " â€” " + x.name);
        roomBox.removeAllItems();
        for (Room x : DataStore.I.rooms) if ("Available".equals(x.status)) roomBox.addItem(x.roomNumber);
        form.add(Theme.formPanel(new String[]{"Tenant", "Assign Available Room", "Check-in Date",
                        "Expected Checkout (yyyy-mm-dd)", "Security Deposit", "Initial Payment"},
                new JComponent[]{tenantBox, roomBox, moveIn, checkout, dep, initial}), BorderLayout.CENTER);
        JButton checkIn = Theme.button("Check In Tenant", Theme.ACCENT, 150);
        checkIn.addActionListener(e -> doCheckIn());
        form.add(checkIn, BorderLayout.SOUTH);
        form.setPreferredSize(new Dimension(360, 0));

        JPanel body = new JPanel(new BorderLayout(14, 0)); body.setOpaque(false);
        body.add(form, BorderLayout.WEST);
        body.add(Theme.card("Current Check-ins (Active Rentals)", new JScrollPane(table)), BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);
        fill();
        revalidate(); repaint();
    }

    private void fill() {
        DefaultTableModel m = new DefaultTableModel(new Object[]{"Check-in ID", "Tenant", "Room", "Check-in Date",
                "Contract Start", "Expected Checkout", "Monthly Rent", "Deposit", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; } };
        for (Rental r : DataStore.I.rentals) if ("Active".equals(r.status))
            m.addRow(new Object[]{r.id, r.tenantName, r.roomNumber, r.moveIn, r.contractStart,
                    r.expectedCheckout, Theme.money(r.monthlyRent), Theme.money(r.deposit), "Checked In"});
        table.setModel(m); Theme.styleTable(table);
    }

    private void doCheckIn() {
        if (tenantBox.getSelectedItem() == null || roomBox.getSelectedItem() == null) {
            msg("Select a tenant and an available room.", true); return; }
        double deposit, init;
        try { deposit = Double.parseDouble(dep.getText().trim()); init = Double.parseDouble(initial.getText().trim()); }
        catch (NumberFormatException ex) { msg("Deposit and Initial Payment must be numbers.", true); return; }
        Tenant t = DataStore.I.binaryFindTenant(((String) tenantBox.getSelectedItem()).split(" â€” ")[0]);
        Room room = DataStore.I.findRoomByNumber((String) roomBox.getSelectedItem());
        if (t == null || room == null) { msg("Tenant or room not found.", true); return; }
        if (room.occupants >= room.capacity) { msg("Room " + room.roomNumber + " is already full.", true); return; }
        LocalDate in = DateUtil.parse(moveIn.getText(), LocalDate.now());
        LocalDate out = DateUtil.parse(checkout.getText(), null);
        if (out == null) { msg("Expected Checkout must be yyyy-mm-dd.", true); return; }
        Rental r = new Rental(DataStore.I.nextRentalId(), t.id, t.name, room.roomNumber, room.rate,
                deposit, in, in, out, out);
        DataStore.I.rentals.add(r);
        t.roomNumber = room.roomNumber; t.monthlyRent = room.rate; t.status = "Active";
        t.moveIn = in; t.expectedCheckout = out;
        room.occupants++; room.status = "Occupied";          // auto room status update
        if (init > 0) {
            YearMonth next = YearMonth.from(in.plusMonths(1));
            LocalDate firstDue = next.atDay(Math.min(t.rentDueDay, next.lengthOfMonth())); // safe day clamp
            DataStore.I.payments.add(new Payment(DataStore.I.nextPaymentId(), t.id, t.name,
                    room.roomNumber, room.rate, init, firstDue, in, "Cash", "Monthly"));
        }
        DataStore.I.log("Checked in tenant " + t.name + " to Room " + room.roomNumber);
        msg(t.name + " checked in to Room " + room.roomNumber + ".", false);
        refresh();
    }

    private void msg(String m, boolean err) {
        JOptionPane.showMessageDialog(this, m, err ? "Error" : "Success",
                err ? JOptionPane.ERROR_MESSAGE : JOptionPane.INFORMATION_MESSAGE);
    }
}

// ================= CHECK-OUT =================
class CheckOutPanel extends JPanel implements Refreshable {
    private final JComboBox<String> tenantBox = new JComboBox<>();
    private final JTextField actual = new JTextField(LocalDate.now().toString()),
            damages = new JTextField("0");
    private final JComboBox<String> condition = new JComboBox<>(
            new String[]{"Good", "Minor scratches", "Needs repair"});
    private final JLabel lblOut = new JLabel("â€”"), lblRefund = new JLabel("â€”"), lblFinal = new JLabel("â€”");
    private final JTable table = new JTable();

    public CheckOutPanel() { setBackground(Theme.BG); refresh(); }

    @Override public void refresh() {
        removeAll();
        setLayout(new BorderLayout(14, 12));
        setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        JLabel t = new JLabel("Check-Out Management"); t.setFont(Theme.TITLE);
        add(t, BorderLayout.NORTH);

        JPanel form = Theme.card(new BorderLayout(10, 10));
        form.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        tenantBox.removeAllItems();
        for (Tenant x : DataStore.I.tenants)
            if ("Active".equals(x.status) && !"-".equals(x.roomNumber)) tenantBox.addItem(x.id + " â€” " + x.name);
        JPanel f = Theme.formPanel(new String[]{"Tenant", "Actual Checkout (yyyy-mm-dd)",
                        "Damages / Additional Charges", "Room Condition"},
                new JComponent[]{tenantBox, actual, damages, condition});
        JPanel calc = new JPanel(new GridLayout(3, 1)); calc.setOpaque(false);
        lblOut.setFont(Theme.H2); lblOut.setForeground(Theme.RED);
        lblRefund.setFont(Theme.H2); lblRefund.setForeground(Theme.GREEN);
        lblFinal.setFont(Theme.H2); lblFinal.setForeground(Theme.ORANGE);
        calc.add(lblOut); calc.add(lblRefund); calc.add(lblFinal);
        JButton compute = Theme.button("Calculate", Theme.NAVY2, 110); compute.addActionListener(e -> compute());
        JButton out = Theme.button("Check Out Tenant", Theme.ACCENT, 150); out.addActionListener(e -> doCheckout());
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0)); btns.setOpaque(false);
        btns.add(compute); btns.add(out);
        JPanel west = new JPanel(new BorderLayout(10, 10)); west.setOpaque(false);
        west.add(f, BorderLayout.NORTH); west.add(Theme.card("Summary", calc), BorderLayout.CENTER);
        west.add(btns, BorderLayout.SOUTH);
        west.setPreferredSize(new Dimension(360, 0));

        JPanel body = new JPanel(new BorderLayout(14, 0)); body.setOpaque(false);
        body.add(west, BorderLayout.WEST);
        body.add(Theme.card("Checkout History", new JScrollPane(table)), BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);
        fill();
        revalidate(); repaint();
    }

    private Rental rentalOf(Tenant t) {
        for (Rental r : DataStore.I.rentals) if ("Active".equals(r.status) && r.tenantId.equals(t.id)) return r;
        return null;
    }

    private void compute() {
        if (tenantBox.getSelectedItem() == null) return;
        Tenant t = DataStore.I.binaryFindTenant(((String) tenantBox.getSelectedItem()).split(" â€” ")[0]);
        if (t == null) return;
        Rental r = rentalOf(t);
        double out = DataStore.I.tenantBalance(t);
        double dmg; try { dmg = Double.parseDouble(damages.getText().trim()); } catch (NumberFormatException ex) { dmg = 0; }
        double refund = r == null ? 0 : Math.max(0, r.deposit - out - dmg);
        lblOut.setText("Outstanding Rent: " + Theme.money(out));
        lblRefund.setText("Refundable Deposit: " + Theme.money(refund));
        lblFinal.setText("Final Amount Due: " + Theme.money(out + dmg));
    }

    private void doCheckout() {
        if (tenantBox.getSelectedItem() == null) { msg("Select a tenant.", true); return; }
        Tenant t = DataStore.I.binaryFindTenant(((String) tenantBox.getSelectedItem()).split(" â€” ")[0]);
        if (t == null) { msg("Tenant not found.", true); return; }
        Rental r = rentalOf(t);
        if (r == null) { msg("No active rental found for this tenant.", true); return; }
        if (JOptionPane.showConfirmDialog(this, "Check out " + t.name + " now?", "Confirm Checkout",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        double dmg; try { dmg = Double.parseDouble(damages.getText().trim()); } catch (NumberFormatException ex) { dmg = 0; }
        double refund = Math.max(0, r.deposit - DataStore.I.tenantBalance(t) - dmg);
        Modules.checkOutTenant(t, r, DateUtil.parse(actual.getText(), LocalDate.now()), dmg,
                (String) condition.getSelectedItem());
        msg("Checkout complete. Deposit refund: " + Theme.money(refund), false);
        refresh();
    }

    private void fill() {
        DefaultTableModel m = new DefaultTableModel(new Object[]{"Checkout ID", "Tenant", "Room", "Check-in Date",
                "Actual Checkout", "Expected Checkout", "Outstanding", "Damages", "Refund", "Condition", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; } };
        Iterator<CheckoutRecord> it = DataStore.I.checkouts.descendingIterator(); // newest first
        while (it.hasNext()) { CheckoutRecord c = it.next();
            m.addRow(new Object[]{c.id, c.tenantName, c.roomNumber, DateUtil.fmt(c.checkin), DateUtil.fmt(c.actual),
                    DateUtil.fmt(c.expected), Theme.money(c.outstanding), Theme.money(c.damages),
                    Theme.money(c.refund), c.condition, c.status}); }
        table.setModel(m); Theme.styleTable(table);
    }

    private void msg(String m, boolean err) {
        JOptionPane.showMessageDialog(this, m, err ? "Error" : "Success",
                err ? JOptionPane.ERROR_MESSAGE : JOptionPane.INFORMATION_MESSAGE);
    }
}