package sms.view;

import sms.model.Student;
import sms.service.Result;
import sms.service.StudentService;
import sms.view.components.CardPanel;
import sms.view.components.Icons;
import sms.view.components.RoundedButton;
import sms.view.components.TableStyle;
import sms.view.components.Theme;
import sms.view.components.Toast;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * STUDENT RECORDS screen: search, filter, sort, edit, delete and export.
 *
 * <p>The table is never edited directly - all changes go through the service
 * and then the table is reloaded from the database. That keeps one source of
 * truth: if a save fails, the screen still shows reality.</p>
 */
public class StudentList extends JPanel {

    private static final String CARD_TABLE = "table";
    private static final String CARD_EMPTY = "empty";

    private final StudentService service;
    private final Runnable onDataChanged;

    private final JTextField searchField = new JTextField();
    private final JComboBox<String> departmentFilter = new JComboBox<>();
    private final JComboBox<String> yearFilter = new JComboBox<>(
            new String[]{"All Years", "1", "2", "3", "4", "5"});

    private final DefaultTableModel model;
    private final JTable table;
    private final JLabel countLabel = Theme.label("", Theme.SMALL, Theme.TEXT_MUTED);
    private final JLabel emptyTitle = Theme.label("", Theme.H2, Theme.TEXT);
    private final JLabel emptyHint = Theme.label("", Theme.BODY, Theme.TEXT_MUTED);

    private final RoundedButton editButton;
    private final RoundedButton deleteButton;

    private final CardLayout tableCards = new CardLayout();
    private final JPanel tableArea = new JPanel(tableCards);

    private final Timer debounce;

    /** Students currently displayed, in model order. */
    private List<Student> visibleStudents = new ArrayList<>();

    public StudentList(StudentService service, Runnable onDataChanged) {
        this.service = service;
        this.onDataChanged = onDataChanged;

        setOpaque(false);
        setLayout(new BorderLayout(0, Theme.GAP));
        setBorder(BorderFactory.createEmptyBorder(0, 26, 22, 26));

        model = new DefaultTableModel(
                new Object[]{"ID", "Full Name", "Department", "Year", "Email", "Phone"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;   // all writes go through the form + service
            }
        };
        table = new JTable(model);
        TableStyle.apply(table);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        editButton = new RoundedButton("Edit", Icons.Type.EDIT, RoundedButton.Variant.SECONDARY);
        deleteButton = new RoundedButton("Delete", Icons.Type.DELETE, RoundedButton.Variant.DANGER);

        debounce = new Timer(300, e -> refresh());
        debounce.setRepeats(false);

        add(buildFilterBar(), BorderLayout.NORTH);
        add(buildTableCard(), BorderLayout.CENTER);

        wireTable();
        loadDepartments();
        refresh();
    }

    // ==================================================================
    // Layout
    // ==================================================================

