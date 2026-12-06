package boardinghouse;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.Ellipse2D;

public class LoginFrame extends JFrame {
    private final JTextField user = new JTextField(18);
    private final JPasswordField pass = new JPasswordField(18);
    private final JCheckBox showPass = new JCheckBox("Show password");
    private final JLabel error = new JLabel(" ");

    public LoginFrame() {
        setTitle("BHMS | Sign in");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1180, 720);
        setMinimumSize(new Dimension(900, 620));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new GridLayout(1, 2));
        root.add(new BrandPanel());
        root.add(buildLogin());
        setContentPane(root);

        getRootPane().setDefaultButton(loginButton());
    }

    private JButton loginButton() {
        // Locate the form's primary button through the component tree.
        return findButton(getContentPane());
    }

    private JButton findButton(Container c) {
        for (Component x : c.getComponents()) {
            if (x instanceof JButton) return (JButton) x;
            if (x instanceof Container) {
                JButton b = findButton((Container) x);
                if (b != null) return b;
            }
        }
        return new JButton();
    }

    private JPanel buildLogin() {
        JPanel outer = new JPanel(new GridBagLayout());
        outer.setBackground(new Color(248, 250, 253));
        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBorder(new EmptyBorder(42, 48, 42, 48));
        form.setPreferredSize(new Dimension(420, 520));

        JLabel badge = new JLabel("SECURE ADMIN PORTAL");
        badge.setFont(new Font("Segoe UI", Font.BOLD, 11));
        badge.setForeground(Theme.ACCENT);
        badge.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel title = new JLabel("Welcome back");
        title.setFont(new Font("Segoe UI", Font.BOLD, 31));
        title.setForeground(Theme.TEXT);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel("Sign in to manage your boarding house.");
        subtitle.setFont(Theme.BODY);
        subtitle.setForeground(Theme.MUTED);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        user.setFont(Theme.BODY);
        pass.setFont(Theme.BODY);
        Theme.styleField(user);
        Theme.styleField(pass);
        user.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        pass.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));

        showPass.setFont(Theme.SMALL);
        showPass.setForeground(Theme.MUTED);
        showPass.setOpaque(false);
        showPass.setAlignmentX(Component.LEFT_ALIGNMENT);
        showPass.addActionListener(e -> pass.setEchoChar(showPass.isSelected() ? (char) 0 : '\u2022'));

        error.setFont(Theme.BODY);
        error.setForeground(Theme.RED);
        error.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton login = Theme.button("Sign in  →", Theme.ACCENT, 320);
        login.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        login.setAlignmentX(Component.LEFT_ALIGNMENT);
        login.addActionListener(e -> doLogin());

        form.add(badge);
        form.add(Box.createVerticalStrut(18));
        form.add(title);
        form.add(Box.createVerticalStrut(8));
        form.add(subtitle);
        form.add(Box.createVerticalStrut(34));
        form.add(label("Username"));
        form.add(Box.createVerticalStrut(8));
        form.add(user);
        form.add(Box.createVerticalStrut(20));
        form.add(label("Password"));
        form.add(Box.createVerticalStrut(8));
        form.add(pass);
        form.add(Box.createVerticalStrut(8));
        form.add(showPass);
        form.add(Box.createVerticalStrut(8));
        form.add(error);
        form.add(Box.createVerticalStrut(10));
        form.add(login);
        outer.add(form);
        return outer;
    }

    private JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Segoe UI", Font.BOLD, 13));
        l.setForeground(Theme.TEXT);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    private void doLogin() {
        if ("admin".equals(user.getText().trim()) &&
                "admin123".equals(new String(pass.getPassword()))) {
            new MainFrame().setVisible(true);
            dispose();
        } else {
            error.setText("Incorrect username or password. Please try again.");
            pass.setText("");
        }
    }

    private static class BrandPanel extends JPanel {

        private float animation = 0f;

        private final Timer animationTimer;

        BrandPanel() {
            setOpaque(false);
            setLayout(new GridBagLayout());

            // Smooth animation that loops forever
            animationTimer = new Timer(30, e -> {
                animation += 0.012f;

                if (animation >= 1f) {
                    animation = 0f;
                }

                repaint();
            });

            animationTimer.start();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);

            Graphics2D g2 = (Graphics2D) g.create();

            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            int width = getWidth();
            int height = getHeight();

            // Animated gradient
            float gradientShift =
                    (float) Math.sin(animation * Math.PI * 2) * 45;

            Color startColor = new Color(
                    23,
                    31,
                    57
            );

            Color endColor = new Color(
                    67,
                    56,
                    202
            );

            g2.setPaint(new GradientPaint(
                    gradientShift,
                    0,
                    startColor,
                    width + gradientShift,
                    height,
                    endColor
            ));

            g2.fillRect(0, 0, width, height);

            // Floating glow circles
            float floatY =
                    (float) Math.sin(animation * Math.PI * 2) * 35;

            float floatX =
                    (float) Math.cos(animation * Math.PI * 2) * 30;

            // Large upper circle
            g2.setColor(new Color(255, 255, 255, 18));

            g2.fill(new Ellipse2D.Double(
                    width - 260 + floatX,
                    -120 + floatY,
                    430,
                    430
            ));

            // Large lower circle
            g2.fill(new Ellipse2D.Double(
                    -170 - floatX,
                    height - 260 - floatY,
                    430,
                    430
            ));

            // Smaller floating glow
            float glowSize =
                    160 + (float) Math.sin(animation * Math.PI * 2) * 25;

            g2.setColor(new Color(180, 190, 255, 22));

            g2.fill(new Ellipse2D.Double(
                    width - 180,
                    height / 2.0 - glowSize / 2,
                    glowSize,
                    glowSize
            ));

            g2.dispose();
        }

        @Override
        public void paint(Graphics g) {
            super.paint(g);

            Graphics2D g2 = (Graphics2D) g.create();

            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            int x = 70;
            int y = 110;

            // Logo glow pulse
            float pulse =
                    (float) Math.sin(animation * Math.PI * 2);

            int glowAlpha = 25 + (int) ((pulse + 1) * 12);

            g2.setColor(new Color(
                    255,
                    255,
                    255,
                    glowAlpha
            ));

            g2.fillRoundRect(
                    x - 5,
                    y - 5,
                    86,
                    86,
                    26,
                    26
            );

            // Logo
            g2.setColor(new Color(255, 255, 255, 35));

            g2.fillRoundRect(
                    x,
                    y,
                    76,
                    76,
                    22,
                    22
            );

            g2.setColor(Color.WHITE);

            g2.setFont(new Font(
                    "Segoe UI",
                    Font.BOLD,
                    35
            ));

            g2.drawString("H", x + 23, y + 52);

            // Brand title
            g2.setFont(new Font(
                    "Segoe UI",
                    Font.BOLD,
                    32
            ));

            g2.drawString(
                    "ROOMSYNC",
                    x,
                    y + 135
            );

            // Subtitle
            g2.setFont(new Font(
                    "Segoe UI",
                    Font.PLAIN,
                    15
            ));

            g2.setColor(new Color(225, 230, 255));

            g2.drawString(
                    "A smarter way to manage your property.",
                    x,
                    y + 215
            );

            // Features
            g2.setFont(new Font(
                    "Segoe UI",
                    Font.BOLD,
                    12
            ));

            g2.setColor(new Color(205, 210, 245));
            g2.dispose();
        }
    }
}