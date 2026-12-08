package pennypal.model;

/**
 * Abstract parent class for all PennyPal users.
 * Demonstrates inheritance: Student and Admin extend User,
 * and a User reference can point to either subclass.
 */
public abstract class User {

    protected String userId;
    protected String fullName;
    protected String email;
    protected String passwordHash;

    public User(String userId, String fullName, String email, String passwordHash) {
        this.userId = userId;
        this.fullName = fullName;
        this.email = email;
        this.passwordHash = passwordHash;
    }

    /** Overridden by each subclass; called through a User reference to show polymorphism. */
    public abstract String getRoleName();

    /** Role tag used in users.txt, e.g. STUDENT or ADMIN. */
    public abstract String getRoleTag();

    public String getUserId() {
        return userId;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }
}