    private JPanel buildFilterBar() {
        CardPanel bar = new CardPanel(new BorderLayout(12, 0));
        bar.setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 18));

        searchField.setPreferredSize(new Dimension(280, 38));
        searchField.putClientProperty("JTextField.placeholderText", "Search by ID, name or email...");
        searchField.putClientProperty("JTextField.leadingIcon", Icons.of(Icons.Type.SEARCH, 16, Theme.TEXT_FAINT));
        searchField.putClientProperty("JTextField.showClearButton", true);
        searchField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                debounce.restart();
            }

            @Override
            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                debounce.restart();
            }

            @Override
            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                debounce.restart();
            }
        });
        // Enter searches immediately.
        searchField.addActionListener(e -> {
            debounce.stop();
            refresh();
        });

        JPanel searchWrapper = new JPanel(new BorderLayout());
        searchWrapper.setOpaque(false);
        searchWrapper.add(searchField, BorderLayout.CENTER);

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filters.setOpaque(false);
        departmentFilter.setPreferredSize(new Dimension(190, 38));
        yearFilter.setPreferredSize(new Dimension(120, 38));
        departmentFilter.addActionListener(e -> refresh());
        yearFilter.addActionListener(e -> refresh());

        RoundedButton clear = new RoundedButton("Clear", Icons.Type.CLOSE, RoundedButton.Variant.GHOST);
        clear.addActionListener(e -> clearFilters());

        filters.add(departmentFilter);
        filters.add(yearFilter);
        filters.add(clear);

        bar.add(searchWrapper, BorderLayout.CENTER);
        bar.add(filters, BorderLayout.EAST);
        return bar;
    }

    private JPanel buildTableCard() {
        CardPanel card = new CardPanel(new BorderLayout());

        // ---- header --------------------------------------------------
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(18, 22, 12, 16));

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        JLabel title = Theme.label("All Students", Theme.H3, Theme.TEXT);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        countLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        titles.add(title);
        titles.add(Box.createVerticalStrut(3));
        titles.add(countLabel);
        header.add(titles, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);

        RoundedButton exportButton = new RoundedButton("Export CSV", Icons.Type.EXPORT,
                RoundedButton.Variant.SECONDARY);
        exportButton.addActionListener(e -> exportCsv());

        RoundedButton refreshButton = new RoundedButton("", Icons.Type.REFRESH,
                RoundedButton.Variant.SECONDARY);
        refreshButton.setPreferredSize(new Dimension(40, 36));
        refreshButton.setToolTipText("Reload from MySQL");
        refreshButton.addActionListener(e -> {
            refresh();
            Toast.info(this, "Student list refreshed.");
        });

        editButton.addActionListener(e -> editSelected());
        deleteButton.addActionListener(e -> deleteSelected());

        actions.add(exportButton);
        actions.add(refreshButton);
        actions.add(editButton);
        actions.add(deleteButton);
        header.add(actions, BorderLayout.EAST);
        card.add(header, BorderLayout.NORTH);

        // ---- table or empty state -----------------------------------
        configureColumns();

        JScrollPane scroll = TableStyle.scroll(table);
        tableArea.setOpaque(false);
        tableArea.add(scroll, CARD_TABLE);
        tableArea.add(buildEmptyState(), CARD_EMPTY);
        card.add(tableArea, BorderLayout.CENTER);

        return card;
    }

    private void configureColumns() {
        table.getColumnModel().getColumn(0).setPreferredWidth(80);
        table.getColumnModel().getColumn(1).setPreferredWidth(210);
        table.getColumnModel().getColumn(2).setPreferredWidth(190);
        table.getColumnModel().getColumn(3).setPreferredWidth(70);
        table.getColumnModel().getColumn(4).setPreferredWidth(210);
        table.getColumnModel().getColumn(5).setPreferredWidth(120);

        table.getColumnModel().getColumn(1).setCellRenderer(new NameCellRenderer());
        table.getColumnModel().getColumn(3).setCellRenderer(
                TableStyle.badgeRenderer(Theme.PRIMARY_SOFT, Theme.PRIMARY_DARK, Theme.SMALL_BOLD));
    }

    private JPanel buildEmptyState() {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(40, 20, 40, 20));

        JLabel icon = new JLabel(Icons.of(Icons.Type.STUDENTS, 42, Theme.TEXT_FAINT));
        icon.setAlignmentX(Component.CENTER_ALIGNMENT);
        emptyTitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        emptyHint.setAlignmentX(Component.CENTER_ALIGNMENT);

        panel.add(Box.createVerticalGlue());
        panel.add(icon);
        panel.add(Box.createVerticalStrut(14));
        panel.add(emptyTitle);
        panel.add(Box.createVerticalStrut(6));
        panel.add(emptyHint);
        panel.add(Box.createVerticalGlue());
        return panel;
    }

    // ==================================================================
    // Behaviour
    // ==================================================================

    private void wireTable() {
        table.getSelectionModel().addListSelectionListener(e -> updateActionState());
        updateActionState();

        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && table.getSelectedRow() >= 0) {
                    editSelected();
                }
            }
        });
    }

    private void updateActionState() {
        boolean hasSelection = table.getSelectedRow() >= 0;
        editButton.setEnabled(hasSelection);
        deleteButton.setEnabled(hasSelection);
    }

    /** Reloads the table from the service using the current filters. */
    public void refresh() {
        String keyword = searchField.getText();
        String department = (String) departmentFilter.getSelectedItem();
        Integer year = selectedYear();

        Result<List<Student>> result = service.searchStudents(keyword, department, year);
        if (result.isFailure()) {
            visibleStudents = List.of();
            model.setRowCount(0);
            countLabel.setText("Could not load students");
            showEmpty("Cannot reach the database",
                    "Check that the MySQL80 service is running, then press Refresh.");
            Toast.error(this, "Search failed. Is MySQL running?");
            return;
        }

        visibleStudents = result.getData();
        model.setRowCount(0);
        for (Student s : visibleStudents) {
            model.addRow(new Object[]{
                    s.getId(),
                    s.getFullName(),
                    s.getDepartment(),
                    String.valueOf(s.getYearOfStudy()),
                    s.getEmail(),
                    s.getPhone()
            });
        }

        boolean empty = visibleStudents.isEmpty();
        boolean filtered = (keyword != null && !keyword.isBlank())
                || (department != null && !"All Departments".equals(department))
                || year != null;

        countLabel.setText(empty
                ? "No matching records"
                : visibleStudents.size() + " record(s)" + (filtered ? " match your filters" : " in total"));

        if (empty) {
            if (filtered) {
                showEmpty("No students match your search",
                        "Try a different name, or press Clear to remove the filters.");
            } else {
                showEmpty("No students registered yet",
                        "Use \"Add Student\" in the sidebar to create the first record.");
            }
        } else {
            tableCards.show(tableArea, CARD_TABLE);
            table.clearSelection();
        }
        updateActionState();
    }

    private void showEmpty(String title, String hint) {
        emptyTitle.setText(title);
        emptyHint.setText(hint);
        tableCards.show(tableArea, CARD_EMPTY);
    }

    private Integer selectedYear() {
        String value = (String) yearFilter.getSelectedItem();
        if (value == null || "All Years".equals(value)) {
            return null;
        }
        try {
            return Integer.valueOf(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void clearFilters() {
        searchField.setText("");
        departmentFilter.setSelectedIndex(0);
        yearFilter.setSelectedIndex(0);
        refresh();
    }

    private void loadDepartments() {
        Result<List<String>> result = service.getDepartments();
        DefaultComboBoxModel<String> comboModel = new DefaultComboBoxModel<>();
        comboModel.addElement("All Departments");
        if (result.isSuccess()) {
            result.getData().forEach(comboModel::addElement);
        }
        departmentFilter.setModel(comboModel);
        departmentFilter.setSelectedIndex(0);
    }

    private Student selectedStudent() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return null;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        return modelRow >= 0 && modelRow < visibleStudents.size() ? visibleStudents.get(modelRow) : null;
    }

    // ------------------------------------------------------------------
    // Edit
    // ------------------------------------------------------------------

    private void editSelected() {
        Student student = selectedStudent();
        if (student == null) {
            return;
        }

        Window owner = SwingUtilities.getWindowAncestor(this);

        StudentForm form = new StudentForm(service);
        form.prepareForEdit(student);

        JDialog dialog = new JDialog(owner, "Edit Student - " + student.getId(),
                JDialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBackground(Theme.BG);
        wrapper.add(form, BorderLayout.CENTER);
        dialog.setContentPane(wrapper);

        form.setListener(message -> {
            dialog.dispose();
            if (onDataChanged != null) {
                onDataChanged.run();
            }
            refresh();
            Toast.success(this, message);
        });

        dialog.setSize(860, 760);
        dialog.setMinimumSize(new Dimension(720, 640));
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    // ------------------------------------------------------------------
    // Delete
    // ------------------------------------------------------------------

    private void deleteSelected() {
        Student student = selectedStudent();
        if (student == null) {
            return;
        }

        int choice = JOptionPane.showConfirmDialog(
                this,
                "<html><b>Delete " + escapeHtml(student.getFullName()) + "?</b><br><br>"
                        + "ID " + student.getId() + " will be permanently removed from the database.<br>"
                        + "This action cannot be undone.</html>",
                "Confirm deletion",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);

        if (choice != JOptionPane.YES_OPTION) {
            return;   // user cancelled - nothing happens
        }

        Result<Void> result = service.deleteStudent(student.getId());
        if (result.isSuccess()) {
            Toast.success(this, result.getMessage());
            if (onDataChanged != null) {
                onDataChanged.run();      // refresh dashboard statistics
            }
            refresh();
        } else {
            Toast.error(this, result.getMessage());
            refresh();
        }
    }

    // ------------------------------------------------------------------
    // Export
    // ------------------------------------------------------------------

    /** Writes the currently visible rows to data/students-<timestamp>.csv. */
    private void exportCsv() {
        if (visibleStudents.isEmpty()) {
            Toast.warning(this, "There is nothing to export.");
            return;
        }
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        Path file = Path.of("data", "students-" + stamp + ".csv");

        StringBuilder csv = new StringBuilder();
        csv.append("Student ID,Full Name,Date of Birth,Gender,Email,Phone,Department,Year of Study,Address\n");
        for (Student s : visibleStudents) {
            csv.append(csvField(s.getId())).append(',')
                    .append(csvField(s.getFullName())).append(',')
                    .append(csvField(s.getDateOfBirth() == null ? "" : s.getDateOfBirth().toString())).append(',')
                    .append(csvField(s.getGender() == null ? "" : s.getGender().name())).append(',')
                    .append(csvField(s.getEmail())).append(',')
                    .append(csvField(s.getPhone())).append(',')
                    .append(csvField(s.getDepartment())).append(',')
                    .append(s.getYearOfStudy()).append(',')
                    .append(csvField(s.getAddress())).append('\n');
        }

        try {
            Files.createDirectories(file.getParent());
            // The BOM makes Excel open UTF-8 files without garbled characters.
            Files.writeString(file, "\uFEFF" + csv, StandardCharsets.UTF_8);
            Toast.success(this, visibleStudents.size() + " students exported to " + file.toAbsolutePath());
        } catch (IOException e) {
            e.printStackTrace();
            Toast.error(this, "Could not write the CSV file: " + e.getMessage());
        }
    }

    private static String csvField(String value) {
        if (value == null) {
            return "";
        }
        boolean needsQuotes = value.contains(",") || value.contains("\"") || value.contains("\n");
        String escaped = value.replace("\"", "\"\"");
        return needsQuotes ? "\"" + escaped + "\"" : escaped;
    }

    private static String escapeHtml(String text) {
        return text == null ? "" : text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    // ==================================================================
    // Name cell: round avatar with initials + name
    // ==================================================================

    private static final class NameCellRenderer implements TableCellRenderer {

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            String name = value == null ? "" : value.toString();

            JPanel cell = new JPanel(new BorderLayout(10, 0));
            cell.setBorder(BorderFactory.createEmptyBorder(0, 16, 0, 8));
            cell.setBackground(isSelected ? Theme.PRIMARY_SOFT
                    : (row % 2 == 0 ? Theme.SURFACE : Theme.ROW_ALT));

            JLabel avatar = new Avatar(name);
            JLabel label = new JLabel(name);
            label.setFont(Theme.BODY_BOLD);
            label.setForeground(Theme.TEXT);

            cell.add(avatar, BorderLayout.WEST);
            cell.add(label, BorderLayout.CENTER);
            return cell;
        }
    }

    /** Circle with up to two initials. */
    private static final class Avatar extends JLabel {

        private final String initials;

        Avatar(String fullName) {
            this.initials = initialsOf(fullName);
            setPreferredSize(new Dimension(32, 32));
            setHorizontalAlignment(SwingConstants.CENTER);
            setFont(Theme.font(java.awt.Font.BOLD, 11f));
            setForeground(Theme.PRIMARY_DARK);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.PRIMARY_SOFT);
                g2.fillOval(0, 0, getWidth(), getHeight());
            } finally {
                g2.dispose();
            }
            super.paintComponent(g);
        }

        @Override
        public String getText() {
            return initials;
        }

        private static String initialsOf(String fullName) {
            if (fullName == null || fullName.isBlank()) {
                return "?";
            }
            String[] parts = fullName.trim().split("\\s+");
            String first = parts[0].substring(0, 1);
            String last = parts.length > 1 ? parts[parts.length - 1].substring(0, 1) : "";
            return (first + last).toUpperCase();
        }
    }
}
