record ManifestRecord(String vessel, String containerId, ConsignmentType type, long weightKg) {

    private static final String[] FIELD_NAMES =
            {"vessel", "container id", "consignment type", "weight"};

    static ManifestRecord parse(String line) {
        String[] fields = line.split(",", -1);
        if (fields.length != FIELD_NAMES.length) {
            throw new IllegalArgumentException(
                    "expected " + FIELD_NAMES.length + " fields but found " + fields.length);
        }
        rejectBlankFields(fields);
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

    private static void rejectBlankFields(String[] fields) {
        for (int position = 0; position < fields.length; position++) {
            if (fields[position].isBlank()) {
                throw new IllegalArgumentException(FIELD_NAMES[position] + " is blank");
            }
        }
    }

    private static long parseWeight(String text) {
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("weight is not a whole number: " + text, e);
        }
    }
}
