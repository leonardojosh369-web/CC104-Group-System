package boardinghouse;

import javax.swing.*;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import java.awt.*;

/*
 * Combined (tabbed) panels for the 8-item sidebar.
 *
 * Sidebar structure:
 *   Overview   -> DashboardPanel            (separate)
 *   Tenants    -> TenantPanel               (separate)
 *   Rooms      -> RoomPanel                 (separate)
 *   Occupancy  -> OccupancyPanel            (tabs: Rentals | Check-In | Check-Out)
 *   Finance    -> FinancePanel              (tabs: Payments | Due Dates)
 *   Schedule   -> SchedulePanel             (tabs: Calendar | Queue)
 *   Records    -> RecordsPanel              (tabs: Rental History | Activity Log)
 *   Reports    -> ReportsPanel              (separate)
 */

/**
 * Base for the combined panels: a top-tabbed pane whose inner panels are
 * Refreshable. The visible tab is refreshed whenever the combined panel is
 * shown by MainFrame and whenever the user switches tabs, so the data is
 * always current.
 */
class Tabs extends JTabbedPane implements Refreshable {

    Tabs(String[] titles, JComponent[] pages) {
        super(JTabbedPane.TOP, JTabbedPane.SCROLL_TAB_LAYOUT);
        setOpaque(true);               // required for clean slide transitions
        setBackground(Theme.BG);       // matches TransitionPane's background
        setFont(Theme.H2);
        setFocusable(false);
        for (int i = 0; i < titles.length && i < pages.length; i++) {
            addTab(titles[i], pages[i]);
        }
        addChangeListener(new ChangeListener() {
            @Override public void stateChanged(ChangeEvent e) { refresh(); }
        });
    }

    /** Refreshes only the tab the user is looking at. */
    @Override public void refresh() {
        Component c = getSelectedComponent();
        if (c instanceof Refreshable) ((Refreshable) c).refresh();
    }
}

// ================= OCCUPANCY (Rentals + Check-In + Check-Out) =================
class OccupancyPanel extends Tabs {
    OccupancyPanel() {
        super(new String[]{"Rentals", "Check-In", "Check-Out"},
                new JComponent[]{new RentalPanel(), new CheckInPanel(), new CheckOutPanel()});
    }
}

// ================= FINANCE (Payments + Due Dates) =================
class FinancePanel extends Tabs {
    FinancePanel() {
        super(new String[]{"Payments", "Due Dates"},
                new JComponent[]{new PaymentPanel(), new DueDateMonitorPanel()});
    }
}

// ================= SCHEDULE (Calendar + Queue) =================
class SchedulePanel extends Tabs {
    SchedulePanel() {
        super(new String[]{"Calendar", "Queue"},
                new JComponent[]{new CalendarPanel(), new QueuePanel()});
    }
}

// ================= RECORDS (Rental History + Activity Log) =================
class RecordsPanel extends Tabs {
    RecordsPanel() {
        super(new String[]{"Rental History", "Activity Log"},
                new JComponent[]{new HistoryPanel(), new ActivityLogPanel()});
    }
}