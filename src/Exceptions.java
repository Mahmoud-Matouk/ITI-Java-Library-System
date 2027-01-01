class LibraryException extends RuntimeException {

    LibraryException(String message) {
        super(message);
    }

    LibraryException(String message, Throwable cause) {
        super(message, cause);
    }
}

class ConfigException extends LibraryException {

    ConfigException(String message) {
        super(message);
    }
}

class ValidationException extends LibraryException {

    ValidationException(String message) {
        super(message);
    }
}

class AuthenticationException extends LibraryException {

    AuthenticationException(String message) {
        super(message);
    }
}

class AuthorizationException extends LibraryException {

    AuthorizationException(String message) {
        super(message);
    }
}

class NotFoundException extends LibraryException {

    NotFoundException(String message) {
        super(message);
    }
}

class BusinessRuleException extends LibraryException {

    BusinessRuleException(String message) {
        super(message);
    }
}

class DataAccessException extends LibraryException {

    DataAccessException(String message) {
        super(message);
    }

    DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
