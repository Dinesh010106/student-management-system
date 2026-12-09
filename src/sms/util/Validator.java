package sms.util;

import sms.model.Gender;
import sms.model.Student;

import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * BUSINESS RULES for student data - expressed once, reused everywhere.
 *
 * <p>Each {@code validateXxx} method returns a <b>friendly error message</b>,
 * or {@code null} when the value is acceptable. Returning {@code null} to mean
 * "no error" keeps the call sites short:</p>
 *
 * <pre>
 * String error = Validator.validateEmail(email);
 * if (error != null) showError(error);
 * </pre>
 *
 * <p>The GUI uses these methods for live, per-field hints as the user types.
 * The service layer calls {@link #validate(Student)} as the final gate before
 * touching the database. Same rules, one source of truth - a form can never
 * accept something the service would later reject.</p>
 */
public final class Validator {

    private Validator() {
    }

    // ------------------------------------------------------------------
    // Tunable constants (put business numbers in one place, not scattered)
    // ------------------------------------------------------------------

    public static final int NAME_MIN = 2;
    public static final int NAME_MAX = 100;
    public static final int ADDRESS_MIN = 10;
    public static final int ADDRESS_MAX = 255;
    public static final int MIN_AGE = 15;
    public static final int MAX_AGE = 100;
    public static final int YEAR_MIN = 1;
    public static final int YEAR_MAX = 5;

    /**
     * Letters (any language) plus space, dot, apostrophe and hyphen.
     * Covers "Aarav Sharma", "D'Souza", "Anne-Marie", "अनन्या".
     */
    private static final Pattern NAME_PATTERN =
            Pattern.compile("^[\\p{L}][\\p{L}\\p{M} .'\\-]{1,99}$");

    /** Pragmatic email check: something @ something . 2+ letters. */
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$");

    /** Exactly 10 digits. Applied AFTER {@link #normalizePhone(String)}. */
    private static final Pattern PHONE_PATTERN = Pattern.compile("^\\d{10}$");

    // ------------------------------------------------------------------
    // Field validators - each returns null when valid
    // ------------------------------------------------------------------

    /** Full name: required, 2-100 characters, letters only (plus . ' - space). */
    public static String validateFullName(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            return "Full name is required.";
        }
        String value = fullName.trim();
        if (value.length() < NAME_MIN) {
            return "Full name must be at least " + NAME_MIN + " characters.";
        }
        if (value.length() > NAME_MAX) {
            return "Full name cannot be longer than " + NAME_MAX + " characters.";
        }
        if (!NAME_PATTERN.matcher(value).matches()) {
            return "Full name may contain only letters, spaces, dots, apostrophes and hyphens.";
        }
        return null;
    }

    /** Date of birth: required, not in the future, age between 15 and 100. */
    public static String validateDateOfBirth(LocalDate dob) {
        if (dob == null) {
            return "Date of birth is required (format dd-MM-yyyy).";
        }
        LocalDate today = LocalDate.now();
        if (dob.isAfter(today)) {
            return "Date of birth cannot be in the future.";
        }
        int age = Period.between(dob, today).getYears();
        if (age < MIN_AGE) {
            return "Student must be at least " + MIN_AGE + " years old (entered age: " + age + ").";
        }
        if (age > MAX_AGE) {
            return "Date of birth looks incorrect - age would be " + age + " years.";
        }
        return null;
    }

    /** Gender: a value must be picked. */
    public static String validateGender(Gender gender) {
        return gender == null ? "Please select a gender." : null;
    }

    /** Email: required and must look like name@domain.com. */
    public static String validateEmail(String email) {
        if (email == null || email.isBlank()) {
            return "Email address is required.";
        }
        String value = email.trim();
        if (value.length() > 120) {
            return "Email address cannot be longer than 120 characters.";
        }
        if (!EMAIL_PATTERN.matcher(value).matches()) {
            return "Email address is not valid (example: student@college.edu).";
        }
        return null;
    }

    /** Phone: required, exactly 10 digits after normalisation. */
    public static String validatePhone(String phone) {
        if (phone == null || phone.isBlank()) {
            return "Phone number is required.";
        }
        String normalized = normalizePhone(phone);
        if (!PHONE_PATTERN.matcher(normalized).matches()) {
            return "Phone number must be exactly 10 digits (example: 9876543210).";
        }
        return null;
    }

    /** Department: required. */
    public static String validateDepartment(String department) {
        if (department == null || department.isBlank()) {
            return "Please select or enter a department.";
        }
        if (department.trim().length() > 60) {
            return "Department name cannot be longer than 60 characters.";
        }
        return null;
    }

    /** Year of study: 1 to 5. This is the rule behind the DB CHECK constraint. */
    public static String validateYearOfStudy(int year) {
        if (year < YEAR_MIN || year > YEAR_MAX) {
            return "Year of study must be between " + YEAR_MIN + " and " + YEAR_MAX + ".";
        }
        return null;
    }

    /** Address: required, 10-255 characters. */
    public static String validateAddress(String address) {
        if (address == null || address.isBlank()) {
            return "Address is required.";
        }
        String value = address.trim();
        if (value.length() < ADDRESS_MIN) {
            return "Address is too short - please give at least " + ADDRESS_MIN + " characters.";
        }
        if (value.length() > ADDRESS_MAX) {
            return "Address cannot be longer than " + ADDRESS_MAX + " characters.";
        }
        return null;
    }

    // ------------------------------------------------------------------
    // Whole-object validation
    // ------------------------------------------------------------------

    /**
     * Validates every field and returns ALL problems at once, so the user can
     * fix the whole form in one pass instead of being scolded one field at
     * a time. An empty list means the student is valid.
     */
    public static List<String> validate(Student student) {
        List<String> errors = new ArrayList<>();
        if (student == null) {
            errors.add("No student data supplied.");
            return errors;
        }
        addIfPresent(errors, validateFullName(student.getFullName()));
        addIfPresent(errors, validateDateOfBirth(student.getDateOfBirth()));
        addIfPresent(errors, validateGender(student.getGender()));
        addIfPresent(errors, validateEmail(student.getEmail()));
        addIfPresent(errors, validatePhone(student.getPhone()));
        addIfPresent(errors, validateDepartment(student.getDepartment()));
        addIfPresent(errors, validateYearOfStudy(student.getYearOfStudy()));
        addIfPresent(errors, validateAddress(student.getAddress()));
        return errors;
    }

    // ------------------------------------------------------------------
    // Normalisation - "clean the data before judging it"
    // ------------------------------------------------------------------

    /**
     * Removes spaces, dashes, brackets, a leading +91 and a leading 0,
     * so "+91 98765-43210" and "09876543210" both become "9876543210".
     * Users type all of these; a good form accepts them.
     */
    public static String normalizePhone(String phone) {
        if (phone == null) {
            return "";
        }
        String digits = phone.replaceAll("[^0-9]", "");
        if (digits.length() == 12 && digits.startsWith("91")) {
            digits = digits.substring(2);
        }
        if (digits.length() == 11 && digits.startsWith("0")) {
            digits = digits.substring(1);
        }
        return digits;
    }

    /** Emails are case-insensitive in practice - store them lowercase. */
    public static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }

    /** Collapses repeated spaces and trims: "  Aarav   Sharma " -> "Aarav Sharma". */
    public static String normalizeText(String text) {
        return text == null ? "" : text.trim().replaceAll("\\s{2,}", " ");
    }

    /** Applies every normalisation rule to a student, in place. */
    public static void normalize(Student student) {
        if (student == null) {
            return;
        }
        student.setFullName(normalizeText(student.getFullName()));
        student.setEmail(normalizeEmail(student.getEmail()));
        student.setPhone(normalizePhone(student.getPhone()));
        student.setDepartment(normalizeText(student.getDepartment()));
        student.setAddress(normalizeText(student.getAddress()));
    }

    private static void addIfPresent(List<String> errors, String error) {
        if (error != null) {
            errors.add(error);
        }
    }
}
