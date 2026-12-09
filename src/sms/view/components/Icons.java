package sms.view.components;

import javax.swing.Icon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Hand-drawn vector icons - no image files, no external icon packs.
 *
 * <p>Each icon is drawn on a virtual 24x24 grid and scaled to whatever size the
 * caller asks for, so it stays crisp at every DPI. Because they are painted with
 * the current {@link Color}, the same icon works on a white card and on the dark
 * sidebar without needing two versions.</p>
 *
 * <pre>
 * label.setIcon(Icons.of(Icons.Type.STUDENTS, 18, Theme.PRIMARY));
 * </pre>
 */
public final class Icons {

    private Icons() {
    }

    /** Every icon the application uses. */
    public enum Type {
        DASHBOARD, STUDENTS, ADD, EDIT, DELETE, SEARCH, REFRESH, EXPORT,
        INFO, CLOSE, CHECK, WARNING, DATABASE, CALENDAR, BUILDING,
        GRADUATE, ARROW_RIGHT, MENU
    }

    /**
     * @param type  which shape to draw
     * @param size  width and height in pixels
     * @param color stroke colour
     */
    public static Icon of(Type type, int size, Color color) {
        return new VectorIcon(type, size, color);
    }

    // ------------------------------------------------------------------

    private static final class VectorIcon implements Icon {

        private final Type type;
        private final int size;
        private final Color color;

        VectorIcon(Type type, int size, Color color) {
            this.type = type;
            this.size = size;
            this.color = color;
        }

        @Override
        public int getIconWidth() {
            return size;
        }

        @Override
        public int getIconHeight() {
            return size;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
                g2.translate(x, y);
                double scale = size / 24.0;
                g2.scale(scale, scale);
                g2.setColor(color);
                g2.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                draw(g2);
            } finally {
                g2.dispose();
            }
        }

