# Design decisions

## 1. Threads: private results, merged at the end
**Chosen:** each worker reads one file into its own `Tally`. The main thread adds the results together
(`Tally.merge`) after each worker finishes. Nothing is shared while the workers run.

**Alternatives I did not choose:**
- `synchronized` or one lock around the shared tallies: correct, but the 16 threads would queue at the
  lock, so it would be close to running on 1 thread (slow, and it hides the design problem).
- `ConcurrentHashMap` + `AtomicLong` + a synchronized list: each piece is safe alone, but "check if the flag
  exists, then add it" is still two steps, so the old duplicate-flag check would still race.

**Why mine:** no shared mutable state means no race can exist, and the slow part (reading files) still
runs in parallel. Only the cheap merge is on one thread. (Handbook §5.3.)

## 2. Files: try-with-resources
`try (BufferedReader reader = new ManifestReader(manifest))` closes the file on every path, including
when an exception happens. A `close()` at the end of the method would be skipped by an exception.
`ExecutorService` is closed the same way, and `close()` waits for the workers.

## 3. Bad records: skip and report, but a missing file stops the run
- A bad line (unknown type, bad weight, wrong number of fields, or a blank field such as a trailing comma) is **rejected, counted and printed** with
  its file name and line number. The rest of the file is still read.
- A manifest that cannot be read at all **stops the run** with a clear error, because a whole vessel
  would be missing.
- I do not guess: `domestic` in lower case is rejected, not treated as `DOMESTIC`, because that
  would change what the tally reports.

**Why:** the original silently dropped records, which is how an overweight container slips through.
Crashing the whole job for one bad line would block every other vessel.

## 4. Adding transhipment safely
Everything about a consignment type lives in one place: the `ConsignmentType` enum (name in the manifest,
label, weight limit). `ManifestRecord` reads the type from it, and the overweight check and the warning
text use it. There is no `if / else if` chain to forget to extend.

**To add transhipment**, add one line: `TRANSHIPMENT("transhipment", <limit>)`. I tested this on a copy:

| Step | Result |
|---|---|
| Add only the enum line | **Does not compile**: `DataGenerator.java: the switch expression does not cover all possible input values` |
| State the limit in `DataGenerator.independentLimitKg` too | Compiles. A `TRANSHIPMENT,31000` line was counted (total +31,000 kg) and flagged once. |
| `ConsignmentTypeTest` | Runs over `ConsignmentType.values()`, so the new type is checked automatically. |

**Why the generator is the second place:** it repeats the limits on purpose, so the expected answer does not
come from the code it checks. Its `switch` has **no `default`**, so the compiler stops anyone adding a type
without also stating the expected rule there. That is "caught, not silently missed".

If transhipment needs a rule that is not just a limit, give `ConsignmentType` a method that each
constant must implement, so the compiler again forces every type to answer it.

Until the code knows the type, a transhipment line is **rejected and reported** (exit code 2), never
silently skipped.

## 5. Structure
One class per file, each with one job:
- `BatchTally`: the entry point only (`main`).
- `CommandRunner`: reads the command, runs it, and returns an `ExitCode`. `ExitCode` holds the exit-code numbers.
- `TallyJob`: the tally itself (parallel read, private `Tally` per file, merge).
- `ManifestFolder`: where the manifests live (listing, clearing, writing). The file pattern is only here.
- `ManifestRecord` (one line), `ConsignmentType` (the rules), `Tally` (the totals), `TallyReport` (printing).
- `ManifestReader` (reads a manifest) and `ReaderCounts` (the opened/closed counts the stress test reports).
- `DataGenerator`, `StressTest`, `ExpectedResult`: the harness.

Small classes are easy to test, and each test checks one thing. The main method, the command handling and
the tally logic can each change without touching the others.

## 6. The improvement: an exit code that says something went wrong
`0` = every record counted, `2` = it ran but records were rejected, `1` = it crashed, `3` = usage error
(a typo such as `stres`, or `stress abc`, prints a usage message and does not run anything).

**Value for the business:** an overweight container that is not counted can mean a fine or a refused
shipment. Before, a scheduler that looked only at the exit code saw success even when records were dropped.
**Value for the next engineer:** "bad data" and "crashed" are different codes, so alerts can tell them apart.
