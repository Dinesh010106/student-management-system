package sms.view.components;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;

/**
 * Applies the app's table look in one call.
 *
 * <pre>
 * JTable table = new JTable(model);
 * TableStyle.apply(table);
 * content.add(TableStyle.scroll(table));
 * </pre>
 *
 * <p>What it changes: 52px rows, striped backgrounds, a subtle row separator,
 * 44px header with muted bold captions, comfortable 16px cell padding, single
 * row selection, no grid, and a borderless scroll pane with a thin scrollbar.</p>
 */
public final class TableStyle {

    private TableStyle() {
    }

    public static void apply(JTable table) {
        table.setRowHeight(52);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setBackground(Theme.SURFACE);
        table.setForeground(Theme.TEXT);
        table.setFont(Theme.BODY);
        table.setAutoCreateRowSorter(true);          // click a header to sort
        table.putClientProperty("JTable.showCellFocusIndicator", false);
        table.setDefaultRenderer(Object.class, new RowRenderer());

        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(0, 44));
        header.setBackground(Theme.SURFACE);
        header.setForeground(Theme.TEXT_MUTED);
        header.setFont(Theme.SMALL_BOLD);
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER));
        header.setDefaultRenderer(new HeaderRenderer());
    }

    public static JScrollPane scroll(JTable table) {
        JScrollPane pane = new JScrollPane(table);
        pane.setBorder(BorderFactory.createEmptyBorder());
        pane.getViewport().setBackground(Theme.SURFACE);
        pane.setBackground(Theme.SURFACE);
        pane.getVerticalScrollBar().setUnitIncrement(18);
        return pane;
    }

    // ------------------------------------------------------------------

    /** Zebra stripes + selection tint + a hairline under each row. */
    private static final class RowRenderer extends DefaultTableCellRenderer implements TableCellRenderer {

        private boolean selected;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, false, row, column);

            this.selected = isSelected;
            setBorder(BorderFactory.createEmptyBorder(0, 16, 0, 16));
            setFont(Theme.BODY);
            setForeground(Theme.TEXT);

            if (isSelected) {
                setBackground(Theme.PRIMARY_SOFT);
            } else {
                setBackground(row % 2 == 0 ? Theme.SURFACE : Theme.ROW_ALT);
            }
            setOpaque(true);
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (!selected) {
                g.setColor(Theme.BORDER);
                g.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);
            }
        }
    }

    /** Clean header: muted bold caps, left aligned, bottom border. */
    private static final class HeaderRenderer extends DefaultTableCellRenderer {

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(
                    table, value, false, false, row, column);
            label.setFont(Theme.SMALL_BOLD);
            label.setForeground(Theme.TEXT_MUTED);
            label.setBackground(Theme.SURFACE);
            label.setBorder(BorderFactory.createEmptyBorder(0, 16, 0, 16));
            label.setHorizontalAlignment(SwingConstants.LEFT);
            label.setOpaque(true);
            return label;
        }
    }

    /**
     * Optional: render a column as a small coloured badge instead of raw text.
     * Handy for "Year 2" or a status column.
     */
    public static TableCellRenderer badgeRenderer(Color bg, Color fg, Font font) {
        return (table, value, isSelected, hasFocus, row, column) -> {
            javax.swing.JPanel wrapper = new javax.swing.JPanel(
                    new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 14, 0));
            wrapper.setOpaque(true);
            wrapper.setBackground(isSelected ? Theme.PRIMARY_SOFT
                    : (row % 2 == 0 ? Theme.SURFACE : Theme.ROW_ALT));

            JLabel badge = new JLabel(value == null ? "" : String.valueOf(value), SwingConstants.CENTER) {
                @Override
                protected void paintComponent(Graphics g) {
                    java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                    g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,
                            java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(Theme.alpha(bg, 230));
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);
                    g2.dispose();
                    super.paintComponent(g);
                }
            };
            badge.setFont(font);
            badge.setForeground(fg);
            badge.setOpaque(false);
            badge.setBorder(BorderFactory.createEmptyBorder(3, 12, 3, 12));
            wrapper.add(badge);
            return wrapper;
        };
    }
}
