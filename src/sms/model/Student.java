package sms.model;

import java.time.LocalDate;
import java.util.Objects;

/**
 * MODEL LAYER - one instance of this class = one row of the "students" table.
 *
 * <p>Rules followed here (and everywhere in the project):</p>
 * <ul>
 *   <li>No SQL, no Swing, no file access. A model only stores data.</li>
 *   <li>All fields are private; access goes through getters/setters.</li>
 *   <li>{@code dateOfBirth} is a {@link LocalDate}, not a String, so the
 *       compiler helps us avoid "15/03/2004" vs "2004-03-15" chaos.</li>
 * </ul>
 *
 * <p>File location: {@code src/sms/model/Student.java}</p>
 */
public class Student {

    // ------------------------------------------------------------------
    // Fields - exactly mirror the columns in sql/schema.sql
    // ------------------------------------------------------------------

    private String id;              // student_id, e.g. "STU0001"
    private String fullName;        // full_name
    private LocalDate dateOfBirth;  // date_of_birth
    private Gender gender;          // gender   (MALE / FEMALE / OTHER)
    private String email;           // email
    private String phone;           // phone
    private String department;      // department
    private int yearOfStudy;        // year_of_study (1..5)
    private String address;         // address

    // ------------------------------------------------------------------
    // Constructors
    // ------------------------------------------------------------------

    /** Empty student - used by the form while the user is still typing. */
    public Student() {
    }

    /**
     * Full constructor for a brand-new student (no ID yet).
     * The ID is generated later by the service layer.
     */
    public Student(String fullName, LocalDate dateOfBirth, Gender gender,
                   String email, String phone, String department,
                   int yearOfStudy, String address) {
        this(null, fullName, dateOfBirth, gender, email, phone, department, yearOfStudy, address);
    }

    /** Complete constructor - also used when reading a row back from MySQL. */
    public Student(String id, String fullName, LocalDate dateOfBirth, Gender gender,
                   String email, String phone, String department,
                   int yearOfStudy, String address) {
        this.id = id;
        this.fullName = fullName;
        this.dateOfBirth = dateOfBirth;
        this.gender = gender;
        this.email = email;
        this.phone = phone;
        this.department = department;
        this.yearOfStudy = yearOfStudy;
        this.address = address;
    }

    // ------------------------------------------------------------------
    // Getters and setters
    // ------------------------------------------------------------------

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public void setDateOfBirth(LocalDate dateOfBirth) {
        this.dateOfBirth = dateOfBirth;
    }

    public Gender getGender() {
        return gender;
    }

    public void setGender(Gender gender) {
        this.gender = gender;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public int getYearOfStudy() {
        return yearOfStudy;
    }

    public void setYearOfStudy(int yearOfStudy) {
        this.yearOfStudy = yearOfStudy;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    // ------------------------------------------------------------------
    // Convenience helpers used by the GUI
    // ------------------------------------------------------------------

    /**
     * Returns up to two initials for the round avatar in the student table.
     * "Aarav Sharma" -> "AS", "Priya" -> "P", null -> "?".
     */
    public String getInitials() {
        if (fullName == null || fullName.isBlank()) {
            return "?";
        }
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, 1).toUpperCase();
        }
        return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1)).toUpperCase();
    }

    /**
     * Age in whole years on a given date (pass LocalDate.now() for "today").
     * Parameterised instead of hard-coded so tests are deterministic.
     */
    public int getAgeOn(LocalDate today) {
        if (dateOfBirth == null) {
            return 0;
        }
        return java.time.Period.between(dateOfBirth, today).getYears();
    }

    // ------------------------------------------------------------------
    // equals / hashCode / toString
    // ------------------------------------------------------------------

    /**
     * Two students are the same student when their IDs match.
     * This is what allows {@code table.getSelectedRow()} to find the right
     * object inside a List, and what makes duplicate-ID checks reliable.
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Student other)) {
            return false;
        }
        return Objects.equals(id, other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    /** Useful while debugging: lets you print a Student directly. */
    @Override
    public String toString() {
        return "Student{" +
                "id='" + id + '\'' +
                ", fullName='" + fullName + '\'' +
                ", dateOfBirth=" + dateOfBirth +
                ", gender=" + gender +
                ", email='" + email + '\'' +
                ", phone='" + phone + '\'' +
                ", department='" + department + '\'' +
                ", yearOfStudy=" + yearOfStudy +
                ", address='" + address + '\'' +
                '}';
    }
}
