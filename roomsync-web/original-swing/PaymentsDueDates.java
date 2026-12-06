package boardinghouse;

/*
 * Payments + Due Dates modules (BHMS).
 * Contains: PaymentPanel, DueDateMonitorPanel.
 * Classes are package-private (no 'public') because a Java file may declare at most
 * one public class. Replace the original PaymentPanel.java and DueDateMonitorPanel.java.
 */

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

// ================= PAYMENTS =================
class PaymentPanel extends JPanel implements Refreshable {
    private final JTextField fSearch = new JTextField(12);
    private final JComboBox<String> tenantBox = new JComboBox<>();
    private final JTextField fDue = new JTextField(), fPaid = new JTextField("0"),
            fDueDate = new JTextField(), fPayDate = new JTextField(), fPeriod = new JTextField("Monthly");
    private final JComboBox<String> method = new JComboBox<>(new String[]{"Cash", "GCash", "Bank Transfer"});
    private final JTable table = new JTable();
    private Payment selected;
    private boolean loading;   // true while the form is being filled in code (suppresses the tenant listener)

    public PaymentPanel() {
        setBackground(Theme.BG);
        buildUI();      // built ONCE (previously rebuilt on every refresh, stacking duplicate listeners)
        refresh();
    }

    private void buildUI() {
        setLayout(new BorderLayout(14, 12));
        setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        JLabel title = new JLabel("Rent Payment Management"); title.setFont(Theme.TITLE);
        JPanel tools = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0)); tools.setOpaque(false);
        JButton search = Theme.button("Search", Theme.ACCENT, 90);
        search.addActionListener(e -> fill(DataStore.I.searchPayments(fSearch.getText())));
        fSearch.addActionListener(e -> fill(DataStore.I.searchPayments(fSearch.getText())));   // Enter key
        JButton sort = Theme.button("Sort by Tenant", Theme.NAVY2, 130);
        // was fill(DataStore.I.payments): the button never sorted anything
        sort.addActionListener(e -> fill(DataStore.I.paymentsSortedByTenant(
                DataStore.I.searchPayments(fSearch.getText()))));
        tools.add(new JLabel("Search:")); tools.add(fSearch); tools.add(search); tools.add(sort);
        JPanel north = new JPanel(new BorderLayout()); north.setOpaque(false);
        north.add(title, BorderLayout.WEST); north.add(tools, BorderLayout.EAST);
        add(north, BorderLayout.NORTH);

        tenantBox.addActionListener(e -> prefillFromTenant());

        JPanel form = Theme.card(new BorderLayout(10, 10));
        form.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        form.setPreferredSize(new Dimension(330, 0));
        form.add(Theme.formPanel(new String[]{"Tenant", "Amount Due", "Amount Paid",
                        "Due Date (yyyy-mm-dd)", "Payment Date (yyyy-mm-dd)", "Rent Period", "Payment Method"},
                new JComponent[]{tenantBox, fDue, fPaid, fDueDate, fPayDate, fPeriod, method}), BorderLayout.CENTER);
        JPanel btns = new JPanel(new GridLayout(3, 2, 8, 8)); btns.setOpaque(false);
        JButton rec = Theme.button("Record Payment", Theme.ACCENT, 130); rec.addActionListener(e -> record());
        JButton upd = Theme.button("Update Payment", Theme.ORANGE, 130); upd.addActionListener(e -> update());
        JButton del = Theme.button("Delete", Theme.RED); del.addActionListener(e -> delete());
        JButton clr = Theme.button("Clear", Theme.MUTED); clr.addActionListener(e -> resetForm());
        JButton rcp = Theme.button("Receipt", Theme.GREEN); rcp.addActionListener(e -> receipt());
        JButton view = Theme.button("View Details", Theme.NAVY2, 130); view.addActionListener(e -> view());
        btns.add(rec); btns.add(upd); btns.add(del); btns.add(clr); btns.add(rcp); btns.add(view);
        form.add(btns, BorderLayout.SOUTH);

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && table.getSelectedRow() >= 0) {
                String id = (String) table.getValueAt(table.getSelectedRow(), 0);
                for (Payment p : DataStore.I.payments)
                    if (p.id.equals(id)) { selected = p; loadForm(p); break; }
            }
        });

        JPanel body = new JPanel(new BorderLayout(14, 0)); body.setOpaque(false);
        body.add(form, BorderLayout.WEST);
        body.add(Theme.card("Payment Records (balance & status auto-computed)", new JScrollPane(table)), BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);
    }

    @Override public void refresh() {
        loadTenants();
        resetForm();
        fill(DataStore.I.payments);
    }

    // ---------- tenant combo helpers ----------
    // The label is "T-001 - Name". The id never contains a space, so it is read up to the first space
    // (the old code split on an em dash, which breaks if the file is compiled with a non-UTF-8 charset).
    private static String tenantLabel(String id, String name) { return id + " - " + name; }
    private static String idOf(Object label) {
        if (label == null) return null;
        String s = label.toString();
        int sp = s.indexOf(' ');
        return sp < 0 ? s : s.substring(0, sp);
    }
    private Tenant selectedTenant() { return DataStore.I.binaryFindTenant(idOf(tenantBox.getSelectedItem())); }
    private void selectTenantById(String id) {
        for (int i = 0; i < tenantBox.getItemCount(); i++)
            if (id.equalsIgnoreCase(idOf(tenantBox.getItemAt(i)))) { tenantBox.setSelectedIndex(i); return; }
    }

    private void loadTenants() {
        String keep = idOf(tenantBox.getSelectedItem());
        loading = true;
        try {
            tenantBox.removeAllItems();
            for (Tenant t : DataStore.I.tenants) tenantBox.addItem(tenantLabel(t.id, t.name));
            if (keep != null) selectTenantById(keep);
        } finally { loading = false; }
    }

    /** Shows 2500 for 2500.0 but keeps 2500.5 (the old (int) cast silently dropped decimals on update). */
    private static String num(double v) { return v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(v); }

    private void prefillFromTenant() {
        if (loading) return;
        Tenant t = selectedTenant();
        if (t != null) { fDue.setText(num(t.monthlyRent)); fPeriod.setText("Monthly"); }
    }

    private void resetForm() {
        selected = null;
        table.clearSelection();
        fPaid.setText("0");
        fDueDate.setText(LocalDate.now().withDayOfMonth(1).toString());
        fPayDate.setText(LocalDate.now().toString());
        fPeriod.setText("Monthly");
        method.setSelectedIndex(0);
        prefillFromTenant();
    }

    private void loadForm(Payment p) {
        loading = true;
        try { selectTenantById(p.tenantId); } finally { loading = false; }
        fDue.setText(num(p.amountDue)); fPaid.setText(num(p.amountPaid));
        fDueDate.setText(p.dueDate.toString());
        fPayDate.setText(p.paymentDate == null ? "" : p.paymentDate.toString());
        fPeriod.setText(p.period); method.setSelectedItem(p.method);
    }

    private void fill(List<Payment> list) {
        DefaultTableModel m = new DefaultTableModel(new Object[]{"Payment ID", "Tenant", "Room", "Amount Due",
                "Amount Paid", "Balance", "Due Date", "Payment Date", "Method", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; } };
        for (Payment p : list) m.addRow(new Object[]{p.id, p.tenantName, p.roomNumber,
                Theme.money(p.amountDue), Theme.money(p.amountPaid), Theme.money(p.remainingBalance()),
                p.dueDate, DateUtil.fmt(p.paymentDate), p.method, p.status()});
        table.setModel(m); Theme.styleTable(table);
        table.getColumnModel().getColumn(9).setCellRenderer(statusRenderer());
    }

    private DefaultTableCellRenderer statusRenderer() {
        return new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                Component comp = super.getTableCellRendererComponent(t, v, s, f, r, c);
                setHorizontalAlignment(CENTER);
                switch (String.valueOf(v)) {
                    case "Paid": comp.setBackground(Theme.GREEN_L); comp.setForeground(Theme.GREEN.darker()); break;
                    case "Overdue": comp.setBackground(Theme.RED_L); comp.setForeground(Theme.RED); break;
                    default: comp.setBackground(Theme.ORANGE_L); comp.setForeground(Theme.ORANGE.darker()); // Partial / Pending
                }
                if (s) comp.setBackground(Theme.BLUE_L);
                return comp;
            }
        };
    }

    /** Validates the form; shows a message and returns null if anything is wrong. */
    private Payment buildFromForm(String id) {
        Tenant t = selectedTenant();
        if (t == null) { msg("Select a tenant.", true); return null; }
        try {
            double due = Double.parseDouble(fDue.getText().trim());
            double paid = Double.parseDouble(fPaid.getText().trim());
            if (Double.isNaN(due) || Double.isInfinite(due) || due <= 0) { msg("Amount Due must be greater than zero.", true); return null; }
            if (Double.isNaN(paid) || Double.isInfinite(paid) || paid < 0) { msg("Amount Paid cannot be negative.", true); return null; }
            if (paid > due) { msg("Amount Paid cannot be more than Amount Due.", true); return null; }
            LocalDate dueDate = LocalDate.parse(fDueDate.getText().trim());
            LocalDate payDate = null;
            if (paid > 0) {
                String s = fPayDate.getText().trim();
                payDate = s.isEmpty() ? LocalDate.now() : LocalDate.parse(s);   // a bad date is now reported, not silently replaced
            }
            String period = fPeriod.getText().trim();
            if (period.isEmpty()) period = "Monthly";
            return new Payment(id, t.id, t.name, t.roomNumber, due, paid, dueDate, payDate,
                    (String) method.getSelectedItem(), period);
        } catch (NumberFormatException ex) {
            msg("Amount Due and Amount Paid must be numbers.", true);
        } catch (DateTimeParseException ex) {
            msg("Dates must be in the format yyyy-mm-dd.", true);
        }
        return null;
    }

    private void refreshTenantStatus(String tenantId) {
        Tenant t = DataStore.I.binaryFindTenant(tenantId);
        if (t != null && "Overdue".equals(t.status) && DataStore.I.tenantBalance(t) == 0) t.status = "Active";
    }

    private void record() {
        // peek first: the id is only consumed if validation succeeds (no gaps in P-xxx numbering)
        Payment p = buildFromForm(DataStore.I.peekPaymentId());
        if (p == null) return;
        DataStore.I.nextPaymentId();
        DataStore.I.payments.add(p);
        refreshTenantStatus(p.tenantId);
        DataStore.I.log("Recorded rent payment " + p.id + " for " + p.tenantName + " (" + Theme.money(p.amountPaid) + ")");
        msg("Payment recorded. Status: " + p.status(), false); refresh();
    }

    private void update() {
        if (selected == null) { msg("Select a payment from the table first.", true); return; }
        int idx = DataStore.I.payments.indexOf(selected);
        if (idx < 0) { msg("That payment no longer exists.", true); refresh(); return; }
        Payment p = buildFromForm(selected.id);
        if (p == null) return;
        DataStore.I.payments.set(idx, p);
        refreshTenantStatus(p.tenantId);
        DataStore.I.log("Updated payment " + p.id);
        msg("Payment updated. Status: " + p.status(), false); refresh();
    }

    private void delete() {
        if (selected == null) { msg("Select a payment from the table first.", true); return; }
        if (JOptionPane.showConfirmDialog(this, "Delete payment " + selected.id + "?", "Confirm Delete",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            DataStore.I.payments.remove(selected);
            DataStore.I.log("Deleted payment record " + selected.id);
            msg("Payment deleted.", false); refresh();
        }
    }

    private void view() {
        if (selected == null) { msg("Select a payment from the table first.", true); return; }
        JOptionPane.showMessageDialog(this, "Payment ID: " + selected.id + "\nTenant: " + selected.tenantName +
                "\nRoom: " + selected.roomNumber + "\nAmount Due: " + Theme.money(selected.amountDue) +
                "\nAmount Paid: " + Theme.money(selected.amountPaid) +
                "\nRemaining Balance: " + Theme.money(selected.remainingBalance()) +
                "\nDue Date: " + selected.dueDate + "\nPayment Date: " + DateUtil.fmt(selected.paymentDate) +
                "\nRent Period: " + selected.period + "\nMethod: " + selected.method +
                "\nStatus: " + selected.status(), "Payment Details", JOptionPane.INFORMATION_MESSAGE);
    }

    private void receipt() {
        if (selected == null) { msg("Select a payment to generate a receipt.", true); return; }
        Payment p = selected;
        JTextArea t = new JTextArea(18, 36);
        t.setFont(new Font("Monospaced", Font.PLAIN, 13));
        t.setEditable(false);
        t.setText(String.format(
                "================================%n     BOARDING HOUSE RECEIPT%n   BHMS - Official Receipt%n================================%n" +
                        "Receipt No : %s%nTenant     : %s%nRoom       : %s%nRent Period: %s%n--------------------------------%n" +
                        "Amount Due : %s%nAmount Paid: %s%nBalance    : %s%nPayment    : %s%nMethod     : %s%n--------------------------------%n" +
                        "Status     : %s%n     Thank you for your payment!%n================================%n",
                p.id, p.tenantName, p.roomNumber, p.period, Theme.money(p.amountDue), Theme.money(p.amountPaid),
                Theme.money(p.remainingBalance()), DateUtil.fmt(p.paymentDate), p.method, p.status()));
        t.setCaretPosition(0);
        JOptionPane.showMessageDialog(this, new JScrollPane(t), "Payment Receipt",
                JOptionPane.INFORMATION_MESSAGE);
    }

    private void msg(String m, boolean err) {
        JOptionPane.showMessageDialog(this, m, err ? "Error" : "Success",
                err ? JOptionPane.ERROR_MESSAGE : JOptionPane.INFORMATION_MESSAGE);
    }
}

