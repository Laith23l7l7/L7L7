package smartfood.presentation.model;

/** Who a notification is addressed to. */
public enum RecipientType {
    CUSTOMER("Customer"),
    RESTAURANT("Restaurant"),
    DRIVER("Driver"),
    SYSTEM("System");

    private final String label;

    RecipientType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
}
