package sms.dao;

import sms.model.Student;

import java.util.List;
import java.util.Optional;

/**
 * DAO CONTRACT - the list of database operations the rest of the app is
 * allowed to ask for.
 *
 * <p>The service layer talks to this interface, never to MySQL directly.
 * That gives us three big wins:</p>
 * <ol>
 *   <li><b>Testability</b> - a fake {@code InMemoryStudentDAO} can replace MySQL
 *       during unit tests without touching a single service line.</li>
 *   <li><b>Swappability</b> - switch to PostgreSQL or a file store later by
 *       writing one new class.</li>
 *   <li><b>Clean contracts</b> - the interface says WHAT is possible, not HOW.</li>
 * </ol>
 *
 * <p>Every method is purely about data movement. No validation, no ID
 * formatting rules, no Swing. Those belong to the service layer.</p>
 */
public interface StudentDAO {

    /**
     * Saves a brand-new student row.
     *
     * @param student the student to insert (its id must already be set)
     * @throws DataAccessException if the ID already exists or MySQL fails
     */
    void insert(Student student) throws DataAccessException;

    /**
     * Overwrites an existing student row (matched by id).
     *
     * @return {@code true} if a row was updated, {@code false} if that ID
     *         no longer exists (someone else deleted it meanwhile)
     */
    boolean update(Student student) throws DataAccessException;

    /**
     * Deletes one student by ID.
     *
     * @return {@code true} if a row was removed, {@code false} if not found
     */
    boolean deleteById(String id) throws DataAccessException;

    /**
     * Looks up a single student.
     *
     * @return the student, or an empty Optional if the ID does not exist.
     *         Using Optional instead of returning {@code null} forces the
     *         caller to consider the "not found" case.
     */
    Optional<Student> findById(String id) throws DataAccessException;

    /** All students, sorted by ID ascending. Never null - empty list if none. */
    List<Student> findAll() throws DataAccessException;

    /**
     * Search with optional filters; any argument may be {@code null}/blank
     * to mean "don't filter on this".
     *
     * @param keyword    matched against ID, full name and email (case-insensitive, partial)
     * @param department exact department match, or null/blank for all
     * @param yearOfStudy exact year match, or null for all
     */
    List<Student> search(String keyword, String department, Integer yearOfStudy)
            throws DataAccessException;

    /** Duplicate-ID check used before inserting. */
    boolean existsById(String id) throws DataAccessException;

    /**
     * Computes the next free business ID, e.g. STU0006.
     * Lives here because ID numbering depends on the storage engine.
     */
    String nextStudentId() throws DataAccessException;

    /** Total row count - powers the dashboard statistics cards. */
    int countAll() throws DataAccessException;
}
