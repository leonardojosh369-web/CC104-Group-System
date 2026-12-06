package boardinghouse;

/*
 * Tenants module (BHMS).
 * Redesigned to follow the supplied modern purple-and-white dashboard reference.
 * Tenant CRUD, sorting, searching, selection and DataStore integration are preserved.
 */

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableColumn;
import java.awt.*;
import java.time.LocalDate;

class TenantPanel extends JPanel implements Refreshable {
    private static final Color PAGE = new Color(244, 245, 255);
    private static final Color PURPLE = new Color(91, 67, 226);
    private static final Color PURPLE_DARK = new Color(68, 54, 190);
    private static final Color NAVY = new Color(34, 35, 75);
    private static final Color TEXT = new Color(36, 39, 61);
    private static final Color MUTED_TEXT = new Color(111, 116, 143);
    private static final Color LINE = new Color(229, 231, 242);

    private final JTextField fSearch = new JTextField(16);
    private final JComboBox<String> sortBox = new JComboBox<>(
            new String[]{"Default", "Name (Bubble Sort)", "ID (Selection Sort)"});
    private final JTextField fName = new JTextField(), fContact = new JTextField(),
            fEmail = new JTextField(), fEmergency = new JTextField(), fAddress = new JTextField(),
            fRoom = new JTextField(), fRent = new JTextField(), fMoveIn = new JTextField(),
            fCheckout = new JTextField(), fDueDay = new JTextField("1");
    private final JComboBox<String> gender = new JComboBox<>(new String[]{"Male", "Female", "Other"});
    private final JComboBox<String> status = new JComboBox<>(
            new String[]{"Active", "Reserved", "Checked Out", "Overdue"});
    private final JTable table = new JTable();
    private JLabel countLabel;
    private Tenant selected;

