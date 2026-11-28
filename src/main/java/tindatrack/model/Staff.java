package tindatrack.model;

/** A store helper: can sell, add customers and receive utang payments only. */
public class Staff extends User {

    private static final long serialVersionUID = 1L;

    public Staff(String username, String fullName, String password) {
        super(username, fullName, password);
    }

    @Override
    public String getRole() {
        return "Staff";
    }

    @Override
    public boolean canManageProducts() {
        return false;
    }

    @Override
    public boolean canViewReports() {
        return false;
    }

    @Override
    public boolean canManageUsers() {
        return false;
    }

    @Override
    public boolean canManageCredit() {
        return false;
    }
}
