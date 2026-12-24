import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import java.io.Console;
import java.nio.charset.StandardCharsets;
import java.sql.DriverManager;
import java.util.Arrays;

// Run from a trusted operator terminal, using the target database's credentials.
class ProvisionCredential {
    public static void main(String[] args) throws Exception {
        Console console = System.console();
        if (console == null) {
            throw new IllegalStateException("Run this utility from an interactive terminal.");
        }
        long id = Long.parseLong(console.readLine("Existing user ID: "));
        char[] password = console.readPassword("Initial password: ");
        char[] confirmation = console.readPassword("Confirm password: ");
        try {
            if (password == null || confirmation == null) {
                throw new IllegalArgumentException("Credential provisioning cancelled.");
            }
            String value = new String(password);
            if (value.isBlank() || value.length() < 8 ||
                    value.getBytes(StandardCharsets.UTF_8).length > 72 ||
                    !Arrays.equals(password, confirmation)) {
                throw new IllegalArgumentException("Passwords must match and contain 8 to 72 UTF-8 bytes.");
            }
            String hash = new BCryptPasswordEncoder().encode(value);
            try (var connection = DriverManager.getConnection(
                    System.getenv("PROVISION_DB_URL"),
                    System.getenv("PROVISION_DB_USERNAME"),
                    System.getenv("PROVISION_DB_PASSWORD"));
                 var statement = connection.prepareStatement(
                         "UPDATE users SET password_hash = ? WHERE id = ? AND password_hash IS NULL")) {
                statement.setString(1, hash);
                statement.setLong(2, id);
                if (statement.executeUpdate() != 1) {
                    throw new IllegalStateException("User does not exist or already has credentials.");
                }
            }
            console.printf("Initial credential provisioned for user %d.%n", id);
        } finally {
            if (password != null) Arrays.fill(password, '\0');
            if (confirmation != null) Arrays.fill(confirmation, '\0');
        }
    }
}