    public TenantPanel() {
        setBackground(PAGE);
        sortBox.addActionListener(e -> refreshTable());
        fSearch.addActionListener(e -> searchTenants());
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && table.getSelectedRow() >= 0) {
                String id = String.valueOf(table.getValueAt(table.getSelectedRow(), 0));
                selected = DataStore.I.binaryFindTenant(id);
                if (selected != null) loadForm(selected);
            }
        });
        refresh();
    }

    @Override public void refresh() {
        removeAll();
        setLayout(new BorderLayout(16, 18));
        setBorder(new EmptyBorder(22, 24, 22, 24));
        add(buildHeader(), BorderLayout.NORTH);

        JPanel content = new JPanel(new BorderLayout(16, 0));
        content.setOpaque(false);
        JComponent formCard = buildFormCard();
        formCard.setMinimumSize(new Dimension(315, 0));
        content.add(formCard, BorderLayout.WEST);
        content.add(buildRecordsCard(), BorderLayout.CENTER);
        add(content, BorderLayout.CENTER);
        refreshTable();
        revalidate();
        repaint();
    }

    private JComponent buildHeader() {
        JPanel outer = new JPanel(new BorderLayout(12, 14));
        outer.setOpaque(false);

        JPanel titleBlock = new JPanel();
        titleBlock.setOpaque(false);
        titleBlock.setLayout(new BoxLayout(titleBlock, BoxLayout.Y_AXIS));
        JLabel breadcrumb = new JLabel("⌂   Property Management   /   Workspace");
        breadcrumb.setFont(new Font("SansSerif", Font.PLAIN, 12));
        breadcrumb.setForeground(new Color(103, 96, 165));
        JLabel title = new JLabel("●  Tenants");
        title.setFont(new Font("SansSerif", Font.BOLD, 30));
        title.setForeground(TEXT);
        JLabel subtitle = new JLabel("Manage your tenants and their information.");
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 13));
        subtitle.setForeground(MUTED_TEXT);
        titleBlock.add(breadcrumb);
        titleBlock.add(Box.createVerticalStrut(10));
        titleBlock.add(title);
        titleBlock.add(Box.createVerticalStrut(2));
        titleBlock.add(subtitle);

        JPanel tools = new JPanel(new FlowLayout(FlowLayout.RIGHT, 9, 0));
        tools.setOpaque(false);
        styleTextField(fSearch);
        fSearch.setPreferredSize(new Dimension(230, 39));
        fSearch.setToolTipText("Search by name, contact, ID or room");
        fSearch.putClientProperty("JTextField.placeholderText", "⌕  Search tenants...");
        JButton search = button("Search", PURPLE, Color.WHITE);
        search.addActionListener(e -> searchTenants());
        JLabel sortLabel = new JLabel("Sort by:");
        sortLabel.setForeground(TEXT);
        sortLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        styleCombo(sortBox);
        sortBox.setPreferredSize(new Dimension(170, 39));
        JButton view = button("◉  View Details", PURPLE, Color.WHITE);
        view.addActionListener(e -> viewTenant());
        tools.add(fSearch);
        tools.add(search);
        tools.add(sortLabel);
        tools.add(sortBox);
        tools.add(view);

        outer.add(titleBlock, BorderLayout.WEST);
        outer.add(tools, BorderLayout.SOUTH);
        return outer;
    }

    private JComponent buildFormCard() {
        JPanel card = cardPanel();
        card.setLayout(new BorderLayout(0, 12));
        card.setPreferredSize(new Dimension(340, 0));
        card.setMinimumSize(new Dimension(315, 0));

        JPanel banner = new GradientPanel();
        banner.setLayout(new FlowLayout(FlowLayout.LEFT, 13, 14));
        banner.setBorder(new EmptyBorder(0, 5, 0, 5));
        JLabel plus = new JLabel("＋");
        plus.setOpaque(true);
        plus.setBackground(Color.WHITE);
        plus.setForeground(PURPLE);
        plus.setFont(new Font("SansSerif", Font.BOLD, 23));
        plus.setHorizontalAlignment(SwingConstants.CENTER);
        plus.setPreferredSize(new Dimension(34, 34));
        JLabel addTitle = new JLabel("Add Tenant");
        addTitle.setForeground(Color.WHITE);
        addTitle.setFont(new Font("SansSerif", Font.BOLD, 17));
        banner.add(plus);
        banner.add(addTitle);
        card.add(banner, BorderLayout.NORTH);

        String[] labels = {"Full Name", "Contact Number", "Email", "Gender", "Emergency Contact",
                "Address", "Room Number", "Monthly Rent", "Move-in Date (yyyy-mm-dd)",
                "Expected Checkout (yyyy-mm-dd)", "Rent Due Day (1-31)", "Status"};
        JComponent[] fields = {fName, fContact, fEmail, gender, fEmergency, fAddress,
                fRoom, fRent, fMoveIn, fCheckout, fDueDay, status};
        JPanel formFields = new JPanel(new GridLayout(labels.length, 1, 0, 7));
        formFields.setOpaque(false);
        // A fixed preferred content height guarantees that the scroll pane can
        // scroll through every field even when the application window is short.
        formFields.setPreferredSize(new Dimension(285, labels.length * 55));
        for (int i = 0; i < labels.length; i++) {
            JPanel fieldBlock = new JPanel(new BorderLayout(0, 4));
            fieldBlock.setOpaque(false);
            fieldBlock.setPreferredSize(new Dimension(285, 55));
            JLabel label = new JLabel(labels[i]);
            label.setFont(new Font("SansSerif", Font.BOLD, 11));
            label.setForeground(TEXT);
            styleInput(fields[i]);
            fieldBlock.add(label, BorderLayout.NORTH);
            fieldBlock.add(fields[i], BorderLayout.CENTER);
            formFields.add(fieldBlock);
        }
        JPanel formWrap = new JPanel(new BorderLayout());
        formWrap.setOpaque(false);
        formWrap.setBorder(new EmptyBorder(0, 17, 0, 17));
        formWrap.add(formFields, BorderLayout.NORTH);

        // Keep all 12 tenant fields accessible on shorter screens.
        JScrollPane formScroll = new JScrollPane(formWrap,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        formScroll.setBorder(BorderFactory.createEmptyBorder());
        formScroll.setOpaque(false);
        formScroll.setMinimumSize(new Dimension(0, 120));
        formScroll.setWheelScrollingEnabled(true);
        formScroll.getViewport().setScrollMode(JViewport.BLIT_SCROLL_MODE);
        formScroll.getViewport().setOpaque(false);
        formScroll.getVerticalScrollBar().setUnitIncrement(18);
        card.add(formScroll, BorderLayout.CENTER);

        JPanel actions = new JPanel(new GridLayout(2, 2, 8, 8));
        actions.setOpaque(false);
        actions.setBorder(new EmptyBorder(4, 17, 8, 17));
        JButton add = button("＋  Add Tenant", PURPLE, Color.WHITE);
        JButton update = button("✎  Update", new Color(245, 158, 45), Color.WHITE);
        JButton delete = button("▤  Delete", new Color(218, 83, 119), Color.WHITE);
        JButton clear = button("↺  Clear Fields", new Color(139, 151, 177), Color.WHITE);
        add.addActionListener(e -> addTenant());
        update.addActionListener(e -> updateTenant());
        delete.addActionListener(e -> deleteTenant());
        clear.addActionListener(e -> clearForm());
        actions.add(add); actions.add(update); actions.add(delete); actions.add(clear);
        card.add(actions, BorderLayout.SOUTH);
        return card;
    }

    private JComponent buildRecordsCard() {
        JPanel card = cardPanel();
        card.setLayout(new BorderLayout(0, 12));
        JPanel heading = new JPanel(new BorderLayout());
        heading.setOpaque(false);
        JPanel headingText = new JPanel();
        headingText.setOpaque(false);
        headingText.setLayout(new BoxLayout(headingText, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("◈  Tenant Records");
        title.setFont(new Font("SansSerif", Font.BOLD, 18));
        title.setForeground(TEXT);
        JLabel subtitle = new JLabel("List of all registered tenants.");
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 12));
        subtitle.setForeground(MUTED_TEXT);
        headingText.add(title);
        headingText.add(Box.createVerticalStrut(3));
        headingText.add(subtitle);
        heading.add(headingText, BorderLayout.WEST);
        heading.setBorder(new EmptyBorder(2, 2, 4, 2));
        card.add(heading, BorderLayout.NORTH);

        table.setFont(new Font("SansSerif", Font.PLAIN, 12));
        table.setForeground(TEXT);
        table.setBackground(Color.WHITE);
        table.setSelectionBackground(new Color(235, 232, 255));
        table.setSelectionForeground(TEXT);
        table.setRowHeight(43);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(new Color(238, 239, 246));
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setFillsViewportHeight(true);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        table.setFillsViewportHeight(true);
        JScrollPane scroll = new JScrollPane(table,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scroll.setBorder(BorderFactory.createLineBorder(LINE));
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.getHorizontalScrollBar().setUnitIncrement(18);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        card.add(scroll, BorderLayout.CENTER);

        countLabel = new JLabel("Showing 0 tenants");
        countLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        countLabel.setForeground(MUTED_TEXT);
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.setBorder(new EmptyBorder(7, 2, 0, 2));
        footer.add(countLabel, BorderLayout.WEST);
        card.add(footer, BorderLayout.SOUTH);
        return card;
    }

    private JPanel cardPanel() {
        JPanel p = new JPanel();
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(232, 233, 245)),
                new EmptyBorder(15, 15, 15, 15)));
        return p;
    }

    private void styleInput(JComponent c) {
        c.setFont(new Font("SansSerif", Font.PLAIN, 12));
        c.setForeground(TEXT);
        c.setBackground(Color.WHITE);
        c.setEnabled(true);
        if (c instanceof JTextField) {
            ((JTextField) c).setEditable(true);
            ((JTextField) c).setFocusable(true);
        }
        c.setPreferredSize(new Dimension(100, 36));
        c.setMinimumSize(new Dimension(70, 36));
        c.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(222, 224, 238)),
                new EmptyBorder(5, 9, 5, 9)));
    }

    private void styleTextField(JTextField field) {
        field.setFont(new Font("SansSerif", Font.PLAIN, 12));
        field.setForeground(TEXT);
        field.setBackground(Color.WHITE);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(222, 224, 238)),
                new EmptyBorder(7, 12, 7, 12)));
    }

    private void styleCombo(JComboBox<?> combo) {
        combo.setFont(new Font("SansSerif", Font.PLAIN, 12));
        combo.setBackground(Color.WHITE);
        combo.setForeground(TEXT);
        combo.setBorder(BorderFactory.createLineBorder(new Color(222, 224, 238)));
    }

    private JButton button(String text, Color background, Color foreground) {
        JButton b = new JButton(text);
        b.setFont(new Font("SansSerif", Font.BOLD, 12));
        b.setForeground(foreground);
        b.setBackground(background);
        b.setFocusPainted(false);
        b.setBorder(new EmptyBorder(10, 12, 10, 12));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    private void searchTenants() {
        refreshTable(DataStore.I.searchTenants(fSearch.getText()));
    }

    private void refreshTable() {
        refreshTable(DataStore.I.tenants);
    }

    private java.util.List<Tenant> applySort(java.util.List<Tenant> base) {
        String s = (String) sortBox.getSelectedItem();
        if ("Name (Bubble Sort)".equals(s)) return DataStore.I.tenantsSortedByName();
        if ("ID (Selection Sort)".equals(s)) return DataStore.I.tenantsSortedById();
        return base;
    }

    private void refreshTable(java.util.List<Tenant> base) {
        java.util.List<Tenant> list = applySort(base);
        DefaultTableModel model = new DefaultTableModel(new Object[]{"ID", "NAME", "CONTACT", "EMAIL",
                "ROOM", "MONTHLY RENT", "MOVE-IN", "EXPECTED CHECKOUT", "DUE DAY", "STATUS"}, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        for (Tenant t : list) {
            model.addRow(new Object[]{t.id, t.name, t.contact, t.email == null || t.email.isEmpty() ? "-" : t.email,
                    t.roomNumber, Theme.money(t.monthlyRent), DateUtil.fmt(t.moveIn),
                    DateUtil.fmt(t.expectedCheckout), t.rentDueDay, t.status});
        }
        table.setModel(model);
        styleTable();
        if (countLabel != null) countLabel.setText("ⓘ  Showing " + list.size() + " tenant" + (list.size() == 1 ? "" : "s"));
    }

    private void styleTable() {
        table.setRowHeight(44);
        table.setFont(new Font("SansSerif", Font.PLAIN, 12));
        table.setForeground(TEXT);
        table.setBackground(Color.WHITE);
        table.setSelectionBackground(new Color(237, 234, 255));
        table.setSelectionForeground(TEXT);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(new Color(239, 240, 247));
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setFillsViewportHeight(true);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);

        JTableHeader header = table.getTableHeader();
        header.setFont(new Font("SansSerif", Font.BOLD, 11));
        header.setBackground(new Color(241, 240, 251));
        header.setForeground(new Color(70, 68, 108));
        header.setPreferredSize(new Dimension(0, 42));
        header.setReorderingAllowed(false);
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, LINE));

        // Explicit widths keep dates, rent and tenant contact details readable.
        int[] widths = {78, 150, 125, 165, 72, 115, 105, 145, 72, 105};
        for (int i = 0; i < table.getColumnCount(); i++) {
            TableColumn column = table.getColumnModel().getColumn(i);
            column.setPreferredWidth(widths[Math.min(i, widths.length - 1)]);
            column.setCellRenderer(new BodyRenderer(i));
        }
        if (table.getColumnCount() > 9) {
            table.getColumnModel().getColumn(9).setCellRenderer(new StatusRenderer());
        }
    }

    private static class BodyRenderer extends DefaultTableCellRenderer {
        private final int column;

        BodyRenderer(int column) {
            this.column = column;
            setBorder(new EmptyBorder(0, 10, 0, 10));
        }

        @Override public Component getTableCellRendererComponent(JTable table, Object value,
                                                                 boolean isSelected, boolean hasFocus, int row, int viewColumn) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(
                    table, value, isSelected, hasFocus, row, viewColumn);
            label.setOpaque(true);
            label.setFont(new Font("SansSerif", column == 0 ? Font.BOLD : Font.PLAIN, 12));
            label.setHorizontalAlignment(column == 0 || column == 4 || column == 8
                    ? SwingConstants.CENTER : SwingConstants.LEFT);
            if (isSelected) {
                label.setBackground(new Color(237, 234, 255));
                label.setForeground(TEXT);
            } else {
                label.setBackground(row % 2 == 0 ? Color.WHITE : new Color(250, 250, 254));
                label.setForeground(column == 0 ? PURPLE : TEXT);
            }
            return label;
        }
    }

    private void loadForm(Tenant t) {
        fName.setText(t.name); fContact.setText(t.contact); fEmail.setText(t.email);
        gender.setSelectedItem(t.gender); fEmergency.setText(t.emergency); fAddress.setText(t.address);
        fRoom.setText(t.roomNumber.equals("-") ? "" : t.roomNumber);
        fRent.setText(String.valueOf((int) t.monthlyRent));
        fMoveIn.setText(DateUtil.fmt(t.moveIn)); fCheckout.setText(DateUtil.fmt(t.expectedCheckout));
        fDueDay.setText(String.valueOf(t.rentDueDay)); status.setSelectedItem(t.status);
    }

    private void clearForm() {
        selected = null; fName.setText(""); fContact.setText(""); fEmail.setText("");
        fEmergency.setText(""); fAddress.setText(""); fRoom.setText(""); fRent.setText("");
        fMoveIn.setText(""); fCheckout.setText(""); fDueDay.setText("1");
        status.setSelectedIndex(0); table.clearSelection();
    }

    private String validateForm() {
        if (fName.getText().trim().isEmpty()) return "Full Name is required.";
        if (fContact.getText().trim().isEmpty()) return "Contact Number is required.";
        try { if (Double.parseDouble(fRent.getText().trim()) < 0) return "Monthly Rent cannot be negative."; }
        catch (NumberFormatException ex) { return "Monthly Rent must be a number."; }
        int dd;
        try { dd = Integer.parseInt(fDueDay.getText().trim());
            if (dd < 1 || dd > 31) return "Rent Due Day must be between 1 and 31."; }
        catch (NumberFormatException ex) { return "Rent Due Day must be a number (1-31)."; }
        if (!fMoveIn.getText().trim().isEmpty())
            try { LocalDate.parse(fMoveIn.getText().trim()); }
            catch (Exception ex) { return "Move-in Date must be yyyy-mm-dd."; }
        if (!fCheckout.getText().trim().isEmpty())
            try { LocalDate.parse(fCheckout.getText().trim()); }
            catch (Exception ex) { return "Checkout Date must be yyyy-mm-dd or empty."; }
        return null;
    }

    private void addTenant() {
        String err = validateForm();
        if (err != null) { error(err); return; }
        Tenant t = new Tenant(DataStore.I.nextTenantId(), fName.getText().trim(), fContact.getText().trim(),
                (String) gender.getSelectedItem(), fRoom.getText().trim().isEmpty() ? "-" : fRoom.getText().trim(),
                Double.parseDouble(fRent.getText().trim()),
                fMoveIn.getText().trim().isEmpty() ? null : LocalDate.parse(fMoveIn.getText().trim()),
                fCheckout.getText().trim().isEmpty() ? null : LocalDate.parse(fCheckout.getText().trim()),
                Integer.parseInt(fDueDay.getText().trim()), (String) status.getSelectedItem());
        t.email = fEmail.getText().trim(); t.emergency = fEmergency.getText().trim(); t.address = fAddress.getText().trim();
        DataStore.I.tenants.add(t);
        DataStore.I.log("Added new tenant " + t.name + " (" + t.id + ")");
        success("Tenant " + t.name + " added successfully (" + t.id + ")");
        clearForm(); refresh();
    }

    private void updateTenant() {
        if (selected == null) { error("Select a tenant from the table first."); return; }
        String err = validateForm();
        if (err != null) { error(err); return; }
        selected.name = fName.getText().trim(); selected.contact = fContact.getText().trim();
        selected.email = fEmail.getText().trim(); selected.gender = (String) gender.getSelectedItem();
        selected.emergency = fEmergency.getText().trim(); selected.address = fAddress.getText().trim();
        selected.roomNumber = fRoom.getText().trim().isEmpty() ? "-" : fRoom.getText().trim();
        selected.monthlyRent = Double.parseDouble(fRent.getText().trim());
        selected.moveIn = fMoveIn.getText().trim().isEmpty() ? null : LocalDate.parse(fMoveIn.getText().trim());
        selected.expectedCheckout = fCheckout.getText().trim().isEmpty() ? null : LocalDate.parse(fCheckout.getText().trim());
        selected.rentDueDay = Integer.parseInt(fDueDay.getText().trim());
        selected.status = (String) status.getSelectedItem();
        DataStore.I.log("Updated tenant information for " + selected.name);
        success("Tenant updated successfully."); refresh();
    }

    private void deleteTenant() {
        if (selected == null) { error("Select a tenant from the table first."); return; }
        if (JOptionPane.showConfirmDialog(this, "Delete tenant " + selected.name + "?", "Confirm Delete",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            DataStore.I.tenants.remove(selected);
            DataStore.I.log("Deleted tenant record " + selected.id + " (" + selected.name + ")");
            success("Tenant deleted."); clearForm(); refresh();
        }
    }

    private void viewTenant() {
        if (selected == null) { error("Select a tenant from the table first."); return; }
        JOptionPane.showMessageDialog(this,
                "Tenant ID: " + selected.id + "\nFull Name: " + selected.name +
                        "\nContact: " + selected.contact + "\nEmail: " + selected.email +
                        "\nGender: " + selected.gender + "\nEmergency Contact: " + selected.emergency +
                        "\nAddress: " + selected.address + "\nRoom Number: " + selected.roomNumber +
                        "\nMonthly Rent: " + Theme.money(selected.monthlyRent) +
                        "\nMove-in: " + DateUtil.fmt(selected.moveIn) +
                        "\nExpected Checkout: " + DateUtil.fmt(selected.expectedCheckout) +
                        "\nRent Due Day: " + selected.rentDueDay + "\nStatus: " + selected.status +
                        "\nOutstanding Balance: " + Theme.money(DataStore.I.tenantBalance(selected)),
                "Tenant Details", JOptionPane.INFORMATION_MESSAGE);
    }

    private void error(String message) {
        JOptionPane.showMessageDialog(this, message, "Input Error", JOptionPane.ERROR_MESSAGE);
    }

    private void success(String message) {
        JOptionPane.showMessageDialog(this, message, "Success", JOptionPane.INFORMATION_MESSAGE);
    }

    private static class StatusRenderer extends DefaultTableCellRenderer {
        @Override public Component getTableCellRendererComponent(JTable table, Object value,
                                                                 boolean isSelected, boolean hasFocus, int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            label.setHorizontalAlignment(SwingConstants.CENTER);
            label.setFont(new Font("SansSerif", Font.BOLD, 11));
            label.setOpaque(true);
            label.setBorder(new EmptyBorder(4, 6, 4, 6));
            String s = value == null ? "" : value.toString();
            if (isSelected) {
                label.setForeground(new Color(73, 70, 180));
                label.setBackground(new Color(237, 234, 255));
            } else if ("Active".equalsIgnoreCase(s)) {
                label.setForeground(new Color(17, 128, 91)); label.setBackground(new Color(224, 246, 237));
            } else if ("Overdue".equalsIgnoreCase(s)) {
                label.setForeground(new Color(170, 45, 68)); label.setBackground(new Color(253, 230, 235));
            } else if ("Reserved".equalsIgnoreCase(s)) {
                label.setForeground(new Color(73, 70, 180)); label.setBackground(new Color(235, 234, 255));
            } else {
                label.setForeground(new Color(65, 73, 99)); label.setBackground(new Color(239, 241, 247));
            }
            return label;
        }
    }

    private static class GradientPanel extends JPanel {
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setPaint(new GradientPaint(0, 0, PURPLE_DARK, getWidth(), getHeight(), new Color(153, 139, 255)));
            g2.fillRoundRect(0, 0, getWidth(), getHeight() + 12, 18, 18);
            g2.dispose();
            super.paintChildren(g);
        }
    }
}
