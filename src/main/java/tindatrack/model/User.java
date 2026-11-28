package tindatrack.model;

import java.io.Serializable;
import tindatrack.util.PasswordUtil;

/**
 * Abstract base class for everyone who can log in.
 * Subclasses (Owner, Staff) decide what each role is allowed to do (polymorphism).
 */
public abstract class User implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String username;
    private String fullName;
    private String salt;
    private String passwordHash;

    protected User(String username, String fullName, String password) {
        if (username == null || !username.trim().matches("[A-Za-z0-9_.]{3,20}")) {
            throw new IllegalArgumentException(
                    "Username must be 3-20 characters (letters, numbers, dot or underscore only).");
        }
        this.username = username.trim().toLowerCase();
        setFullName(fullName);
        setPassword(password);
    }

    public final boolean checkPassword(String password) {
        return password != null && PasswordUtil.hash(salt, password).equals(passwordHash);
    }

    public final void setPassword(String password) {
        if (password == null || password.length() < 4) {
            throw new IllegalArgumentException("Password must be at least 4 characters.");
        }
        this.salt = PasswordUtil.newSalt();
        this.passwordHash = PasswordUtil.hash(salt, password);
    }

    public String getUsername() {
        return username;
    }

    public String getFullName() {
        return fullName;
    }

    public final void setFullName(String fullName) {
        if (fullName == null || fullName.trim().isEmpty()) {
            throw new IllegalArgumentException("Full name is required.");
        }
        this.fullName = fullName.trim();
    }

    /** Display name of the role, e.g. "Owner". */
    public abstract String getRole();

    public abstract boolean canManageProducts();

    public abstract boolean canViewReports();

    public abstract boolean canManageUsers();

    /** Set credit limits and delete customers. */
    public abstract boolean canManageCredit();

    @Override
    public String toString() {
        return fullName + " (" + getRole() + ")";
    }
}
