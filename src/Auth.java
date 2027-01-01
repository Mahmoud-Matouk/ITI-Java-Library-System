
import org.mindrot.jbcrypt.BCrypt;
import java.util.Optional;

final class Auth {

    private static final int BCRYPT_COST = 12;
    private static User currentUser;

    private Auth() {
    }

    static User login(String username, String password) {
        if (!Validation.isUsername(username) || !Validation.isPassword(password)) {
            throw new AuthenticationException("Invalid username or password.");
        }
        String cleanUsername = username.trim();
        User user = UserDao.findByUsername(cleanUsername)
                .orElseThrow(() -> new AuthenticationException("Invalid username or password."));
        if (!verifyPassword(password, user.getPasswordHash())) {
            throw new AuthenticationException("Invalid username or password.");
        }
        if (!user.isActive()) {
            throw new AuthenticationException("Your account is deactivated. Contact an administrator.");
        }
        currentUser = user;
        return user;
    }

    static void logout() {
        currentUser = null;
    }

    static Optional<User> user() {
        return Optional.ofNullable(currentUser);
    }

    static boolean check() {
        return currentUser != null;
    }

    static User getCurrentUser() {
        if (currentUser == null) {
            throw new AuthenticationException("You must be logged in first.");
        }
        return currentUser;
    }

    static User requireRole(Role... roles) {
        User user = getCurrentUser();
        for (Role role : roles) {
            if (user.getRole() == role) {
                return user;
            }
        }
        throw new AuthorizationException("You are not allowed to perform this action.");
    }

    static String hashPassword(String plainPassword) {
        return BCrypt.hashpw(plainPassword, BCrypt.gensalt(BCRYPT_COST));
    }

    static boolean verifyPassword(String plainPassword, String passwordHash) {
        if (plainPassword == null || passwordHash == null || passwordHash.isBlank()) {
            return false;
        }
        try {
            return BCrypt.checkpw(plainPassword, passwordHash);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
