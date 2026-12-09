package sms.dao;

import sms.database.DBConnection;
import sms.model.Gender;
import sms.model.Student;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The MySQL implementation of {@link StudentDAO}.
 *
 * <p>This is the only class in the project that contains SQL. Everything you
 * see here follows three habits that separate professional JDBC code from
 * tutorial code:</p>
 *
 * <ol>
 *   <li><b>{@link PreparedStatement}, never string concatenation.</b>
 *       Values are sent separately from the SQL text, so a name like
 *       {@code O'Brien} or {@code ' OR 1=1 --} can never break or hijack
 *       the query. This is the defence against SQL injection, and it also
 *       makes repeated queries faster.</li>
 *   <li><b>try-with-resources everywhere.</b> Connection, statement and
 *       result set are closed automatically even if an exception is thrown.</li>
 *   <li><b>One mapping method</b> ({@link #mapRow}) so a column change is
 *       edited in exactly one place.</li>
 * </ol>
 */
public class MySqlStudentDAO implements StudentDAO {

    /**
     * Column list, in the same order as {@link #mapRow}.
     * NOTE: for INSERT the ID is bound LAST (see SQL_INSERT), because
     * {@link #bindStudent} always writes the 8 data columns first.
     */
    private static final String COLUMNS =
            "student_id, full_name, date_of_birth, gender, email, phone, department, year_of_study, address";

    private static final String SQL_INSERT =
            "INSERT INTO students (full_name, date_of_birth, gender, email, phone, "
                    + "department, year_of_study, address, student_id) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String SQL_UPDATE =
            "UPDATE students SET full_name = ?, date_of_birth = ?, gender = ?, email = ?, "
                    + "phone = ?, department = ?, year_of_study = ?, address = ? "
                    + "WHERE student_id = ?";

    private static final String SQL_DELETE =
            "DELETE FROM students WHERE student_id = ?";

    private static final String SQL_FIND_BY_ID =
            "SELECT " + COLUMNS + " FROM students WHERE student_id = ?";

    private static final String SQL_FIND_ALL =
            "SELECT " + COLUMNS + " FROM students ORDER BY student_id";

    private static final String SQL_EXISTS =
            "SELECT 1 FROM students WHERE student_id = ? LIMIT 1";

    private static final String SQL_COUNT =
            "SELECT COUNT(*) FROM students";

    private static final String SQL_MAX_ID_NUMBER =
            "SELECT MAX(CAST(SUBSTRING(student_id, 4) AS UNSIGNED)) "
                    + "FROM students WHERE student_id LIKE 'STU%'";

    // ------------------------------------------------------------------
    // CREATE
    // ------------------------------------------------------------------

    @Override
    public void insert(Student student) throws DataAccessException {
        // try-with-resources: con and ps close themselves, even on failure.
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_INSERT)) {

            bindStudent(ps, student, 1);          // 1..8 = the data columns
            ps.setString(9, student.getId());     // 9   = the primary key

            ps.executeUpdate();

        } catch (SQLException e) {
            // 1062 = "Duplicate entry" -> MySQL's own duplicate-ID protection.
            if (e.getErrorCode() == 1062) {
                throw new DataAccessException(
                        "Student ID " + student.getId() + " already exists in the database.", e);
            }
            throw new DataAccessException("Could not save student " + student.getId() + ".", e);
        }
    }

    // ------------------------------------------------------------------
    // UPDATE
    // ------------------------------------------------------------------

    @Override
    public boolean update(Student student) throws DataAccessException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_UPDATE)) {

            bindStudent(ps, student, 1);
            ps.setString(9, student.getId());     // WHERE student_id = ?

            return ps.executeUpdate() > 0;        // 0 rows = that ID vanished

        } catch (SQLException e) {
            throw new DataAccessException("Could not update student " + student.getId() + ".", e);
        }
    }

    // ------------------------------------------------------------------
    // DELETE
    // ------------------------------------------------------------------

    @Override
    public boolean deleteById(String id) throws DataAccessException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_DELETE)) {

            ps.setString(1, id);
            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            throw new DataAccessException("Could not delete student " + id + ".", e);
        }
    }

    // ------------------------------------------------------------------
    // READ - single
    // ------------------------------------------------------------------

    @Override
    public Optional<Student> findById(String id) throws DataAccessException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_FIND_BY_ID)) {

            ps.setString(1, id);

            try (ResultSet rs = ps.executeQuery()) {
                // rs.next() is true only if a row came back.
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }

        } catch (SQLException e) {
            throw new DataAccessException("Could not load student " + id + ".", e);
        }
    }

    // ------------------------------------------------------------------
    // READ - many
    // ------------------------------------------------------------------

    @Override
    public List<Student> findAll() throws DataAccessException {
        List<Student> students = new ArrayList<>();

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_FIND_ALL);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                students.add(mapRow(rs));
            }

        } catch (SQLException e) {
            throw new DataAccessException("Could not load the student list.", e);
        }
        return students;
    }

    @Override
    public List<Student> search(String keyword, String department, Integer yearOfStudy)
            throws DataAccessException {

        // Build the WHERE clause dynamically so the user can filter on any
        // combination of the three fields. The SQL TEXT is assembled here,
        // but every VALUE still travels as a bound "?" parameter.
        StringBuilder sql = new StringBuilder("SELECT " + COLUMNS + " FROM students WHERE 1 = 1");
        List<Object> params = new ArrayList<>();

        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (LOWER(student_id) LIKE ? OR LOWER(full_name) LIKE ? OR LOWER(email) LIKE ?)");
            String like = "%" + keyword.trim().toLowerCase() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
        }
        if (department != null && !department.isBlank() && !"All Departments".equals(department)) {
            sql.append(" AND department = ?");
            params.add(department);
        }
        if (yearOfStudy != null) {
            sql.append(" AND year_of_study = ?");
            params.add(yearOfStudy);
        }
        sql.append(" ORDER BY student_id");

        List<Student> students = new ArrayList<>();

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {

            // Bind parameters in the exact order they were added.
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));   // setObject handles String and Integer
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    students.add(mapRow(rs));
                }
            }

        } catch (SQLException e) {
            throw new DataAccessException("Search failed.", e);
        }
        return students;
    }

    // ------------------------------------------------------------------
    // HELPERS
    // ------------------------------------------------------------------

    @Override
    public boolean existsById(String id) throws DataAccessException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_EXISTS)) {

            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }

        } catch (SQLException e) {
            throw new DataAccessException("Could not check whether ID " + id + " exists.", e);
        }
    }

    @Override
    public String nextStudentId() throws DataAccessException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_MAX_ID_NUMBER);
             ResultSet rs = ps.executeQuery()) {

            long max = 0;
            if (rs.next()) {
                max = rs.getLong(1);   // 0 when the table is empty (SQL NULL -> 0)
            }
            // STU + at least 4 digits: STU0001, STU0042, STU1200, STU10000
            return String.format("STU%04d", max + 1);

        } catch (SQLException e) {
            throw new DataAccessException("Could not generate the next student ID.", e);
        }
    }

    @Override
    public int countAll() throws DataAccessException {
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(SQL_COUNT)) {

            return rs.next() ? rs.getInt(1) : 0;

        } catch (SQLException e) {
            throw new DataAccessException("Could not count students.", e);
        }
    }

    /**
     * Binds the 8 data columns (not the ID) starting at the given index.
     * Reused by INSERT and UPDATE so the two can never drift apart.
     */
    private void bindStudent(PreparedStatement ps, Student s, int startIndex) throws SQLException {
        int i = startIndex;
        ps.setString(i++, s.getFullName());
        ps.setDate(i++, Date.valueOf(s.getDateOfBirth()));   // LocalDate -> java.sql.Date
        ps.setString(i++, s.getGender().name());             // Gender enum -> "MALE"
        ps.setString(i++, s.getEmail());
        ps.setString(i++, s.getPhone());
        ps.setString(i++, s.getDepartment());
        ps.setInt(i++, s.getYearOfStudy());
        ps.setString(i++, s.getAddress());
    }

    /**
     * Converts the current row of a ResultSet into a Student object.
     * Order matches {@link #COLUMNS}.
     */
    private Student mapRow(ResultSet rs) throws SQLException {
        // getDate can return null in theory; guard so mapRow never NPEs.
        Date sqlDate = rs.getDate("date_of_birth");
        LocalDate dob = (sqlDate == null) ? null : sqlDate.toLocalDate();

        return new Student(
                rs.getString("student_id"),
                rs.getString("full_name"),
                dob,
                Gender.fromString(rs.getString("gender")),
                rs.getString("email"),
                rs.getString("phone"),
                rs.getString("department"),
                rs.getInt("year_of_study"),
                rs.getString("address")
        );
    }
}
