record ManifestRecord(String vessel, String containerId, ConsignmentType type, long weightKg) {

    private static final int FIELD_COUNT = 4;

    static ManifestRecord parse(String line) {
        String[] fields = line.split(",");
        if (fields.length != FIELD_COUNT) {
            throw new IllegalArgumentException(
                    "expected " + FIELD_COUNT + " fields but found " + fields.length);
        }
        return new ManifestRecord(fields[0], fields[1],
                ConsignmentType.fromManifestValue(fields[2]), parseWeight(fields[3]));
    }

    boolean isOverweight() {
        return weightKg > type.limitKg();
    }

    String overweightWarning() {
        return "Overweight: " + containerId + " on " + vessel + ", " + weightKg
                + " kg (" + type.label() + " limit " + type.limitKg() + ")";
    }

    private static long parseWeight(String text) {
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("weight is not a whole number: " + text, e);
        }
    }
}
