package sms.model;

/**
 * The three genders the system accepts.
 *
 * Why an enum instead of a plain String?
 *   - It is impossible to create a typo like new Gender("Mle").
 *   - The compiler catches mistakes before the program even runs.
 *   - Each constant carries its own display label ("Male") for the GUI,
 *     while the database stores the safe uppercase name ("MALE").
 */
public enum Gender {

    MALE("Male"),
    FEMALE("Female"),
    OTHER("Other");

    /** Text shown to the user in combo boxes and tables. */
    private final String label;

    Gender(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /**
     * Converts text coming from the database or the GUI back into an enum.
     * Never throws - unknown values fall back to OTHER, so one bad row
     * can never crash the whole table load.
     *
     * @param value "MALE", "male", "Male", "Female", ...
     * @return the matching Gender, or OTHER if nothing matches
     */
    public static Gender fromString(String value) {
        if (value == null || value.isBlank()) {
            return OTHER;
        }
        String cleaned = value.trim().toUpperCase();
        for (Gender g : values()) {
            if (g.name().equals(cleaned) || g.label.toUpperCase().equals(cleaned)) {
                return g;
            }
        }
        return OTHER;
    }

    /** Text shown inside a JComboBox. */
    @Override
    public String toString() {
        return label;
    }
}