        private void draw(Graphics2D g) {
            switch (type) {
                case DASHBOARD -> {
                    g.draw(new RoundRectangle2D.Double(3, 3, 8, 8, 2.5, 2.5));
                    g.draw(new RoundRectangle2D.Double(13, 3, 8, 8, 2.5, 2.5));
                    g.draw(new RoundRectangle2D.Double(3, 13, 8, 8, 2.5, 2.5));
                    g.draw(new RoundRectangle2D.Double(13, 13, 8, 8, 2.5, 2.5));
                }
                case STUDENTS -> {
                    // front person
                    g.draw(new Ellipse2D.Double(5.5, 4.5, 6.6, 6.6));
                    g.draw(new Arc2D.Double(2.8, 12.8, 12, 10, 0, 180, Arc2D.OPEN));
                    // back person, slightly smaller
                    g.draw(new Ellipse2D.Double(14.6, 6.6, 5.2, 5.2));
                    g.draw(new Arc2D.Double(13.4, 13.6, 9, 8, 10, 150, Arc2D.OPEN));
                }
                case ADD -> {
                    g.draw(new java.awt.geom.Line2D.Double(12, 5, 12, 19));
                    g.draw(new java.awt.geom.Line2D.Double(5, 12, 19, 12));
                }
                case EDIT -> {
                    Path2D pencil = new Path2D.Double();
                    pencil.moveTo(4, 20);
                    pencil.lineTo(4.9, 16.2);
                    pencil.lineTo(15.9, 5.2);
                    pencil.lineTo(19, 8.3);
                    pencil.lineTo(8, 19.3);
                    pencil.closePath();
                    g.draw(pencil);
                    g.draw(new java.awt.geom.Line2D.Double(14.2, 6.9, 17.3, 10));
                }
                case DELETE -> {
                    g.draw(new java.awt.geom.Line2D.Double(3.5, 6.5, 20.5, 6.5));
                    Path2D handle = new Path2D.Double();
                    handle.moveTo(9, 6.5);
                    handle.lineTo(9, 4.2);
                    handle.lineTo(15, 4.2);
                    handle.lineTo(15, 6.5);
                    g.draw(handle);
                    Path2D body = new Path2D.Double();
                    body.moveTo(5.6, 6.5);
                    body.lineTo(6.8, 19.2);
                    body.curveTo(6.9, 20.2, 7.7, 21, 8.7, 21);
                    body.lineTo(15.3, 21);
                    body.curveTo(16.3, 21, 17.1, 20.2, 17.2, 19.2);
                    body.lineTo(18.4, 6.5);
                    g.draw(body);
                    g.draw(new java.awt.geom.Line2D.Double(10, 10, 10.3, 17.5));
                    g.draw(new java.awt.geom.Line2D.Double(14, 10, 13.7, 17.5));
                }
                case SEARCH -> {
                    g.draw(new Ellipse2D.Double(4, 4, 12.5, 12.5));
                    g.draw(new java.awt.geom.Line2D.Double(15.4, 15.4, 20, 20));
                }
                case REFRESH -> {
                    g.draw(new Arc2D.Double(4, 4, 16, 16, 60, 265, Arc2D.OPEN));
                    Path2D head = new Path2D.Double();
                    head.moveTo(14.2, 3.4);
                    head.lineTo(19.6, 4.8);
                    head.lineTo(17.6, 9.8);
                    g.draw(head);
                }
                case EXPORT -> {
                    Path2D tray = new Path2D.Double();
                    tray.moveTo(4, 14);
                    tray.lineTo(4, 19);
                    tray.curveTo(4, 20.1, 4.9, 21, 6, 21);
                    tray.lineTo(18, 21);
                    tray.curveTo(19.1, 21, 20, 20.1, 20, 19);
                    tray.lineTo(20, 14);
                    g.draw(tray);
                    g.draw(new java.awt.geom.Line2D.Double(12, 15.5, 12, 3.5));
                    Path2D arrow = new Path2D.Double();
                    arrow.moveTo(7.5, 8);
                    arrow.lineTo(12, 3.5);
                    arrow.lineTo(16.5, 8);
                    g.draw(arrow);
                }
                case INFO -> {
                    g.draw(new Ellipse2D.Double(3.5, 3.5, 17, 17));
                    g.fill(new Ellipse2D.Double(11.1, 7.2, 1.9, 1.9));
                    g.draw(new java.awt.geom.Line2D.Double(12, 11.2, 12, 16.8));
                }
                case CLOSE -> {
                    g.draw(new java.awt.geom.Line2D.Double(6, 6, 18, 18));
                    g.draw(new java.awt.geom.Line2D.Double(18, 6, 6, 18));
                }
                case CHECK -> {
                    Path2D tick = new Path2D.Double();
                    tick.moveTo(5, 12.5);
                    tick.lineTo(10, 17.5);
                    tick.lineTo(19.5, 6.5);
                    g.draw(tick);
                }
                case WARNING -> {
                    Path2D tri = new Path2D.Double();
                    tri.moveTo(12, 3.5);
                    tri.lineTo(21.5, 20);
                    tri.lineTo(2.5, 20);
                    tri.closePath();
                    g.draw(tri);
                    g.draw(new java.awt.geom.Line2D.Double(12, 9.5, 12, 14));
                    g.fill(new Ellipse2D.Double(11.15, 16.2, 1.7, 1.7));
                }
                case DATABASE -> {
                    g.draw(new Ellipse2D.Double(4.5, 3, 15, 5));
                    g.draw(new java.awt.geom.Line2D.Double(4.5, 5.5, 4.5, 18.5));
                    g.draw(new java.awt.geom.Line2D.Double(19.5, 5.5, 19.5, 18.5));
                    g.draw(new Arc2D.Double(4.5, 16, 15, 5, 180, 180, Arc2D.OPEN));
                    g.draw(new Arc2D.Double(4.5, 10.3, 15, 5, 180, 180, Arc2D.OPEN));
                }
                case CALENDAR -> {
                    g.draw(new RoundRectangle2D.Double(3.5, 5, 17, 15.5, 3, 3));
                    g.draw(new java.awt.geom.Line2D.Double(3.5, 9.6, 20.5, 9.6));
                    g.draw(new java.awt.geom.Line2D.Double(8, 2.8, 8, 6.6));
                    g.draw(new java.awt.geom.Line2D.Double(16, 2.8, 16, 6.6));
                    g.fill(new Ellipse2D.Double(7.2, 12.4, 1.7, 1.7));
                    g.fill(new Ellipse2D.Double(11.2, 12.4, 1.7, 1.7));
                    g.fill(new Ellipse2D.Double(15.2, 12.4, 1.7, 1.7));
                }
                case BUILDING -> {
                    g.draw(new RoundRectangle2D.Double(4, 3.5, 11, 17.5, 1.5, 1.5));
                    g.draw(new java.awt.geom.Line2D.Double(15, 9, 20, 9));
                    g.draw(new java.awt.geom.Line2D.Double(20, 9, 20, 21));
                    g.draw(new java.awt.geom.Line2D.Double(4, 21, 20, 21));
                    for (int row = 0; row < 3; row++) {
                        for (int col = 0; col < 2; col++) {
                            g.fill(new RoundRectangle2D.Double(6.6 + col * 4.2, 6.4 + row * 4.6, 2.4, 2.4, 0.6, 0.6));
                        }
                    }
                }
                case GRADUATE -> {
                    Path2D cap = new Path2D.Double();
                    cap.moveTo(2.5, 9);
                    cap.lineTo(12, 4.5);
                    cap.lineTo(21.5, 9);
                    cap.lineTo(12, 13.5);
                    cap.closePath();
                    g.draw(cap);
                    Path2D base = new Path2D.Double();
                    base.moveTo(6.5, 10.6);
                    base.lineTo(6.5, 15);
                    base.curveTo(8, 17.4, 16, 17.4, 17.5, 15);
                    base.lineTo(17.5, 10.6);
                    g.draw(base);
                }
                case ARROW_RIGHT -> {
                    g.draw(new java.awt.geom.Line2D.Double(4.5, 12, 19, 12));
                    Path2D head = new Path2D.Double();
                    head.moveTo(13, 6);
                    head.lineTo(19, 12);
                    head.lineTo(13, 18);
                    g.draw(head);
                }
                case MENU -> {
                    g.draw(new java.awt.geom.Line2D.Double(4, 7, 20, 7));
                    g.draw(new java.awt.geom.Line2D.Double(4, 12, 20, 12));
                    g.draw(new java.awt.geom.Line2D.Double(4, 17, 20, 17));
                }
            }
        }
    }
}
