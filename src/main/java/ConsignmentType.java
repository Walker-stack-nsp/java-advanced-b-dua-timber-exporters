enum ConsignmentType {

    DOMESTIC("domestic", 28000),
    EXPORT("export", 26000);

    private final String label;
    private final long limitKg;

    ConsignmentType(String label, long limitKg) {
        this.label = label;
        this.limitKg = limitKg;
    }

    String label() {
        return label;
    }

    long limitKg() {
        return limitKg;
    }

    static ConsignmentType fromManifestValue(String value) {
        for (ConsignmentType type : values()) {
            if (type.name().equals(value)) {
                return type;
            }
        }
        throw new IllegalArgumentException("unknown consignment type: " + value);
    }
}
