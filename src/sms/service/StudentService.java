package sms.service;

import sms.dao.DataAccessException;
import sms.dao.StudentDAO;
import sms.model.Student;
import sms.util.Validator;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * SERVICE LAYER - the "brain" between the GUI and the database.
 *
 * <p>Everything that is NOT "draw a pixel" and NOT "run a query" belongs here:</p>
 * <ul>
 *   <li>clean the input ({@link Validator#normalize})</li>
 *   <li>enforce the business rules ({@link Validator#validate})</li>
 *   <li>generate IDs, prevent duplicates</li>
 *   <li>turn technical failures into sentences a human understands</li>
 * </ul>
 *
 * <p><b>Key guarantee:</b> no method ever throws. Every outcome comes back as a
 * {@link Result}. That is why the GUI has zero try/catch blocks around
 * database calls - the service absorbs all the ugliness.</p>
 */
public class StudentService {

    /** Departments offered by default, even before any student exists. */
    private static final List<String> DEFAULT_DEPARTMENTS = List.of(
            "Computer Science",
            "Information Technology",
            "Electronics",
            "Electrical",
            "Mechanical",
            "Civil",
            "Artificial Intelligence",
            "Data Science",
            "Business Administration"
    );

    private final StudentDAO dao;

    /**
     * Dependency injection in its simplest form: the service is handed
     * "something that can talk to storage". In the app that is
     * {@code new MySqlStudentDAO()}; in a unit test it can be a fake.
     */
    public StudentService(StudentDAO dao) {
        if (dao == null) {
            throw new IllegalArgumentException("StudentDAO is required");
        }
        this.dao = dao;
    }

    // ==================================================================
    // READ
    // ==================================================================

    /** Every student, sorted by ID. */
    public Result<List<Student>> getAllStudents() {
        try {
            return Result.ok("Student list loaded successfully.", dao.findAll());
        } catch (DataAccessException e) {
            return databaseFailure("load the student list", e);
        }
    }

    /** Search + filter. Blank/null arguments mean "no filter on this field". */
    public Result<List<Student>> searchStudents(String keyword, String department, Integer yearOfStudy) {
        try {
            String cleanKeyword = keyword == null ? null : keyword.trim();
            String cleanDepartment = department == null ? null : department.trim();
            List<Student> students = dao.search(cleanKeyword, cleanDepartment, yearOfStudy);

            String message = students.isEmpty()
                    ? "No students match your search."
                    : students.size() + " student(s) found.";
            return Result.ok(message, students);

        } catch (DataAccessException e) {
            return databaseFailure("search students", e);
        }
    }

    /** One student by ID. */
    public Result<Student> getStudent(String id) {
        if (id == null || id.isBlank()) {
            return Result.fail("Please select a student first.");
        }
        try {
            return dao.findById(id.trim())
                    .map(s -> Result.ok("Student found.", s))
                    .orElseGet(() -> Result.fail("No student found with ID " + id + "."));
        } catch (DataAccessException e) {
            return databaseFailure("load student " + id, e);
        }
    }

    /** Total number of students (dashboard card). */
    public Result<Integer> countStudents() {
        try {
            return Result.ok("Count loaded.", dao.countAll());
        } catch (DataAccessException e) {
            return databaseFailure("count students", e);
        }
    }

    /** Departments that already exist in the DB, merged with the defaults. */
    public Result<List<String>> getDepartments() {
        try {
            Set<String> departments = new LinkedHashSet<>(DEFAULT_DEPARTMENTS);
            for (Student s : dao.findAll()) {
                if (s.getDepartment() != null && !s.getDepartment().isBlank()) {
                    departments.add(s.getDepartment().trim());
                }
            }
            List<String> sorted = new ArrayList<>(departments);
            sorted.sort(Comparator.naturalOrder());
            return Result.ok("Departments loaded.", sorted);

        } catch (DataAccessException e) {
            return databaseFailure("load departments", e);
        }
    }

    /**
     * Suggests the next ID (STU0006) for a new registration, plus checks that
     * it is still free. If MySQL is unreachable we return a clear failure so
     * the form can disable the Save button instead of guessing.
     */
    public Result<String> suggestNextId() {
        try {
            String next = dao.nextStudentId();
            if (dao.existsById(next)) {
                // Extremely unlikely, but guarantees the suggestion is usable.
                next = dao.nextStudentId() + "-1";
            }
            return Result.ok("Next ID ready.", next);
        } catch (DataAccessException e) {
            return databaseFailure("generate the next student ID", e);
        }
    }

    // ==================================================================
    // CREATE
    // ==================================================================

    /**
     * Validates and saves a new student.
     *
     * <p>Order matters and each step has a job:</p>
     * <ol>
     *   <li><b>normalise</b> - "+91 98765-43210" becomes "9876543210"</li>
     *   <li><b>validate</b> - reject bad data with a readable message</li>
     *   <li><b>assign ID</b> - use the one typed in, or generate one</li>
     *   <li><b>duplicate check</b> - friendly message before MySQL's error</li>
     *   <li><b>insert</b> - the DAO; the DB primary key is the final guard</li>
     * </ol>
     */
    public Result<Student> addStudent(Student student) {
        if (student == null) {
            return Result.fail("No student data supplied.");
        }

        // 1. clean
        Validator.normalize(student);

        // 2. validate (all problems at once)
        List<String> errors = Validator.validate(student);
        if (!errors.isEmpty()) {
            return Result.fail(String.join("\n", errors));
        }

        // 3. ID: keep a user-supplied one, otherwise generate
        try {
            if (student.getId() == null || student.getId().isBlank()) {
                student.setId(dao.nextStudentId());
            } else {
                student.setId(student.getId().trim().toUpperCase());
                // 4. duplicate check with a nice message
                if (dao.existsById(student.getId())) {
                    return Result.fail("Student ID " + student.getId()
                            + " already exists. Please use a different ID.");
                }
            }

            // 5. save
            dao.insert(student);
            return Result.ok("Student " + student.getId() + " added successfully.", student);

        } catch (DataAccessException e) {
            return databaseFailure("save student", e);
        }
    }

    // ==================================================================
    // UPDATE
    // ==================================================================

    /** Validates and updates an existing student. */
    public Result<Void> updateStudent(Student student) {
        if (student == null) {
            return Result.fail("No student data supplied.");
        }
        if (student.getId() == null || student.getId().isBlank()) {
            return Result.fail("Cannot update a student without an ID.");
        }

        Validator.normalize(student);

        List<String> errors = Validator.validate(student);
        if (!errors.isEmpty()) {
            return Result.fail(String.join("\n", errors));
        }

        try {
            boolean updated = dao.update(student);
            if (!updated) {
                return Result.fail("Student " + student.getId()
                        + " no longer exists. It may have been deleted. The list will be refreshed.");
            }
            return Result.ok("Student " + student.getId() + " updated successfully.");
        } catch (DataAccessException e) {
            return databaseFailure("update student " + student.getId(), e);
        }
    }

    // ==================================================================
    // DELETE
    // ==================================================================

    /**
     * Deletes a student.
     * <p>The UI asks "are you sure?" before calling this - confirmation is a
     * presentation concern, not a business rule.</p>
     */
    public Result<Void> deleteStudent(String id) {
        if (id == null || id.isBlank()) {
            return Result.fail("Please select a student to delete.");
        }
        try {
            boolean deleted = dao.deleteById(id.trim());
            if (!deleted) {
                return Result.fail("Student " + id + " was not found. It may already be deleted.");
            }
            return Result.ok("Student " + id + " deleted successfully.");
        } catch (DataAccessException e) {
            return databaseFailure("delete student " + id, e);
        }
    }

    // ==================================================================
    // Error translation
    // ==================================================================

    /**
     * Logs the technical detail to the console (for you, the developer) and
     * returns a friendly sentence to the user. Never expose a raw stack trace
     * in a dialog - it looks unprofessional and confuses non-technical users.
     */
    private <T> Result<T> databaseFailure(String action, DataAccessException e) {
        System.err.println("[StudentService] Failed to " + action + ": " + e.getMessage());
        e.printStackTrace();

        String rootCause = e.getCause() != null ? e.getCause().getMessage() : e.getMessage();
        return Result.fail("Could not " + action + ".\n"
                + "Please check that MySQL is running, then try again.\n\n"
                + "Details: " + rootCause);
    }
}
