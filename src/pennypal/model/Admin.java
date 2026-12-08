package pennypal.model;

/** Optional admin user. Extends the abstract User parent. */
public class Admin extends User {

    private String adminLevel;

    public Admin(String userId, String fullName, String email, String passwordHash, String adminLevel) {
        super(userId, fullName, email, passwordHash);
        this.adminLevel = adminLevel;
    }

    @Override
    public String getRoleName() {
        return "Admin";
    }

    @Override
    public String getRoleTag() {
        return "ADMIN";
    }

    public String getAdminLevel() {
        return adminLevel;
    }

    public void setAdminLevel(String adminLevel) {
        this.adminLevel = adminLevel;
    }
}
