package sms.view;

import sms.model.Gender;
import sms.model.Student;
import sms.service.Result;
import sms.service.StudentService;
import sms.util.Validator;
import sms.view.components.CardPanel;
import sms.view.components.Icons;
import sms.view.components.RoundedButton;
import sms.view.components.Theme;
import sms.view.components.Toast;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * REGISTRATION / EDIT FORM.
 *
 * <p>Used in two ways:</p>
 * <ul>
 *   <li><b>Add mode</b> - shown as a page inside the dashboard. The ID is
 *       generated automatically and the form clears itself after saving.</li>
 *   <li><b>Edit mode</b> - placed inside a modal {@code JDialog} by
 *       {@link StudentList}. The ID is locked and the fields are pre-filled.</li>
 * </ul>
 *
 * <p>Validation happens twice: live (as you type, per field) and again on Save
 * through {@link StudentService}. The service remains the single source of
 * truth - the live hints are purely a convenience.</p>
 */
public class StudentForm extends JPanel {

    /** Notified after a successful save, so the list and dashboard can refresh. */
    public interface Listener {
        void onSaved(String message);
    }

    private static final DateTimeFormatter DISPLAY_DATE = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    private final StudentService service;
    private Listener listener;

    private Student editing;                 // null = add mode

    private final JTextField idField = new JTextField();
    private final JTextField nameField = new JTextField();
    private final JTextField dobField = new JTextField();
    private final JComboBox<Gender> genderCombo = new JComboBox<>(Gender.values());
    private final JTextField emailField = new JTextField();
    private final JTextField phoneField = new JTextField();
    private final JComboBox<String> departmentCombo = new JComboBox<>();
    private final JComboBox<Integer> yearCombo = new JComboBox<>(new Integer[]{1, 2, 3, 4, 5});
    private final JTextArea addressArea = new JTextArea(3, 20);

    private final Map<JComponent, JLabel> hints = new HashMap<>();
    private final RoundedButton saveButton;
    private final RoundedButton resetButton;
    private final JLabel modeBadge;

    public StudentForm(StudentService service) {
        this.service = service;

        setOpaque(false);
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(0, 26, 22, 26));

        saveButton = new RoundedButton("Save Student", Icons.Type.CHECK, RoundedButton.Variant.PRIMARY);
        resetButton = new RoundedButton("Clear Form", Icons.Type.REFRESH, RoundedButton.Variant.SECONDARY);
        modeBadge = Theme.label("NEW", Theme.SMALL_BOLD, Theme.PRIMARY_DARK);

