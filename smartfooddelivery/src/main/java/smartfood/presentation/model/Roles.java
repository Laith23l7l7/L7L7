package smartfood.presentation.model;

import smartfood.domain.user;

/** Role names stored in {@link user#getRole()}. */
public final class Roles {

    public static final String CUSTOMER = "CUSTOMER";
    public static final String ADMIN = "ADMIN";

    private Roles() {
    }

    public static boolean isAdmin(user u) {
        return u != null && ADMIN.equalsIgnoreCase(u.getRole());
    }

    public static boolean isValid(String role) {
        return CUSTOMER.equals(role) || ADMIN.equals(role);
    }
}
