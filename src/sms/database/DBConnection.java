package sms.database;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * DATABASE LAYER - the ONLY place in the whole project that knows
 * the MySQL URL, username and password.
 *
 * <p>Why a separate class? If your password or server changes, you edit one
 * file instead of hunting through 10 classes. The DAO layer just asks:
 * {@code DBConnection.getConnection()} and gets a ready-to-use connection.</p>
 *
 * <p><b>Important design note:</b> we do NOT keep one connection open forever.
 * Swing is multi-threaded (button clicks, table repaints) and a single shared
 * {@link Connection} is not safe to use from several threads. Instead we open a
 * short-lived connection per operation and close it immediately. MySQL handles
 * this very well (connections are cheap and pooled server-side), and it also
 * means a crashed query can never poison the rest of the app.</p>
 *
 * <p>File location: {@code src/sms/database/DBConnection.java}</p>
 */
public final class DBConnection {

    /** Name of the config file, looked up in several common locations. */
    private static final String CONFIG_FILE = "db.properties";

    private static final String URL;
    private static final String USER;
    private static final String PASSWORD;

    /*
     * Static initialiser: runs exactly once, the first time this class is
     * touched. If the config file or driver is missing we want to know
     * IMMEDIATELY (fail fast), not halfway through saving a student.
     */
    static {
        Properties config = loadConfig();
        URL = config.getProperty("db.url");
        USER = config.getProperty("db.user");
        PASSWORD = config.getProperty("db.password");

        if (isBlank(URL) || isBlank(USER) || PASSWORD == null) {
            throw new IllegalStateException(
                    "db.url / db.user / db.password missing in " + CONFIG_FILE
                            + ". Copy db.properties into src/sms/database/ and fill it in.");
        }

        try {
            // JDBC 4+ loads drivers automatically, but doing it explicitly makes
            // the dependency visible to a reader (and to your viva examiner).
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException(
                    "MySQL driver not found. Check that lib/mysql-connector-j-*.jar "
                            + "is on the classpath (run.bat / .vscode/settings.json).", e);
        }
    }

    /** Utility class - never instantiate it. */
    private DBConnection() {
    }

    /**
     * Opens a new connection to the database.
     *
     * <p>Always use it in try-with-resources so it is closed automatically:</p>
     * <pre>
     * try (Connection con = DBConnection.getConnection()) { ... }
     * </pre>
     *
     * @return a fresh, open JDBC connection
     * @throws SQLException if MySQL is down or the credentials are wrong
     */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    /**
     * Quick health check used by the dashboard's "Database: Connected" badge.
     * Never throws - returns false instead, so a dead database cannot stop
     * the GUI from starting and showing a helpful message.
     */
    public static boolean isAvailable() {
        try (Connection con = getConnection()) {
            return con.isValid(3); // wait up to 3 seconds, then give up
        } catch (SQLException e) {
            return false;
        }
    }

    /** Human-readable reason the last connection attempt failed (for error dialogs). */
    public static String describeFailure() {
        try (Connection con = getConnection()) {
            return "Connected to " + con.getMetaData().getDatabaseProductName()
                    + " " + con.getMetaData().getDatabaseProductVersion();
        } catch (SQLException e) {
            return "Cannot reach MySQL: " + e.getMessage();
        }
    }

    // ------------------------------------------------------------------
    // Config file loading
    // ------------------------------------------------------------------

    /**
     * Searches for {@code db.properties} in the three places it can live,
     * depending on how the app was started:
     * <ol>
     *   <li><b>classpath</b> - normal case, copied into out/ by run.bat or VS Code</li>
     *   <li><b>src/sms/database/</b> - when running straight from the IDE</li>
     *   <li><b>project root</b> - handy for a quick manual test</li>
     * </ol>
     */
    private static Properties loadConfig() {
        Path[] filesystemLocations = {
                Path.of("src", "sms", "database", CONFIG_FILE),
                Path.of(CONFIG_FILE)
        };

        // 1. classpath
        try (InputStream in = DBConnection.class.getResourceAsStream("/sms/database/" + CONFIG_FILE)) {
            if (in != null) {
                return read(in, "classpath:/sms/database/" + CONFIG_FILE);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Could not read " + CONFIG_FILE + " from classpath", e);
        }

        // 2 & 3. filesystem fallbacks
        for (Path path : filesystemLocations) {
            if (Files.isReadable(path)) {
                try (InputStream in = Files.newInputStream(path)) {
                    return read(in, path.toAbsolutePath().toString());
                } catch (IOException e) {
                    throw new IllegalStateException("Could not read " + path.toAbsolutePath(), e);
                }
            }
        }

        throw new IllegalStateException(
                "db.properties not found. Expected it at src/sms/database/db.properties. "
                        + "Searched: classpath:/sms/database, " + filesystemLocations[0].toAbsolutePath()
                        + ", " + filesystemLocations[1].toAbsolutePath());
    }

    private static Properties read(InputStream in, String source) throws IOException {
        Properties props = new Properties();
        props.load(in);
        System.out.println("[DBConnection] Loaded settings from " + source);
        return props;
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
