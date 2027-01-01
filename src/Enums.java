
enum Role {
    ADMIN("Admin"), LIBRARIAN("Librarian"), CUSTOMER("Customer");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    String getLabel() {
        return label;
    }
}

enum ItemType {
    BOOK("Book"), MAGAZINE("Magazine"), DVD("DVD");

    private final String label;

    ItemType(String label) {
        this.label = label;
    }

    String getLabel() {
        return label;
    }
}
