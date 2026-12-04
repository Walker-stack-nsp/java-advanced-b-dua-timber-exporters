import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

// Not thread-safe on purpose: each worker fills its own Tally, and only the main thread merges.
class Tally {

    private final Map<String, Long> totals = new HashMap<>();
    private final Set<String> warnings = new LinkedHashSet<>();
    private final List<String> rejectedRecords = new ArrayList<>();
    private long overweightContainers;

    void addWeight(String vessel, long weightKg) {
        totals.merge(vessel, weightKg, Long::sum);
    }

    void addOverweight(String warning) {
        overweightContainers++;
        warnings.add(warning);
    }

    void addRejected(String description) {
        rejectedRecords.add(description);
    }

    void merge(Tally other) {
        other.totals.forEach(this::addWeight);
        overweightContainers += other.overweightContainers;
        warnings.addAll(other.warnings);
        rejectedRecords.addAll(other.rejectedRecords);
    }

    int vesselCount() {
        return totals.size();
    }

    long grandTotalKg() {
        return totals.values().stream().mapToLong(Long::longValue).sum();
    }

    long overweightContainers() {
        return overweightContainers;
    }

    List<String> warnings() {
        return List.copyOf(warnings);
    }

    List<String> rejectedRecords() {
        return List.copyOf(rejectedRecords);
    }
}
