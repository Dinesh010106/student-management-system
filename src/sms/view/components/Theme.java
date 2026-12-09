package sms.view.components;

import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.UIManager;
import javax.swing.border.Border;
import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * ONE place for every colour, font and spacing value in the application.
 *
 * <p>Design systems are not decoration - they are consistency. If the primary
 * button is #4F46E5 here, it is #4F46E5 on every screen. Change this file and
 * the whole application re-themes.</p>
 *
 * <p>The base look-and-feel is <b>FlatLaf</b> (Apache 2.0), which replaces the
 * dated Metal/Windows look with modern flat rendering, proper HiDPI support and
 * smooth rounded corners. Everything above it (cards, stat tiles, buttons,
 * toasts) is our own code in this package.</p>
 */
public final class Theme {

    private Theme() {
    }

    // ------------------------------------------------------------------
    // COLOUR PALETTE  (a Slate + Indigo scheme - calm, professional)
    // ------------------------------------------------------------------

    /** App background behind the cards. */
    public static final Color BG          = new Color(0xF1F5F9);
    /** Card / table / input surface. */
    public static final Color SURFACE     = new Color(0xFFFFFF);
    /** Sidebar background. */
    public static final Color SIDEBAR     = new Color(0x0F172A);
    public static final Color SIDEBAR_ITEM_HOVER = new Color(0x1E293B);
    public static final Color SIDEBAR_TEXT = new Color(0xCBD5E1);

    public static final Color PRIMARY      = new Color(0x4F46E5);
    public static final Color PRIMARY_DARK = new Color(0x4338CA);
    public static final Color PRIMARY_SOFT = new Color(0xEEF2FF);

    public static final Color SUCCESS      = new Color(0x16A34A);
    public static final Color SUCCESS_SOFT = new Color(0xDCFCE7);
    public static final Color DANGER       = new Color(0xDC2626);
    public static final Color DANGER_SOFT  = new Color(0xFEE2E2);
    public static final Color WARNING      = new Color(0xD97706);
    public static final Color WARNING_SOFT = new Color(0xFEF3C7);
    public static final Color INFO         = new Color(0x0891B2);
    public static final Color INFO_SOFT    = new Color(0xCFFAFE);

    public static final Color TEXT         = new Color(0x0F172A);
    public static final Color TEXT_MUTED   = new Color(0x64748B);
    public static final Color TEXT_FAINT   = new Color(0x94A3B8);
    public static final Color BORDER       = new Color(0xE2E8F0);
    public static final Color ROW_ALT      = new Color(0xF8FAFC);
    public static final Color ROW_HOVER    = new Color(0xF1F5F9);

    // ------------------------------------------------------------------
    // TYPOGRAPHY
    // ------------------------------------------------------------------

    /** Segoe UI on Windows, San Francisco on macOS, Ubuntu on Linux. */
    private static final String FONT_FAMILY = pickFontFamily();

    public static final Font H1       = font(Font.BOLD, 26f);
    public static final Font H2       = font(Font.BOLD, 19f);
    public static final Font H3       = font(Font.BOLD, 15f);
    public static final Font BODY     = font(Font.PLAIN, 13.5f);
    public static final Font BODY_BOLD= font(Font.BOLD, 13.5f);
    public static final Font SMALL    = font(Font.PLAIN, 12f);
    public static final Font SMALL_BOLD = font(Font.BOLD, 12f);
    public static final Font TINY     = font(Font.PLAIN, 11f);
    public static final Font METRIC   = font(Font.BOLD, 30f);
    public static final Font BUTTON   = font(Font.BOLD, 13.5f);

    /** Derives a font from the chosen family. */
    public static Font font(int style, float size) {
        return new Font(FONT_FAMILY, style, Math.round(size)).deriveFont(size);
    }

    // ------------------------------------------------------------------
    // SPACING / RADII
    // ------------------------------------------------------------------

    public static final int RADIUS_CARD   = 16;
    public static final int RADIUS_BUTTON = 10;
    public static final int GAP           = 18;

    public static Border pad(int all) {
        return BorderFactory.createEmptyBorder(all, all, all, all);
    }

