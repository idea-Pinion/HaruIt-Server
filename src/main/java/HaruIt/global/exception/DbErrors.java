package HaruIt.global.exception;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.dao.DataIntegrityViolationException;

import java.sql.SQLException;

public final class DbErrors {
    private static final int MYSQL_DUPLICATE_ENTRY = 1062;

    private DbErrors() {}

    public static boolean isDuplicateKey(DataIntegrityViolationException e) {
        return NestedExceptionUtils.getMostSpecificCause(e) instanceof SQLException sql
                && sql.getErrorCode() == MYSQL_DUPLICATE_ENTRY;
    }

    public static String constraintName(DataIntegrityViolationException e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof ConstraintViolationException cve && cve.getConstraintName() != null)
                return cve.getConstraintName();
        }
        return "unknown";
    }
}