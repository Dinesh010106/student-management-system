package sms.view.components;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/**
 * The dark left navigation rail: brand, menu items, database status.
 *
 * <p>Navigation state lives here. Clicking an item highlights it and notifies
 * the listener registered with {@link #setSelectionListener(IntConsumer)}; the
 * dashboard then swaps its {@code CardLayout} to the matching screen. The
 * sidebar knows nothing about those screens - it only reports a number.</p>
 */
public class Sidebar extends JPanel {

    public static final int WIDTH = 252;

    private final List<NavItem> items = new ArrayList<>();
    private IntConsumer selectionListener;
    private final JPanel navContainer;
    private final StatusBlock statusBlock;

    public Sidebar() {
        setOpaque(true);
        setBackground(Theme.SIDEBAR);
        setLayout(new BorderLayout());
        setPreferredSize(new Dimension(WIDTH, 0));

        // ---- brand -----------------------------------------------------
        JPanel brand = new JPanel(new BorderLayout(12, 0));
        brand.setOpaque(false);
        brand.setBorder(BorderFactory.createEmptyBorder(24, 22, 18, 22));

        JPanel logo = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.PRIMARY);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2.dispose();
                Icons.of(Icons.Type.GRADUATE, 22, Color.WHITE)
                        .paintIcon(this, g, (getWidth() - 22) / 2, (getHeight() - 22) / 2);
            }
        };
        logo.setOpaque(false);
        logo.setPreferredSize(new Dimension(40, 40));
        brand.add(logo, BorderLayout.WEST);

        JPanel brandText = new JPanel();
        brandText.setOpaque(false);
        brandText.setLayout(new BoxLayout(brandText, BoxLayout.Y_AXIS));
        JLabel name = Theme.label("Student MS", Theme.font(java.awt.Font.BOLD, 15f), Color.WHITE);
        JLabel tagline = Theme.label("Management System", Theme.font(java.awt.Font.PLAIN, 10.5f),
                new Color(0x64748B));
        name.setAlignmentX(Component.LEFT_ALIGNMENT);
        tagline.setAlignmentX(Component.LEFT_ALIGNMENT);
        brandText.add(Box.createVerticalGlue());
        brandText.add(name);
        brandText.add(Box.createVerticalStrut(2));
        brandText.add(tagline);
        brandText.add(Box.createVerticalGlue());
        brand.add(brandText, BorderLayout.CENTER);
        add(brand, BorderLayout.NORTH);

        // ---- navigation items -----------------------------------------
        navContainer = new JPanel();
        navContainer.setOpaque(false);
        navContainer.setLayout(new BoxLayout(navContainer, BoxLayout.Y_AXIS));
        navContainer.setBorder(BorderFactory.createEmptyBorder(6, 14, 14, 14));
        navContainer.add(sectionLabel("MAIN MENU"));
        add(navContainer, BorderLayout.CENTER);

        // ---- footer: status + version ---------------------------------
        JPanel footer = new JPanel();
        footer.setOpaque(false);
        footer.setLayout(new BoxLayout(footer, BoxLayout.Y_AXIS));
        footer.setBorder(BorderFactory.createEmptyBorder(10, 14, 18, 14));

        statusBlock = new StatusBlock();
        statusBlock.setAlignmentX(Component.LEFT_ALIGNMENT);
        footer.add(statusBlock);
        footer.add(Box.createVerticalStrut(14));

        JLabel version = Theme.label("v1.0", Theme.TINY, new Color(0x64748B));
        version.setAlignmentX(Component.CENTER_ALIGNMENT);
        footer.add(version);

        add(footer, BorderLayout.SOUTH);
    }

    // ------------------------------------------------------------------

    /** Adds a menu entry. The action runs after the item becomes active. */
    public NavItem addItem(String text, Icons.Type icon, Runnable action) {
        NavItem item = new NavItem(text, icon, action);
        items.add(item);
        navContainer.add(Box.createVerticalStrut(4));
        navContainer.add(item);
        return item;
    }

    /** Called with the index of the item the user clicked. */
    public void setSelectionListener(IntConsumer listener) {
        this.selectionListener = listener;
    }

    /** Highlights one item (without firing the action). */
    public void setActive(int index) {
        for (int i = 0; i < items.size(); i++) {
            items.get(i).setActive(i == index);
        }
    }

    public int getItemCount() {
        return items.size();
    }

    /** Updates the little "MySQL Connected" block at the bottom. */
    public void setDatabaseStatus(boolean connected, String detail) {
        statusBlock.update(connected, detail);
    }

    private JLabel sectionLabel(String text) {
        JLabel label = Theme.label(text, Theme.font(java.awt.Font.BOLD, 10f), new Color(0x64748B));
        label.setBorder(BorderFactory.createEmptyBorder(4, 10, 8, 0));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    // ------------------------------------------------------------------
    // One clickable navigation row
    // ------------------------------------------------------------------

    public final class NavItem extends JPanel {

        private final String text;
        private final Icons.Type iconType;
        private final Runnable action;
        private final JLabel iconLabel;
        private final JLabel textLabel;
        private boolean active;
        private boolean hovered;

        NavItem(String text, Icons.Type iconType, Runnable action) {
            this.text = text;
            this.iconType = iconType;
            this.action = action;

            setOpaque(false);
            setLayout(new BorderLayout(12, 0));
            setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 14));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
            setPreferredSize(new Dimension(WIDTH - 28, 46));

            iconLabel = new JLabel(Icons.of(iconType, 18, Theme.SIDEBAR_TEXT));
            textLabel = Theme.label(text, Theme.BODY_BOLD, Theme.SIDEBAR_TEXT);

            add(iconLabel, BorderLayout.WEST);
            add(textLabel, BorderLayout.CENTER);

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    repaint();
                }

                @Override
                public void mouseClicked(MouseEvent e) {
                    if (!active) {
                        setActive(true);
                        if (selectionListener != null) {
                            selectionListener.accept(items.indexOf(NavItem.this));
                        }
                    }
                    if (action != null) {
                        action.run();
                    }
                }
            });
        }

        public void setActive(boolean active) {
            this.active = active;
            Color foreground = active ? Color.WHITE : Theme.SIDEBAR_TEXT;
            iconLabel.setIcon(Icons.of(iconType, 18, foreground));
            textLabel.setForeground(foreground);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (active) {
                    g2.setColor(Theme.PRIMARY);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                } else if (hovered) {
                    g2.setColor(Theme.SIDEBAR_ITEM_HOVER);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                }
            } finally {
                g2.dispose();
            }
            super.paintComponent(g);
        }

        @Override
        public String toString() {
            return text;
        }
    }

    // ------------------------------------------------------------------
    // Database status block
    // ------------------------------------------------------------------

    private static final class StatusBlock extends JPanel {

        private final JLabel dot = new JLabel("\u25CF");
        private final JLabel title = Theme.label("Checking database...", Theme.SMALL_BOLD, Color.WHITE);
        private final JLabel detailLabel = Theme.label("", Theme.TINY, new Color(0x94A3B8));

        StatusBlock() {
            setOpaque(false);
            setLayout(new BorderLayout(8, 0));
            setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 66));

            dot.setFont(Theme.font(java.awt.Font.BOLD, 16f));
            dot.setForeground(Theme.WARNING);
            dot.setVerticalAlignment(SwingConstants.TOP);

            JPanel texts = new JPanel();
            texts.setOpaque(false);
            texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));
            title.setAlignmentX(Component.LEFT_ALIGNMENT);
            detailLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
            texts.add(title);
            texts.add(Box.createVerticalStrut(2));
            texts.add(detailLabel);

            add(dot, BorderLayout.WEST);
            add(texts, BorderLayout.CENTER);
        }

        void update(boolean connected, String detail) {
            dot.setForeground(connected ? Theme.SUCCESS : Theme.DANGER);
            title.setText(connected ? "Database connected" : "Database offline");
            detailLabel.setText(detail == null ? "" : detail);
            revalidate();
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(0x1E293B));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
            } finally {
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }
}
