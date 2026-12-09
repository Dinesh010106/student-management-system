package sms.view.components;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JPanel;
import javax.swing.JRootPane;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

/**
 * Non-blocking notification banner that slides up from the bottom-right corner.
 *
 * <p>Replacements for {@code JOptionPane.showMessageDialog} when the news is
 * routine: "Student added", "3 students found", "Saved". Modal popups interrupt
 * the user and require an extra click; a toast confirms the action and gets out
 * of the way. Reserve modal dialogs for things that need a decision
 * (confirmations, validation errors that stop a save).</p>
 *
 * <pre>
 * Toast.success(this, "Student STU0006 added successfully.");
 * Toast.error(this, "Phone number must be exactly 10 digits.");
 * </pre>
 */
public final class Toast {

    public enum Kind { SUCCESS, ERROR, WARNING, INFO }

    private static final String TOAST_KEY = "sms.toast";
    private static final int MARGIN = 22;
    private static final int MAX_WIDTH = 520;
    private static final int VISIBLE_MS = 3200;
    private static final int SLIDE_MS = 18;
    private static final int SLIDE_STEPS = 10;

    private Toast() {
    }

    public static void success(Component parent, String message) {
        show(parent, message, Kind.SUCCESS);
    }

    public static void error(Component parent, String message) {
        show(parent, message, Kind.ERROR);
    }

    public static void warning(Component parent, String message) {
        show(parent, message, Kind.WARNING);
    }

    public static void info(Component parent, String message) {
        show(parent, message, Kind.INFO);
    }

    // ------------------------------------------------------------------

    private static void show(Component parent, String message, Kind kind) {
        if (message == null || message.isBlank()) {
            return;
        }
        JRootPane root = parent instanceof JRootPane rp ? rp : SwingUtilities.getRootPane(parent);
        if (root == null) {
            return;
        }
        JLayeredPane layer = root.getLayeredPane();

        // Only one toast at a time - remove any previous banner.
        for (Component c : layer.getComponents()) {
            if (c instanceof JComponent jc && Boolean.TRUE.equals(jc.getClientProperty(TOAST_KEY))) {
                layer.remove(c);
            }
        }

        Banner banner = new Banner(message, kind);
        Dimension size = banner.getPreferredSize();
        int x = Math.max(MARGIN, layer.getWidth() - size.width - MARGIN);
        int targetY = Math.max(MARGIN, layer.getHeight() - size.height - MARGIN);
        int startY = targetY + 26;

        banner.setBounds(x, startY, size.width, size.height);
        banner.putClientProperty(TOAST_KEY, Boolean.TRUE);
        layer.add(banner, JLayeredPane.POPUP_LAYER);
        layer.repaint();

        // Slide up with easing, hold, then slide down and dispose.
        final int[] step = {0};
        Timer slideIn = new Timer(SLIDE_MS, null);
        slideIn.addActionListener(e -> {
            step[0]++;
            double progress = Math.min(1.0, step[0] / (double) SLIDE_STEPS);
            double eased = 1 - Math.pow(1 - progress, 3);      // ease-out cubic
            int y = (int) (startY + (targetY - startY) * eased);
            banner.setLocation(x, y);
            if (progress >= 1.0) {
                slideIn.stop();
                new Timer(VISIBLE_MS, ev -> slideOut(layer, banner, x, targetY)).start();
            }
        });
        slideIn.setInitialDelay(0);
        slideIn.start();
    }

    private static void slideOut(JLayeredPane layer, Banner banner, int x, int startY) {
        final int[] step = {0};
        Timer slide = new Timer(SLIDE_MS, null);
        slide.addActionListener(e -> {
            step[0]++;
            double progress = Math.min(1.0, step[0] / (double) SLIDE_STEPS);
            int y = (int) (startY + 24 * progress);
            banner.setLocation(x, y);
            banner.setAlpha(1f - (float) progress);
            if (progress >= 1.0) {
                slide.stop();
                layer.remove(banner);
                layer.repaint();
            }
        });
        slide.setInitialDelay(0);
        slide.start();
    }

    // ------------------------------------------------------------------

    /** The visual banner itself. */
    private static final class Banner extends JPanel {

        private final Kind kind;
        private float alpha = 1f;

        Banner(String message, Kind kind) {
            this.kind = kind;
            setLayout(new BorderLayout(12, 0));
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 18));

            Color accent = accentFor(kind);

            JLabel icon = new JLabel(Icons.of(iconFor(kind), 20, accent));
            icon.setVerticalAlignment(JLabel.TOP);
            add(icon, BorderLayout.WEST);

            JLabel text = new JLabel("<html><body style='width:290px'>" + escape(message) + "</body></html>");
            text.setFont(Theme.BODY);
            text.setForeground(Theme.TEXT);
            add(text, BorderLayout.CENTER);

            // Size the banner from its wrapped content (height included).
            Dimension labelSize = text.getPreferredSize();
            int width = Math.min(MAX_WIDTH, Math.max(260, labelSize.width + 82));
            int height = Math.max(56, labelSize.height + 30);
            setPreferredSize(new Dimension(width, height));
        }

        void setAlpha(float alpha) {
            this.alpha = Math.max(0f, Math.min(1f, alpha));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, alpha));

                int w = getWidth();
                int h = getHeight();

                // shadow
                g2.setColor(new Color(15, 23, 42, 30));
                g2.fill(new RoundRectangle2D.Double(1, 3, w - 2, h - 3, 14, 14));

                // body
                g2.setColor(Theme.SURFACE);
                g2.fill(new RoundRectangle2D.Double(0, 0, w - 1, h - 2, 14, 14));

                // coloured accent strip on the left
                Color accent = accentFor(kind);
                g2.setColor(accent);
                g2.fill(new RoundRectangle2D.Double(0, 0, 5, h - 2, 14, 14));
                g2.fillRect(3, 4, 3, h - 10);

                g2.setColor(Theme.BORDER);
                g2.draw(new RoundRectangle2D.Double(0, 0, w - 1, h - 2, 14, 14));
            } finally {
                g2.dispose();
            }
            super.paintComponent(g);
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension d = super.getPreferredSize();
            d.width = Math.min(MAX_WIDTH, Math.max(260, d.width));
            return d;
        }

        private static Color accentFor(Kind kind) {
            return switch (kind) {
                case SUCCESS -> Theme.SUCCESS;
                case ERROR -> Theme.DANGER;
                case WARNING -> Theme.WARNING;
                case INFO -> Theme.INFO;
            };
        }

        private static Icons.Type iconFor(Kind kind) {
            return switch (kind) {
                case SUCCESS -> Icons.Type.CHECK;
                case ERROR -> Icons.Type.WARNING;
                case WARNING -> Icons.Type.WARNING;
                case INFO -> Icons.Type.INFO;
            };
        }

        private static String escape(String s) {
            return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                    .replace("\n", "<br>");
        }
    }
}
