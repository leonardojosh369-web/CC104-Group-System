package boardinghouse;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class MainFrame extends JFrame {

    private final NavRail nav;
    private final TransitionPane content = new TransitionPane();
    private final JLabel pageTitle = new JLabel();
    private final List<JComponent> pages = new ArrayList<JComponent>();
    private final List<String> titles = new ArrayList<String>();

    public MainFrame() {
        super("Boarding House Management");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1360, 820);
        setMinimumSize(new Dimension(1080, 680));
        setLocationRelativeTo(null);

        nav = new NavRail(new java.util.function.IntConsumer() {
            @Override public void accept(int value) { showPage(value); }
        });

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BG);
        root.add(nav, BorderLayout.WEST);
        root.add(buildCenter(), BorderLayout.CENTER);
        setContentPane(root);

        // Sidebar: exactly 8 panels (4 separate + 4 combined with inner tabs).
        register("\uD83C\uDFE0", "Overview", new DashboardPanel());
        register("\uD83D\uDC64", "Tenants", new TenantPanel());
        register("\uD83C\uDFDB", "Rooms", new RoomPanel());
        register("\uD83E\uDE8F", "Occupancy", new OccupancyPanel());   // Rentals | Check-In | Check-Out
        register("\uD83D\uDCB0", "Finance", new FinancePanel());       // Payments | Due Dates
        register("\uD83D\uDCC5", "Schedule", new SchedulePanel());     // Calendar | Queue
        register("\uD83D\uDDC2", "Records", new RecordsPanel());       // Rental History | Activity Log
        register("\uD83D\uDCC8", "Reports", new ReportsPanel());

        nav.select(0);
    }

    private JComponent buildCenter() {
        JPanel center = new JPanel(new BorderLayout());
        center.setBackground(Theme.BG);

        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(22, 28, 14, 28));

        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        JLabel eyebrow = new JLabel("PROPERTY MANAGEMENT  /  WORKSPACE");
        eyebrow.setFont(new Font("Segoe UI", Font.BOLD, 10));
        eyebrow.setForeground(Theme.ACCENT);
        pageTitle.setFont(new Font("Segoe UI", Font.BOLD, 27));
        pageTitle.setForeground(Theme.TEXT);
        heading.add(eyebrow);
        heading.add(Box.createVerticalStrut(4));
        heading.add(pageTitle);
        header.add(heading, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 8));
        right.setOpaque(false);
        JLabel date = new JLabel(LocalDate.now().format(DateTimeFormatter.ofPattern("EEE, MMM d, yyyy")));
        date.setFont(Theme.BODY);
        date.setForeground(Theme.MUTED);
        date.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.LINE),
                BorderFactory.createEmptyBorder(8, 14, 8, 14)));
        JLabel admin = new JLabel("●  ADMIN");
        admin.setFont(new Font("Segoe UI", Font.BOLD, 11));
        admin.setForeground(new Color(67, 120, 92));
        admin.setOpaque(true);
        admin.setBackground(new Color(229, 245, 236));
        admin.setBorder(BorderFactory.createEmptyBorder(9, 12, 9, 12));
        right.add(date);
        right.add(admin);
        header.add(right, BorderLayout.EAST);
        center.add(header, BorderLayout.NORTH);

        center.add(content, BorderLayout.CENTER);
        return center;
    }

    private void register(String icon, String title, JComponent page) {
        page.setBorder(BorderFactory.createEmptyBorder(4, 24, 24, 24));
        pages.add(page);
        titles.add(title);
        nav.addNavItem(icon, title);
    }

    private void showPage(int index) {
        if (index < 0 || index >= pages.size()) return;
        pageTitle.setText(titles.get(index));
        content.showPage(pages.get(index), index);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override public void run() { new MainFrame().setVisible(true); }
        });
    }
}