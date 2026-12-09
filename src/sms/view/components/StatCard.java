package sms.view.components;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * One dashboard metric tile: icon bubble + big number + caption + footnote.
 *
 * <p>Used four times on the home screen (total students, departments, male,
 * female). Values are pushed in with {@link #setValue(String)} so the tile
 * never needs to know where the number came from.</p>
 */
public class StatCard extends CardPanel {

    private final JLabel valueLabel;
    private final JLabel footnoteLabel;
    private final IconBubble bubble;

    public StatCard(String title, String value, String footnote, Icons.Type icon, Color accent) {
        super();
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(Theme.pad(18, 20, 16, 20));

        bubble = new IconBubble(icon, accent, 42);
        bubble.setAlignmentX(LEFT_ALIGNMENT);

        valueLabel = Theme.label(value, Theme.METRIC, Theme.TEXT);
        valueLabel.setAlignmentX(LEFT_ALIGNMENT);

        JLabel titleLabel = Theme.label(title, Theme.SMALL_BOLD, Theme.TEXT_MUTED);
        titleLabel.setAlignmentX(LEFT_ALIGNMENT);

        footnoteLabel = Theme.label(footnote, Theme.TINY, Theme.TEXT_FAINT);
        footnoteLabel.setAlignmentX(LEFT_ALIGNMENT);

        add(bubble);
        add(Box.createVerticalStrut(14));
        add(valueLabel);
        add(Box.createVerticalStrut(2));
        add(titleLabel);
        add(Box.createVerticalStrut(6));
        add(footnoteLabel);
    }

    public void setValue(String value) {
        valueLabel.setText(value);
    }

    public void setFootnote(String text) {
        footnoteLabel.setText(text);
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension d = super.getPreferredSize();
        d.width = Math.max(d.width, 190);
        d.height = Math.max(d.height, 158);
        return d;
    }

    /** Rounded tinted square with a vector icon inside. */
    private static final class IconBubble extends JComponent {

        private final Icons.Type icon;
        private final Color accent;
        private final int size;

        IconBubble(Icons.Type icon, Color accent, int size) {
            this.icon = icon;
            this.accent = accent;
            this.size = size;
            setOpaque(false);
            setMinimumSize(new Dimension(size, size));
            setMaximumSize(new Dimension(size, size));
            setPreferredSize(new Dimension(size, size));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.alpha(accent, 26));
                g2.fillRoundRect(0, 0, size, size, 13, 13);
            } finally {
                g2.dispose();
            }
            Icons.of(icon, 21, accent).paintIcon(this, g, (size - 21) / 2, (size - 21) / 2);
        }
    }

    /** Small helper to place a label + value pair inside cards. */
    public static JPanel keyValue(String key, String value) {
        JPanel row = new JPanel();
        row.setOpaque(false);
        row.setLayout(new BoxLayout(row, BoxLayout.X_AXIS));
        row.add(Theme.label(key, Theme.SMALL, Theme.TEXT_MUTED));
        row.add(Box.createHorizontalGlue());
        row.add(Theme.label(value, Theme.SMALL_BOLD, Theme.TEXT));
        return row;
    }
}