// ================= DUE DATE MONITOR =================
class DueDateMonitorPanel extends JPanel implements Refreshable {
    private final JComboBox<String> filter = new JComboBox<>(
            new String[]{"All", "Due Today", "Due This Week", "Overdue", "Paid", "Unpaid"});
    private final JTable table = new JTable();

    public DueDateMonitorPanel() { setBackground(Theme.BG); refresh(); }

    @Override public void refresh() {
        removeAll();
        setLayout(new BorderLayout(14, 12));
        setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        JLabel title = new JLabel("Rent Due Date Monitoring"); title.setFont(Theme.TITLE);
        JLabel legend = new JLabel("Green = Paid    Blue = Due Soon    Orange = Due Today    Red = Overdue");
        legend.setFont(Theme.SMALL); legend.setForeground(Theme.MUTED);
        filter.addActionListener(e -> fill());
        JPanel north = new JPanel(new BorderLayout()); north.setOpaque(false);
        JPanel left = new JPanel(); left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS)); left.setOpaque(false);
        left.add(title); left.add(Box.createVerticalStrut(4)); left.add(legend);
        north.add(left, BorderLayout.WEST);
        JPanel tools = new JPanel(new FlowLayout(FlowLayout.RIGHT)); tools.setOpaque(false);
        tools.add(new JLabel("Filter:")); tools.add(filter);
        north.add(tools, BorderLayout.EAST);
        add(north, BorderLayout.NORTH);
        add(Theme.card("Tenant Rent Due Dates", new JScrollPane(table)), BorderLayout.CENTER);
        fill();
        revalidate(); repaint();
    }

    private static class Row { Tenant t; double bal; LocalDate next; long days; String st;
        Color bg, fg; }

    private List<Row> buildRows() {
        LocalDate today = LocalDate.now();
        List<Row> rows = new ArrayList<>();
        for (Tenant t : DataStore.I.tenants) {
            if ("Checked Out".equals(t.status)) continue;
            Row r = new Row(); r.t = t; r.bal = DataStore.I.tenantBalance(t);
            r.next = DataStore.I.nextDue(t);
            r.days = ChronoUnit.DAYS.between(today, r.next);
            if (r.bal <= 0) { r.st = "Paid"; r.bg = Theme.GREEN_L; r.fg = Theme.GREEN.darker(); }
            else if (r.days < 0) { r.st = "Overdue"; r.bg = Theme.RED_L; r.fg = Theme.RED; }
            else if (r.days == 0) { r.st = "Due Today"; r.bg = Theme.ORANGE_L; r.fg = Theme.ORANGE.darker(); }
            else if (r.days <= 7) { r.st = "Due Soon"; r.bg = Theme.BLUE_L; r.fg = Theme.ACCENT; }
            else { r.st = "Unpaid"; r.bg = Theme.GRAY_L; r.fg = Theme.MUTED; }
            rows.add(r);
        }
        return rows;
    }

    private void fill() {
        String f = (String) filter.getSelectedItem();
        DefaultTableModel m = new DefaultTableModel(new Object[]{"Tenant Name", "Room", "Monthly Rent",
                "Last Payment", "Next Due Date", "Remaining Days", "Outstanding Balance", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; } };
        for (Row r : buildRows()) {
            boolean show = "All".equals(f)
                    || ("Due Today".equals(f) && "Due Today".equals(r.st))
                    || ("Due This Week".equals(f) && r.days >= 0 && r.days <= 7)
                    || ("Overdue".equals(f) && "Overdue".equals(r.st))
                    || ("Paid".equals(f) && "Paid".equals(r.st))
                    || ("Unpaid".equals(f) && r.bal > 0);
            if (show) m.addRow(new Object[]{r.t.name, r.t.roomNumber, Theme.money(r.t.monthlyRent),
                    DateUtil.fmt(DataStore.I.lastPaymentDate(r.t)), r.next, r.days,
                    Theme.money(r.bal), r.st});
        }
        table.setModel(m); Theme.styleTable(table);
        table.getColumnModel().getColumn(7).setCellRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean fc, int r, int c) {
                Component comp = super.getTableCellRendererComponent(t, v, s, fc, r, c);
                setHorizontalAlignment(CENTER);
                switch (String.valueOf(v)) {
                    case "Paid": comp.setBackground(Theme.GREEN_L); comp.setForeground(Theme.GREEN.darker()); break;
                    case "Due Soon": comp.setBackground(Theme.BLUE_L); comp.setForeground(Theme.ACCENT); break;
                    case "Due Today": comp.setBackground(Theme.ORANGE_L); comp.setForeground(Theme.ORANGE.darker()); break;
                    case "Overdue": comp.setBackground(Theme.RED_L); comp.setForeground(Theme.RED); break;
                    default: comp.setBackground(Theme.GRAY_L); comp.setForeground(Theme.MUTED);
                }
                if (s) comp.setBackground(Theme.BLUE_L);
                return comp;
            }
        });
    }
}