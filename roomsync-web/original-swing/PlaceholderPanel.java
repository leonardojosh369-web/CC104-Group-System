package boardinghouse;

import javax.swing.*;
import java.awt.*;

class PlaceholderPanel extends JPanel {

    PlaceholderPanel(String title) {
        setOpaque(true);
        setBackground(Theme.BG);
        setLayout(new GridBagLayout());
        JLabel l = new JLabel(title + " panel — build it like DashboardPanel");
        l.setFont(Theme.H2);
        l.setForeground(Theme.MUTED);
        add(l);
    }
}