    public static Border pad(int top, int left, int bottom, int right) {
        return BorderFactory.createEmptyBorder(top, left, bottom, right);
    }

    // ------------------------------------------------------------------
    // GLOBAL INSTALLATION - called once from Main before any window exists
    // ------------------------------------------------------------------

    /**
     * Installs FlatLaf and overrides its defaults with our palette.
     * Must run before the first Swing component is created.
     */
    public static void install() {
        // Smoother text everywhere.
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");

        FlatLightLaf.setup();

        UIManager.put("defaultFont", BODY);

        // Rounded corners for the components we do not paint ourselves.
        UIManager.put("Component.arc", RADIUS_BUTTON);
        UIManager.put("Button.arc", RADIUS_BUTTON);
        UIManager.put("TextComponent.arc", RADIUS_BUTTON);
        UIManager.put("ProgressBar.arc", RADIUS_BUTTON);
        UIManager.put("CheckBox.arc", 6);

        // Softer focus rings than FlatLaf's default blue.
        UIManager.put("Component.focusWidth", 1);
        UIManager.put("Component.innerFocusWidth", 1);
        UIManager.put("Component.focusedBorderColor", PRIMARY);
        UIManager.put("Component.borderColor", BORDER);
        UIManager.put("Component.focusColor", PRIMARY_SOFT);

        UIManager.put("Panel.background", BG);
        UIManager.put("Label.foreground", TEXT);

        // Tables: no grid lines, taller rows, clean headers.
        UIManager.put("Table.showHorizontalLines", false);
        UIManager.put("Table.showVerticalLines", false);
        UIManager.put("Table.intercellSpacing", new java.awt.Dimension(0, 0));
        UIManager.put("Table.selectionBackground", PRIMARY_SOFT);
        UIManager.put("Table.selectionForeground", TEXT);
        UIManager.put("Table.gridColor", BORDER);
        UIManager.put("TableHeader.background", SURFACE);
        UIManager.put("TableHeader.separatorColor", BORDER);
        UIManager.put("TableHeader.bottomSeparatorColor", BORDER);

        // Scrollbars: thin and rounded.
        UIManager.put("ScrollBar.width", 10);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.thumbInsets", new java.awt.Insets(2, 2, 2, 2));
        UIManager.put("ScrollBar.track", SURFACE);

        // Dialogs and option panes inherit the same font.
        UIManager.put("OptionPane.messageFont", BODY);
        UIManager.put("OptionPane.buttonFont", BUTTON);
        UIManager.put("TextField.margin", new java.awt.Insets(8, 10, 8, 10));
        UIManager.put("ComboBox.padding", new java.awt.Insets(6, 10, 6, 8));
        UIManager.put("Spinner.padding", new java.awt.Insets(6, 8, 6, 8));
    }

    // ------------------------------------------------------------------
    // Small factory helpers used by the screens
    // ------------------------------------------------------------------

    /** A label with our typography, no extra code at the call site. */
    public static JLabel label(String text, Font font, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(font);
        l.setForeground(color);
        return l;
    }

    /** Transparent container - handy for rows of components. */
    public static JPanel row(int gap) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, gap, 0));
        return p;
    }

    public static JPanel column(int gap) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new javax.swing.BoxLayout(p, javax.swing.BoxLayout.Y_AXIS));
        p.putClientProperty("sms.gap", gap);
        return p;
    }

    /** Blends two colours; used for hover/pressed states. */
    public static Color mix(Color a, Color b, float ratio) {
        float r = Math.max(0f, Math.min(1f, ratio));
        return new Color(
                Math.round(a.getRed() + (b.getRed() - a.getRed()) * r),
                Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * r),
                Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * r));
    }

    /** Same colour with a different alpha (for shadows and tints). */
    public static Color alpha(Color c, int a) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), a);
    }

    // ------------------------------------------------------------------

    private static String pickFontFamily() {
        Set<String> available = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String candidate : new String[]{"Segoe UI", "SF Pro Text", "Helvetica Neue",
                "Ubuntu", "DejaVu Sans", "Dialog"}) {
            if (available.contains(candidate)) {
                return candidate;
            }
        }
        return "Dialog";
    }
}
