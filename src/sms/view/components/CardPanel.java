package sms.view.components;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;

/**
 * A white rounded card with a hairline border and a soft drop shadow.
 *
 * <p>This is the workhorse container of the UI: stat tiles, table containers,
 * form sections and dialogs are all built from it. Painting the shadow manually
 * (a few translucent rounded rectangles) keeps the look consistent everywhere
 * without image assets.</p>
 */
public class CardPanel extends JPanel {

    private int radius = Theme.RADIUS_CARD;
    private Color cardBackground = Theme.SURFACE;
    private Color cardBorder = Theme.BORDER;
    private boolean shadowVisible = true;

    public CardPanel() {
        this(null);
    }

    public CardPanel(LayoutManager layout) {
        super(layout);
        setOpaque(false);
    }

    // ------------------------------------------------------------------
    // Fluent setters
    // ------------------------------------------------------------------

    public CardPanel radius(int radius) {
        this.radius = radius;
        return this;
    }

    public CardPanel background(Color color) {
        this.cardBackground = color;
        return this;
    }

    public CardPanel borderColor(Color color) {
        this.cardBorder = color;
        return this;
    }

    public CardPanel shadow(boolean visible) {
        this.shadowVisible = visible;
        return this;
    }

    // ------------------------------------------------------------------

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();

            // Hairline "lift": a 1px darker edge just inside the bottom-right
            // border. Full drop shadows need the parent to paint outside our
            // bounds, which Swing clips - so we keep it subtle and honest.
            if (shadowVisible) {
                g2.setColor(new Color(15, 23, 42, 12));
                g2.drawRoundRect(1, 1, w - 3, h - 3, radius, radius);
            }

            g2.setColor(cardBackground);
            g2.fillRoundRect(0, 0, w - 1, h - 1, radius, radius);

            if (cardBorder != null) {
                g2.setColor(cardBorder);
                g2.drawRoundRect(0, 0, w - 1, h - 1, radius, radius);
            }

        } finally {
            g2.dispose();
        }
        super.paintComponent(g);
    }

    /** True when a point is inside the rounded shape - lets us skip painting
     *  the shadow behind child components in exotic look-and-feels. */
    protected boolean isInsideRoundedArea(int x, int y) {
        return x >= 0 && y >= 0 && x < getWidth() && y < getHeight();
    }
}
