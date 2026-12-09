package sms.view;

import sms.database.DBConnection;
import sms.model.Student;
import sms.service.Result;
import sms.service.StudentService;
import sms.view.components.CardPanel;
import sms.view.components.Icons;
import sms.view.components.RoundedButton;
import sms.view.components.Sidebar;
import sms.view.components.StatCard;
import sms.view.components.TableStyle;
import sms.view.components.Theme;
import sms.view.components.Toast;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * The application shell: dark sidebar on the left, page header on top, and a
 * {@link CardLayout} in the middle that swaps between screens.
 *
 * <p>Screens:</p>
 * <ul>
 *   <li><b>home</b> - live statistics + recent students + quick actions</li>
 *   <li><b>students</b> - searchable records table ({@link StudentList})</li>
 *   <li><b>add</b> - registration form ({@link StudentForm})</li>
 *   <li><b>about</b> - project information</li>
 * </ul>
 *
 * <p>All numbers come from {@link StudentService}; the frame never talks to the
 * DAO or to SQL directly.</p>
 */
public class Dashboard extends JFrame {

    public static final String PAGE_HOME = "home";
    public static final String PAGE_STUDENTS = "students";
    public static final String PAGE_ADD = "add";
    public static final String PAGE_ABOUT = "about";

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final StudentService service;

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cardHost = new JPanel(cardLayout);
    private final Sidebar sidebar = new Sidebar();

    private final JLabel pageTitle = Theme.label("Dashboard", Theme.H1, Theme.TEXT);
    private final JLabel pageSubtitle = Theme.label("Overview of your student records", Theme.SMALL, Theme.TEXT_MUTED);

    // Home screen widgets that need updating.
    private StatCard totalCard;
    private StatCard departmentsCard;
    private StatCard maleCard;
    private StatCard femaleCard;
    private DefaultTableModel recentModel;
    private JLabel recentCount;
    private JLabel lastUpdated;
    private JLabel dbPillText;

    // Screens that need refreshing when they become visible.
    private StudentList studentList;
    private StudentForm studentForm;

