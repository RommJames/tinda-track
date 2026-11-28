package tindatrack.model;

/** The store owner: full access to every feature. */
public class Owner extends User {

    private static final long serialVersionUID = 1L;

    public Owner(String username, String fullName, String password) {
        super(username, fullName, password);
    }

    @Override
    public String getRole() {
        return "Owner";
    }

    @Override
    public boolean canManageProducts() {
        return true;
    }

    @Override
    public boolean canViewReports() {
        return true;
    }

    @Override
    public boolean canManageUsers() {
        return true;
    }

    @Override
    public boolean canManageCredit() {
        return true;
    }
}