        buildUi();
        wireLiveValidation();
        loadDepartments();
    }

    // ==================================================================
    // Public API
    // ==================================================================

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    /** Switches to add mode and asks the database for the next free ID. */
    public void prepareForNew() {
        editing = null;
        keepValues();
        clearFields();

        Result<String> nextId = service.suggestNextId();
        idField.setText(nextId.isSuccess() ? nextId.getData() : "?");
        modeBadge.setText("NEW");
        saveButton.setText("Save Student");
        resetButton.setText("Clear Form");
        SwingUtilities.invokeLater(nameField::requestFocusInWindow);
    }

    /** Switches to edit mode and fills the fields from an existing student. */
    public void prepareForEdit(Student student) {
        editing = student;
        keepValues();

        idField.setText(student.getId());
        nameField.setText(student.getFullName());
        dobField.setText(student.getDateOfBirth() == null ? ""
                : student.getDateOfBirth().format(DISPLAY_DATE));
        genderCombo.setSelectedItem(student.getGender() == null ? Gender.OTHER : student.getGender());
        emailField.setText(student.getEmail());
        phoneField.setText(student.getPhone());

        // An editable combo box does not display a value that is not in its
        // model, so make sure the student's department exists as an option.
        String department = student.getDepartment();
        if (department != null && ((javax.swing.DefaultComboBoxModel<String>)
                departmentCombo.getModel()).getIndexOf(department) < 0) {
            departmentCombo.addItem(department);
        }
        departmentCombo.setSelectedItem(department);

        yearCombo.setSelectedItem(Math.max(1, Math.min(5, student.getYearOfStudy())));
        addressArea.setText(student.getAddress());
        addressArea.setCaretPosition(0);

        modeBadge.setText("EDITING " + student.getId());
        saveButton.setText("Save Changes");
        resetButton.setText("Reset");
    }

    public boolean isEditMode() {
        return editing != null;
    }

    public void focusFirstField() {
        SwingUtilities.invokeLater(nameField::requestFocusInWindow);
    }

    // ==================================================================
    // Layout
    // ==================================================================

    private void buildUi() {
        CardPanel card = new CardPanel(new BorderLayout());
        card.add(buildHeader(), BorderLayout.NORTH);
        card.add(buildGrid(), BorderLayout.CENTER);
        card.add(buildFooter(), BorderLayout.SOUTH);
        add(card, BorderLayout.CENTER);

        // ID is always generated by the system.
        idField.setEditable(false);
        idField.setBackground(Theme.ROW_HOVER);
        idField.setForeground(Theme.TEXT_MUTED);

        // Address gets a scroll pane; text areas must not grow vertically.
        addressArea.setFont(Theme.BODY);
        addressArea.setLineWrap(true);
        addressArea.setWrapStyleWord(true);
        addressArea.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(20, 24, 14, 24));

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        JLabel title = Theme.label("Student Details", Theme.H3, Theme.TEXT);
        JLabel subtitle = Theme.label("All fields are required. Data is validated before it reaches MySQL.",
                Theme.SMALL, Theme.TEXT_MUTED);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        titles.add(title);
        titles.add(Box.createVerticalStrut(3));
        titles.add(subtitle);
        header.add(titles, BorderLayout.WEST);

        CardPanel badge = new CardPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        badge.radius(999);
        badge.shadow(false);
        badge.setBorder(BorderFactory.createEmptyBorder(7, 14, 7, 14));
        badge.background(Theme.PRIMARY_SOFT);
        badge.borderColor(Theme.alpha(Theme.PRIMARY, 60));
        badge.add(Theme.label("ID", Theme.TINY, Theme.PRIMARY_DARK));
        badge.add(modeBadge);
        header.add(badge, BorderLayout.EAST);

        return header;
    }

    private JPanel buildGrid() {
        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        grid.setBorder(BorderFactory.createEmptyBorder(4, 24, 8, 24));

        int row = 0;
        addCell(grid, field("Student ID (auto-generated)", idField), 0, row, 1);
        addCell(grid, field("Full Name", nameField), 1, row, 1);

        row++;
        addCell(grid, field("Date of Birth", dobField, "Format: DD-MM-YYYY"), 0, row, 1);
        addCell(grid, field("Gender", genderCombo), 1, row, 1);

        row++;
        addCell(grid, field("Email Address", emailField), 0, row, 1);
        addCell(grid, field("Phone Number", phoneField, "10 digits"), 1, row, 1);

        row++;
        addCell(grid, field("Department", departmentCombo), 0, row, 1);
        addCell(grid, field("Year of Study", yearCombo), 1, row, 1);

        row++;
        JScrollPane addressScroll = new JScrollPane(addressArea);
        addressScroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        addressScroll.setPreferredSize(new Dimension(200, 88));
        JPanel addressCell = field("Address", addressScroll, "House / street, city, state");
        // The hint is registered against the scroll pane; map it to the text area
        // so validation (which works on the area) can find it.
        hints.put(addressArea, hints.get(addressScroll));
        addCell(grid, addressCell, 0, row, 2);

        // Give the form breathing room at the bottom.
        GridBagConstraints filler = new GridBagConstraints();
        filler.gridy = row + 1;
        filler.weighty = 1;
        grid.add(Box.createVerticalGlue(), filler);

        return grid;
    }

    private JPanel buildFooter() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createEmptyBorder(6, 24, 20, 24));

        JLabel note = Theme.label("Student IDs are generated automatically and cannot be edited.",
                Theme.TINY, Theme.TEXT_FAINT);
        footer.add(note, BorderLayout.WEST);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);

        resetButton.addActionListener(e -> {
            if (editing != null) {
                prepareForEdit(editing);
            } else {
                prepareForNew();
            }
        });
        saveButton.addActionListener(e -> save());

        buttons.add(resetButton);
        buttons.add(saveButton);
        footer.add(buttons, BorderLayout.EAST);
        return footer;
    }

    private void addCell(JPanel grid, JComponent cell, int x, int y, int width) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = x;
        c.gridy = y;
        c.gridwidth = width;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.NORTHWEST;
        c.insets = new Insets(0, 0, 10, x == 0 && width == 1 ? 18 : 0);
        grid.add(cell, c);
    }

    /** Label + input + hint line, with the hint registered for live updates. */
    private JPanel field(String labelText, JComponent input) {
        return field(labelText, input, null);
    }

    private JPanel field(String labelText, JComponent input, String hintText) {
        JPanel wrapper = new JPanel();
        wrapper.setOpaque(false);
        wrapper.setLayout(new BoxLayout(wrapper, BoxLayout.Y_AXIS));

        JLabel label = Theme.label(labelText, Theme.SMALL_BOLD, Theme.TEXT_MUTED);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        label.setBorder(BorderFactory.createEmptyBorder(0, 2, 5, 0));

        input.setAlignmentX(Component.LEFT_ALIGNMENT);
        input.setFont(Theme.BODY);
        if (input instanceof JTextField) {
            input.setPreferredSize(new Dimension(180, 38));
            input.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        } else if (input instanceof JComboBox<?>) {
            input.setPreferredSize(new Dimension(180, 38));
            input.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        }

        JLabel hint = Theme.label(hintText == null ? " " : hintText, Theme.TINY, Theme.TEXT_FAINT);
        hint.setAlignmentX(Component.LEFT_ALIGNMENT);
        hint.setBorder(BorderFactory.createEmptyBorder(4, 2, 0, 0));
        hints.put(input, hint);

        wrapper.add(label);
        wrapper.add(input);
        wrapper.add(hint);
        return wrapper;
    }

    // ==================================================================
    // Live validation
    // ==================================================================

    private void wireLiveValidation() {
        watch(nameField, Validator::validateFullName, "Looks good");
        watch(dobField, text -> {
            LocalDate date = parseDate(text);
            return date == null ? "Use the format DD-MM-YYYY" : Validator.validateDateOfBirth(date);
        }, "Looks good");
        watch(emailField, Validator::validateEmail, "Looks good");
        watch(phoneField, Validator::validatePhone, "Looks good");
        watch(addressArea, Validator::validateAddress, "Looks good");
    }

    private void watch(JTextField field, Function<String, String> rule, String okText) {
        field.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                check();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                check();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                check();
            }

            private void check() {
                String text = field.getText();
                if (text.isBlank()) {
                    setHint(field, null);
                    return;
                }
                String error = rule.apply(text);
                setHint(field, error, okText);
            }
        });
    }

    /** The address area is a JTextArea, not a JTextField - same behaviour. */
    private void watch(JTextArea area, Function<String, String> rule, String okText) {
        area.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                check();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                check();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                check();
            }

            private void check() {
                String text = area.getText();
                if (text.isBlank()) {
                    setHint(area, null);
                    return;
                }
                String error = rule.apply(text);
                setHint(area, error, okText);
            }
        });
    }

    /**
     * Updates a hint line.
     *
     * @param error null = neutral, empty = valid, non-empty = show in red
     */
    private void setHint(JComponent field, String error) {
        setHint(field, error, "Looks good");
    }

    private void setHint(JComponent field, String error, String okText) {
        JLabel hint = hints.get(field);
        if (hint == null) {
            return;
        }
        if (error == null) {
            hint.setText(" ");
            hint.setForeground(Theme.TEXT_FAINT);
        } else if (error.isEmpty()) {
            hint.setText("\u2713 " + okText);
            hint.setForeground(Theme.SUCCESS);
        } else {
            hint.setText("\u26A0 " + error);
            hint.setForeground(Theme.DANGER);
        }
    }

    // ==================================================================
    // Collect + save
    // ==================================================================

    private Student collect() {
        Student s = new Student();
        s.setId(idField.getText().trim());
        s.setFullName(nameField.getText());
        s.setDateOfBirth(parseDate(dobField.getText()));
        s.setGender((Gender) genderCombo.getSelectedItem());
        s.setEmail(emailField.getText());
        s.setPhone(phoneField.getText());
        s.setDepartment(String.valueOf(departmentCombo.getSelectedItem()));
        s.setYearOfStudy(yearCombo.getSelectedItem() == null ? 0 : (Integer) yearCombo.getSelectedItem());
        s.setAddress(addressArea.getText());
        return s;
    }

    private void save() {
        if (idField.getText().isBlank() || "?".equals(idField.getText())) {
            Toast.error(this, "Student ID could not be generated. Check the database connection.");
            return;
        }

        Student student = collect();

        // Re-run the field rules so every bad box turns red, then stop.
        List<String> errors = Validator.validate(student);
        highlightFieldErrors(student);
        if (!errors.isEmpty()) {
            Toast.error(this, "Please fix the highlighted fields:\n" + String.join("\n", errors));
            return;
        }

        Result<?> result;
        if (editing == null) {
            result = service.addStudent(student);
        } else {
            result = updateExisting(student);
        }

        if (result.isFailure()) {
            Toast.error(this, firstLine(result.getMessage()));
            return;
        }

        Toast.success(this, result.getMessage());
        if (listener != null) {
            listener.onSaved(result.getMessage());
        }

        if (editing == null) {
            prepareForNew();       // ready for the next registration
        }
    }

    private Result<?> updateExisting(Student student) {
        student.setId(editing.getId());   // ID is immutable while editing
        return service.updateStudent(student);
    }

    /** Places the service's per-field messages under the matching inputs. */
    private void highlightFieldErrors(Student s) {
        setHint(nameField, Validator.validateFullName(s.getFullName()));
        setHint(dobField, s.getDateOfBirth() == null
                ? "Use the format DD-MM-YYYY"
                : Validator.validateDateOfBirth(s.getDateOfBirth()));
        setHint(emailField, Validator.validateEmail(s.getEmail()));
        setHint(phoneField, Validator.validatePhone(s.getPhone()));
        setHint(departmentCombo, Validator.validateDepartment(s.getDepartment()));
        setHint(yearCombo, Validator.validateYearOfStudy(s.getYearOfStudy()));
        setHint(addressArea, Validator.validateAddress(s.getAddress()));
    }

    private void clearFields() {
        nameField.setText("");
        dobField.setText("");
        genderCombo.setSelectedItem(Gender.MALE);
        emailField.setText("");
        phoneField.setText("");
        departmentCombo.setSelectedItem("Computer Science");
        yearCombo.setSelectedItem(1);
        addressArea.setText("");
        hints.values().forEach(h -> {
            h.setText(" ");
            h.setForeground(Theme.TEXT_FAINT);
        });
    }

    private void keepValues() {
        // Placeholder hook: keeps the method readable if we later add drafts.
    }

    private void loadDepartments() {
        Result<List<String>> result = service.getDepartments();
        departmentCombo.removeAllItems();
        if (result.isSuccess()) {
            result.getData().forEach(departmentCombo::addItem);
        } else {
            departmentCombo.addItem("Computer Science");
        }
        departmentCombo.setEditable(true);
        departmentCombo.setSelectedItem("Computer Science");
    }

    // ==================================================================
    // Helpers
    // ==================================================================

    /** Accepts DD-MM-YYYY, DD/MM/YYYY and YYYY-MM-DD. Returns null if unparseable. */
    static LocalDate parseDate(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String value = text.trim();
        for (String pattern : new String[]{"dd-MM-yyyy", "dd/MM/yyyy", "d-M-yyyy", "yyyy-MM-dd"}) {
            try {
                return LocalDate.parse(value, DateTimeFormatter.ofPattern(pattern));
            } catch (DateTimeParseException ignored) {
                // try the next pattern
            }
        }
        return null;
    }

    private static String firstLine(String text) {
        return text == null ? "" : text.split("\n")[0];
    }
}