    public Dashboard(StudentService service) {
        this.service = service;

        setTitle("Student Management System");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1120, 720));
        setSize(1300, 840);
        setLocationRelativeTo(null);
        setIconImage(AppIcon.create(64));

        buildUi();
        refresh();
    }

    // ==================================================================
    // Layout
    // ==================================================================

    private void buildUi() {
        getContentPane().setBackground(Theme.BG);
        setLayout(new BorderLayout());

        add(sidebar, BorderLayout.WEST);

        JPanel main = new JPanel(new BorderLayout());
        main.setBackground(Theme.BG);
        main.add(buildTopbar(), BorderLayout.NORTH);
        main.add(buildCardHost(), BorderLayout.CENTER);
        add(main, BorderLayout.CENTER);

        wireNavigation();
    }

    private JPanel buildTopbar() {
        JPanel topbar = new JPanel(new BorderLayout());
        topbar.setOpaque(false);
        topbar.setBorder(BorderFactory.createEmptyBorder(22, 26, 18, 26));

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        pageTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        pageSubtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        titles.add(pageTitle);
        titles.add(Box.createVerticalStrut(4));
        titles.add(pageSubtitle);
        topbar.add(titles, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        actions.add(buildDbPill());

        RoundedButton refresh = new RoundedButton("", Icons.Type.REFRESH, RoundedButton.Variant.SECONDARY);
        refresh.setToolTipText("Reload all data from MySQL");
        refresh.setPreferredSize(new Dimension(40, 38));
        refresh.addActionListener(e -> {
            refresh();
            Toast.info(this, "Dashboard refreshed.");
        });
        actions.add(refresh);

        RoundedButton addStudent = new RoundedButton("Add Student", Icons.Type.ADD, RoundedButton.Variant.PRIMARY);
        addStudent.setPreferredSize(new Dimension(146, 38));
        addStudent.addActionListener(e -> showPage(PAGE_ADD));
        actions.add(addStudent);

        topbar.add(actions, BorderLayout.EAST);
        return topbar;
    }

    /** Small "MySQL" status chip in the header. */
    private JPanel buildDbPill() {
        CardPanel pill = new CardPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        pill.radius(999);
        pill.shadow(false);
        pill.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));

        JLabel dot = new JLabel("\u25CF");
        dot.setFont(Theme.font(java.awt.Font.BOLD, 9f));
        dot.setForeground(Theme.SUCCESS);

        dbPillText = Theme.label("MySQL", Theme.SMALL_BOLD, Theme.TEXT_MUTED);

        pill.add(dot);
        pill.add(dbPillText);
        return pill;
    }

    private JPanel buildCardHost() {
        cardHost.setOpaque(false);

        studentList = new StudentList(service, this::refresh);
        studentForm = new StudentForm(service);
        studentForm.setListener(message -> {
            refresh();                       // dashboard numbers change
            studentList.refresh();           // table shows the new row
            Toast.success(this, message);
        });

        cardHost.add(buildHome(), PAGE_HOME);
        cardHost.add(studentList, PAGE_STUDENTS);
        cardHost.add(studentForm, PAGE_ADD);
        cardHost.add(buildAbout(), PAGE_ABOUT);
        return cardHost;
    }

    // ==================================================================
    // HOME
    // ==================================================================

    private JPanel buildHome() {
        JPanel home = new JPanel(new BorderLayout(0, Theme.GAP));
        home.setOpaque(false);
        home.setBorder(BorderFactory.createEmptyBorder(0, 26, 22, 26));

        // --- statistic tiles ------------------------------------------
        totalCard = new StatCard("Total Students", "--", "registered in the system",
                Icons.Type.STUDENTS, Theme.PRIMARY);
        departmentsCard = new StatCard("Departments", "--", "academic departments",
                Icons.Type.BUILDING, Theme.INFO);
        maleCard = new StatCard("Male Students", "--", "of the total strength",
                Icons.Type.STUDENTS, Theme.SUCCESS);
        femaleCard = new StatCard("Female Students", "--", "of the total strength",
                Icons.Type.STUDENTS, new Color(0xDB2777));

        JPanel stats = new JPanel(new GridLayout(1, 4, Theme.GAP, 0));
        stats.setOpaque(false);
        stats.setPreferredSize(new Dimension(0, 176));
        stats.add(totalCard);
        stats.add(departmentsCard);
        stats.add(maleCard);
        stats.add(femaleCard);
        home.add(stats, BorderLayout.NORTH);

        // --- body: recent table + right rail --------------------------
        JPanel body = new JPanel(new BorderLayout(Theme.GAP, 0));
        body.setOpaque(false);
        body.add(buildRecentCard(), BorderLayout.CENTER);
        body.add(buildRightRail(), BorderLayout.EAST);
        home.add(body, BorderLayout.CENTER);

        return home;
    }

    private JPanel buildRecentCard() {
        CardPanel card = new CardPanel(new BorderLayout());

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(20, 22, 14, 18));

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        JLabel title = Theme.label("Recent Students", Theme.H3, Theme.TEXT);
        recentCount = Theme.label("", Theme.SMALL, Theme.TEXT_MUTED);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        recentCount.setAlignmentX(Component.LEFT_ALIGNMENT);
        titles.add(title);
        titles.add(Box.createVerticalStrut(3));
        titles.add(recentCount);
        header.add(titles, BorderLayout.WEST);

        RoundedButton viewAll = new RoundedButton("View all", Icons.Type.ARROW_RIGHT, RoundedButton.Variant.GHOST);
        viewAll.addActionListener(e -> showPage(PAGE_STUDENTS));
        header.add(viewAll, BorderLayout.EAST);

        card.add(header, BorderLayout.NORTH);

        recentModel = new DefaultTableModel(
                new Object[]{"ID", "Full Name", "Department", "Year", "Email"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable table = new JTable(recentModel);
        TableStyle.apply(table);
        table.getColumnModel().getColumn(0).setPreferredWidth(90);
        table.getColumnModel().getColumn(1).setPreferredWidth(200);
        table.getColumnModel().getColumn(2).setPreferredWidth(190);
        table.getColumnModel().getColumn(3).setPreferredWidth(70);
        table.getColumnModel().getColumn(4).setPreferredWidth(220);
        table.getColumnModel().getColumn(3).setCellRenderer(
                TableStyle.badgeRenderer(Theme.PRIMARY_SOFT, Theme.PRIMARY_DARK, Theme.SMALL_BOLD));

        // Double-click a row -> open the records screen (Stage 6 will select it).
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    showPage(PAGE_STUDENTS);
                }
            }
        });

        // Cap the table's preferred height: the JTable would otherwise ask for
        // room based on every row in the model, making the whole page too tall.
        JScrollPane scroll = TableStyle.scroll(table);
        scroll.setPreferredSize(new Dimension(0, 5 * 52 + 44));
        card.add(scroll, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createEmptyBorder(10, 22, 14, 22));
        lastUpdated = Theme.label("", Theme.TINY, Theme.TEXT_FAINT);
        footer.add(lastUpdated, BorderLayout.WEST);
        card.add(footer, BorderLayout.SOUTH);

        return card;
    }

    private JPanel buildRightRail() {
        JPanel rail = new JPanel();
        rail.setOpaque(false);
        rail.setLayout(new BoxLayout(rail, BoxLayout.Y_AXIS));
        rail.setPreferredSize(new Dimension(324, 0));

        // ---- quick actions -------------------------------------------
        CardPanel quick = new CardPanel();
        quick.setLayout(new BoxLayout(quick, BoxLayout.Y_AXIS));
        quick.setBorder(BorderFactory.createEmptyBorder(18, 18, 20, 18));
        quick.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel quickTitle = Theme.label("Quick Actions", Theme.H3, Theme.TEXT);
        quickTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        quick.add(quickTitle);
        quick.add(Box.createVerticalStrut(4));
        JLabel quickSub = Theme.label("Common tasks, one click away", Theme.SMALL, Theme.TEXT_MUTED);
        quickSub.setAlignmentX(Component.LEFT_ALIGNMENT);
        quick.add(quickSub);
        quick.add(Box.createVerticalStrut(16));

        quick.add(fullWidthButton(new RoundedButton("Register New Student", Icons.Type.ADD,
                RoundedButton.Variant.PRIMARY), () -> showPage(PAGE_ADD)));
        quick.add(Box.createVerticalStrut(10));
        quick.add(fullWidthButton(new RoundedButton("Browse All Students", Icons.Type.SEARCH,
                RoundedButton.Variant.SECONDARY), () -> showPage(PAGE_STUDENTS)));
        quick.add(Box.createVerticalStrut(10));
        quick.add(fullWidthButton(new RoundedButton("Refresh Data", Icons.Type.REFRESH,
                RoundedButton.Variant.SECONDARY), () -> {
            refresh();
            Toast.info(this, "Dashboard refreshed.");
        }));

        rail.add(quick);
        rail.add(Box.createVerticalStrut(Theme.GAP));
        // ---- system information --------------------------------------
        CardPanel system = new CardPanel();
        system.setLayout(new BoxLayout(system, BoxLayout.Y_AXIS));
        system.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        system.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel sysTitle = Theme.label("System", Theme.H3, Theme.TEXT);
        sysTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        system.add(sysTitle);
        system.add(Box.createVerticalStrut(14));

        system.add(StatCard.keyValue("Database", "student_management"));
        system.add(Box.createVerticalStrut(10));
        system.add(StatCard.keyValue("Storage engine", "MySQL InnoDB"));
        system.add(Box.createVerticalStrut(10));
        system.add(StatCard.keyValue("Interface", "Java Swing"));
        system.add(Box.createVerticalStrut(10));
        system.add(StatCard.keyValue("Java runtime", System.getProperty("java.version")));
        system.add(Box.createVerticalStrut(10));
        system.add(StatCard.keyValue("Architecture", "MVC + DAO"));

        rail.add(system);

        // Keep each card at its natural height so the extra space goes to the
        // glue at the bottom instead of stretching the cards.
        lockHeight(quick);
        lockHeight(system);

        rail.add(Box.createVerticalGlue());
        return rail;
    }

    /** Prevents BoxLayout from stretching a card to fill spare height. */
    private static void lockHeight(javax.swing.JComponent component) {
        component.setMaximumSize(new Dimension(Integer.MAX_VALUE, component.getPreferredSize().height));
    }

    /** Makes a button fill the card width and keeps its 38px height. */
    private JPanel fullWidthButton(RoundedButton button, Runnable onClick) {
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.addActionListener(e -> onClick.run());
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        wrapper.setAlignmentX(Component.LEFT_ALIGNMENT);
        wrapper.add(button, BorderLayout.CENTER);
        return wrapper;
    }

    // ==================================================================
    // ABOUT
    // ==================================================================

    private JPanel buildAbout() {
        JPanel page = new JPanel(new BorderLayout());
        page.setOpaque(false);
        page.setBorder(BorderFactory.createEmptyBorder(0, 26, 22, 26));

        CardPanel card = new CardPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(26, 30, 26, 30));

        card.add(leftLabel("Student Management System", Theme.H2, Theme.TEXT));
        card.add(Box.createVerticalStrut(8));
        card.add(leftLabel("A desktop application for registering, searching and managing "
                + "student records, built with Java Swing and MySQL.", Theme.BODY, Theme.TEXT_MUTED));
        card.add(Box.createVerticalStrut(22));

        card.add(leftLabel("Features", Theme.H3, Theme.TEXT));
        card.add(Box.createVerticalStrut(10));
        for (String feature : new String[]{
                "Create, read, update and delete student records",
                "Automatic ID generation with duplicate prevention",
                "Search by ID, name or email; filter by department and year",
                "Field-by-field validation with clear messages",
                "Confirmation before destructive actions",
                "Live dashboard statistics"}) {
            card.add(leftLabel("\u2022  " + feature, Theme.BODY, Theme.TEXT));
            card.add(Box.createVerticalStrut(6));
        }

        card.add(Box.createVerticalStrut(18));
        card.add(leftLabel("Technology", Theme.H3, Theme.TEXT));
        card.add(Box.createVerticalStrut(10));
        card.add(leftLabel("Java 27  ·  Swing  ·  JDBC  ·  MySQL 8  ·  DAO pattern  ·  MVC  ·  FlatLaf",
                Theme.BODY, Theme.TEXT_MUTED));

        page.add(card, BorderLayout.NORTH);
        return page;
    }

    private JLabel leftLabel(String text, java.awt.Font font, Color color) {
        JLabel label = Theme.label(text, font, color);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    // ==================================================================
    // NAVIGATION
    // ==================================================================

    private void wireNavigation() {
        sidebar.addItem("Dashboard", Icons.Type.DASHBOARD, () -> showPage(PAGE_HOME));
        sidebar.addItem("Students", Icons.Type.STUDENTS, () -> showPage(PAGE_STUDENTS));
        sidebar.addItem("Add Student", Icons.Type.ADD, () -> showPage(PAGE_ADD));
        sidebar.addItem("About", Icons.Type.INFO, () -> showPage(PAGE_ABOUT));
        sidebar.setActive(0);
    }

    /** Swaps the visible card and updates the header text. */
    private void showPage(String key) {
        cardLayout.show(cardHost, key);
        switch (key) {
            case PAGE_STUDENTS -> {
                setHeader("Student Records", "Browse, search and manage every registered student");
                sidebar.setActive(1);
                studentList.refresh();       // never show stale rows
            }
            case PAGE_ADD -> {
                setHeader("Register a Student", "Create a new record with validated information");
                sidebar.setActive(2);
                if (!studentForm.isEditMode()) {
                    studentForm.prepareForNew();  // fresh auto-generated ID
                }
                studentForm.focusFirstField();
            }
            case PAGE_ABOUT -> {
                setHeader("About", "Project information and technology stack");
                sidebar.setActive(3);
            }
            default -> {
                setHeader("Dashboard", "Overview of your student records");
                sidebar.setActive(0);
                refresh();
            }
        }
    }

    private void setHeader(String title, String subtitle) {
        pageTitle.setText(title);
        pageSubtitle.setText(subtitle);
    }

    /** Public navigation hook for other screens (e.g. "back to list" after save). */
    public void navigateTo(String pageKey) {
        showPage(pageKey);
    }

    // ==================================================================
    // DATA REFRESH
    // ==================================================================

    /**
     * Reloads every number and the recent-students table.
     * Called at startup and whenever the user clicks Refresh.
     */
    private void refresh() {
        Result<List<Student>> result = service.getAllStudents();

        if (result.isFailure()) {
            totalCard.setValue("—");
            departmentsCard.setValue("—");
            maleCard.setValue("—");
            femaleCard.setValue("—");
            recentModel.setRowCount(0);
            recentCount.setText("No data available");
            dbPillText.setText("Offline");
            sidebar.setDatabaseStatus(false, "MySQL not reachable");
            Toast.error(this, "Could not load students. Is the MySQL service running?");
            return;
        }

        List<Student> students = result.getData();
        Set<String> departments = new TreeSet<>();
        long male = 0;
        long female = 0;
        for (Student s : students) {
            if (s.getDepartment() != null && !s.getDepartment().isBlank()) {
                departments.add(s.getDepartment().trim());
            }
            switch (s.getGender()) {
                case MALE -> male++;
                case FEMALE -> female++;
                default -> { /* OTHER counted only in the total */ }
            }
        }

        totalCard.setValue(String.valueOf(students.size()));
        departmentsCard.setValue(String.valueOf(departments.size()));
        maleCard.setValue(String.valueOf(male));
        femaleCard.setValue(String.valueOf(female));

        int total = students.size();
        maleCard.setFootnote(total == 0 ? "no students yet"
                : percent(male, total) + "% of the total strength");
        femaleCard.setFootnote(total == 0 ? "no students yet"
                : percent(female, total) + "% of the total strength");
        departmentsCard.setFootnote(departments.isEmpty() ? "no departments yet" : "academic departments");

        // Recent = highest IDs first, at most six rows.
        recentModel.setRowCount(0);
        int from = Math.max(0, students.size() - 6);
        for (int i = students.size() - 1; i >= from; i--) {
            Student s = students.get(i);
            recentModel.addRow(new Object[]{
                    s.getId(),
                    s.getFullName(),
                    s.getDepartment(),
                    "Year " + s.getYearOfStudy(),
                    s.getEmail()
            });
        }
        recentCount.setText(students.isEmpty()
                ? "No students registered yet"
                : "Showing the " + recentModel.getRowCount() + " most recent of " + total);
        lastUpdated.setText("Last updated at " + LocalTime.now().format(TIME_FORMAT));
        dbPillText.setText("MySQL");
        sidebar.setDatabaseStatus(true, total + " students");
    }

    private static int percent(long part, int total) {
        return total == 0 ? 0 : (int) Math.round(part * 100.0 / total);
    }

    // ==================================================================
    // Diagnostics helper used by Main
    // ==================================================================

    /** True when MySQL answers a ping. Shown as a startup banner if false. */
    public static boolean databaseReachable() {
        return DBConnection.isAvailable();
    }

    // ==================================================================
    // Window icon, drawn at runtime (no .ico file to ship)
    // ==================================================================

    static final class AppIcon {
        private AppIcon() {
        }

        static java.awt.Image create(int size) {
            java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(
                    size, size, java.awt.image.BufferedImage.TYPE_INT_ARGB);
            java.awt.Graphics2D g = img.createGraphics();
            try {
                g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,
                        java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                g.setPaint(new java.awt.GradientPaint(0, 0, Theme.PRIMARY, size, size, Theme.PRIMARY_DARK));
                g.fillRoundRect(0, 0, size, size, size / 4, size / 4);
                Icons.of(Icons.Type.GRADUATE, (int) (size * 0.62), Color.WHITE)
                        .paintIcon(null, g, (int) (size * 0.19), (int) (size * 0.19));
            } finally {
                g.dispose();
            }
            return img;
        }
    }
}
