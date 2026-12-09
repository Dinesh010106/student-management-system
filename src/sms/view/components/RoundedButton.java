package sms.view.components;

import javax.swing.JButton;
import javax.swing.border.EmptyBorder;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * A flat, rounded button with real hover / pressed states.
 *
 * <p>Swing's default buttons look like 1998. This one paints its own rounded
 * background, keeps the standard {@link JButton} behaviour (actions, keyboard
 * focus, mnemonics), and chooses colours from a <b>variant</b> so the meaning is
 * obvious at the call site:</p>
 *
 * <pre>
 * new RoundedButton("Save",   Icons.Type.CHECK,  Variant.PRIMARY);
 * new RoundedButton("Delete", Icons.Type.DELETE, Variant.DANGER);
 * new RoundedButton("Cancel", null,              Variant.GHOST);
 * </pre>
 */
public class RoundedButton extends JButton {

    /** Semantic colour set; the caller says WHAT the button means. */
    public enum Variant { PRIMARY, SECONDARY, DANGER, SUCCESS, GHOST }

    private final Variant variant;
    private boolean hovered;
    private boolean pressed;

    public RoundedButton(String text, Variant variant) {
        this(text, null, variant);
    }

    public RoundedButton(String text, Icons.Type icon, Variant variant) {
        super(text);
        this.variant = variant;

        setFont(Theme.BUTTON);
        setFocusPainted(false);
        setBorderPainted(false);
        setContentAreaFilled(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setBorder(new EmptyBorder(9, 16, 9, 16));
        setIconTextGap(8);

        applyForeground();
        if (icon != null) {
            setIcon(Icons.of(icon, 16, getForeground()));
        }

        addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                hovered = true;
                repaint();
            }

            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                hovered = false;
                pressed = false;
                repaint();
            }

            @Override
            public void mousePressed(java.awt.event.MouseEvent e) {
                pressed = true;
                repaint();
            }

            @Override
            public void mouseReleased(java.awt.event.MouseEvent e) {
                pressed = false;
                repaint();
            }
        });
    }

    private void applyForeground() {
        switch (variant) {
            case PRIMARY, DANGER, SUCCESS -> setForeground(Color.WHITE);
            case SECONDARY -> setForeground(Theme.TEXT);
            case GHOST -> setForeground(Theme.TEXT_MUTED);
        }
    }

    private Color backgroundForState() {
        return switch (variant) {
            case PRIMARY -> pressed ? Theme.PRIMARY_DARK
                    : hovered ? Theme.mix(Theme.PRIMARY, Color.BLACK, 0.08f) : Theme.PRIMARY;
            case DANGER -> pressed ? Theme.mix(Theme.DANGER, Color.BLACK, 0.18f)
                    : hovered ? Theme.mix(Theme.DANGER, Color.BLACK, 0.08f) : Theme.DANGER;
            case SUCCESS -> pressed ? Theme.mix(Theme.SUCCESS, Color.BLACK, 0.18f)
                    : hovered ? Theme.mix(Theme.SUCCESS, Color.BLACK, 0.08f) : Theme.SUCCESS;
            case SECONDARY -> pressed ? Theme.BORDER
                    : hovered ? Theme.ROW_HOVER : Theme.SURFACE;
            case GHOST -> pressed ? Theme.BORDER
                    : hovered ? Theme.ROW_HOVER : null;   // null = transparent
        };
    }

    private Color borderForState() {
        if (variant == Variant.SECONDARY) {
            return Theme.mix(Theme.BORDER, Theme.TEXT_FAINT, hovered ? 0.35f : 0f);
        }
        return null;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int arc = Theme.RADIUS_BUTTON;
            Color bg = backgroundForState();

            if (bg != null) {
                g2.setColor(bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
            }

            Color border = borderForState();
            if (border != null) {
                g2.setColor(border);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            }

            // Keyboard focus ring - accessibility, and it looks deliberate.
            if (isFocusOwner() && isEnabled()) {
                g2.setColor(Theme.alpha(Theme.PRIMARY, 110));
                g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, arc - 2, arc - 2);
            }

            // Disabled state: fade everything.
            if (!isEnabled()) {
                g2.setColor(Theme.alpha(Theme.BG, 150));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
            }

        } finally {
            g2.dispose();
        }

        // Let BasicButtonUI paint the icon and text (and the press offset).
        super.paintComponent(g);
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension d = super.getPreferredSize();
        FontMetrics fm = getFontMetrics(getFont());
        // Guarantee a comfortable minimum even for short labels like "OK".
        d.width = Math.max(d.width, fm.stringWidth(getText()) + 40);
        d.height = Math.max(d.height, 36);
        return d;
    }

    /** Convenience: fixed width buttons in forms and toolbars. */
    public RoundedButton withWidth(int width) {
        setPreferredSize(new Dimension(width, getPreferredSize().height));
        return this;
    }
}
