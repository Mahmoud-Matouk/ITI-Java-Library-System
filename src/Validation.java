
import java.util.regex.Pattern;

final class Validation {

    private static final Pattern NAME = Pattern.compile("^[A-Za-z][A-Za-z .'-]{0,99}$");
    private static final Pattern PHONE = Pattern.compile("^\\+?[0-9]{7,19}$");
    private static final Pattern USERNAME = Pattern.compile("^[A-Za-z0-9_]{3,50}$");
    private static final Pattern PASSWORD = Pattern.compile("^[!-~]{8,72}$");
    private static final Pattern TITLE = Pattern.compile("^[A-Za-z0-9][A-Za-z0-9 .,:;'&()\\-+!_/?]{0,254}$");
    private static final Pattern TITLE_SEARCH = Pattern.compile("^(?=.*[A-Za-z0-9])[A-Za-z0-9 .,:;'&()\\-+!_/?]{1,100}$");
    private static final Pattern NAME_SEARCH = Pattern.compile("^(?=.*[A-Za-z])[A-Za-z .'-]{1,100}$");

    private Validation() {
    }

    static String name(String value) {
        return match(value, NAME, "Name must start with an English letter and contain only English letters, "
                + "spaces, apostrophes, dots or hyphens (max 100 characters).");
    }

    static String phone(String value) {
        return match(value, PHONE, "Phone must be 7 to 20 characters: English digits only, with an optional leading +.");
    }

    static String username(String value) {
        return match(value, USERNAME, "Username must be 3-50 characters using English letters, digits or underscore only.");
    }

    static String password(String value) {
        if (value == null || !PASSWORD.matcher(value).matches()) {
            throw new ValidationException("Password must be 8-72 characters using English letters, digits or symbols (no spaces).");
        }
        return value;
    }

    static String title(String value) {
        return match(value, TITLE, "Title must start with an English letter or digit and contain only English letters, "
                + "digits, spaces and basic punctuation (max 255 characters).");
    }

    static String searchTitle(String value) {
        String trimmed = value == null ? "" : value.trim();
        if (!TITLE_SEARCH.matcher(trimmed).matches()) {
            throw new ValidationException("Search must contain at least one English letter or digit and only English "
                    + "letters, digits, spaces or basic punctuation.");
        }
        return trimmed;
    }

    static String searchName(String value) {
        String trimmed = value == null ? "" : value.trim();
        if (!NAME_SEARCH.matcher(trimmed).matches()) {
            throw new ValidationException("Search must contain at least one English letter and only English letters, "
                    + "spaces, apostrophes, dots or hyphens.");
        }
        return trimmed;
    }

    static boolean isUsername(String value) {
        return value != null && USERNAME.matcher(value.trim()).matches();
    }

    static boolean isPassword(String value) {
        return value != null && PASSWORD.matcher(value).matches();
    }

    private static String match(String value, Pattern pattern, String message) {
        String trimmed = value == null ? "" : value.trim();
        if (!pattern.matcher(trimmed).matches()) {
            throw new ValidationException(message);
        }
        return trimmed;
    }
}
