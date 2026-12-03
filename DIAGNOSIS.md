# Diagnosis: Dua Timber manifest tally

Written **before any code change**. All numbers come from running the original
`BatchTally.java` with the provided stress harness. Nothing in `src/` was changed.

The tally reads 150 manifest files and must report each vessel's total weight and flag every
container over its legal limit before the ship sails.

Correct answer (`data/EXPECTED.txt`): **150 vessels, 191,802,923 kg, 251 overweight containers, 251 overweight flags.**
I ran `generate` to confirm this. It uses a fixed seed and printed the same numbers, so the target does not change.

## How I ran it
```bash
javac -d target/classes src/main/java/BatchTally.java
java -cp target/classes BatchTally run
java -cp target/classes BatchTally stress          # 200 runs, 16 threads
java -cp target/classes BatchTally stress 50 4     # 50 runs, 4 threads
java -cp target/classes BatchTally stress 200 1    # 200 runs, 1 thread
java -cp target/classes BatchTally generate
```

## Results
| Test | Wrong | Crashed worker | Readers opened / closed |
|---|---|---|---|
| 16 threads, 200 runs | **200** (0 correct) | 6 runs | 30,000 / **0** |
| 4 threads, 50 runs | **50** (0 correct) | 4 runs | 7,500 / **0** |
| 1 thread, 200 runs | **0** (200 correct) | 0 | 30,000 / **0** |

With 1 thread the logic is correct. With more than 1 thread every run is wrong. So the logic
is fine and the problem is how threads share data. The leak is a different problem: it
happens even with 1 thread.

## Why the failures are intermittent
`processFile` runs on up to 16 threads at once, and all of them write into the same three shared
objects. A race only happens when two threads touch the same object in the same instant, and the
operating system decides that timing. So the same data gives a different wrong answer on every run
(131M kg in one run, 190M in another). More threads and more files mean more chances to collide.
With 1 thread nothing can collide, so it never fails. This is also why casual use looks fine: a
quiet week with little load rarely hits the collision.

## Defects

### D1. Lost weight: the vessel totals are wrong
- **Evidence:** run 4 on 16 threads reported **131,338,709 kg** instead of 191,802,923. The container count was still correct.
- **Root cause:** `totals` is a shared `HashMap` (line 19). `totals.put(key, totals.getOrDefault(key, 0L) + value)` reads the old value, adds, and writes back. Two threads can read the same old value, and one write overwrites the other. A plain `HashMap` is also not safe for concurrent writes.
- **Why intermittent:** it needs two threads on the same map at the same instant.
- **Business risk:** wrong cargo weight per vessel, with no sign that it is wrong. This can lead to wrong loading decisions and wrong paperwork.

### D2. Lost overweight count
- **Evidence:** run 6 on 16 threads reported **250 instead of 251** containers.
- **Root cause:** `overweightContainers = overweightContainers + 1` (lines 51, 57) is read, add, write, not one step. Two threads read the same value and one increment is lost.
- **Why intermittent:** same timing collision as D1.
- **Business risk:** the headline count of overweight containers is too low, so the summary understates the problem.

### D3. Missing flags and crashes
- **Evidence:** run 7 on 16 threads had the right total (191,685,542 kg) and the right count (251), but only **137 of 251 flags**. A plain `run` crashed 5 threads with `ConcurrentModificationException` in `addWarning` (line 70).
- **Root cause:** `warnings` is a shared `ArrayList` (line 21). `addWarning` loops over it to check for duplicates, then adds. If another thread adds during the loop, Java throws and the thread dies. If two threads add at once, an entry can be overwritten and lost. The check-then-add is also two steps, so it is not safe either.
- **Why intermittent:** the loop gets longer as the list grows, so the collision window gets bigger the more flags exist. It depends on timing like D1.
- **Business risk:** the flags are the whole purpose of the program. Missing flags mean overweight containers go unnoticed.

### D4. A crash silently drops the rest of a file
- **Evidence:** a plain `run` gave **187,408,007 kg and 246 containers** (correct: 191,802,923 and 251) after 5 threads crashed. It still printed a normal-looking report and did not stop with an error.
- **Root cause:** `processFile` and the thread pool have no error handling. An exception kills the worker, the remaining lines of that file are never read, and nothing reports it. `awaitTermination(1, MINUTES)` (line 80) also ignores whether it finished in time.
- **Why intermittent:** it follows D3 (a timing crash) or bad data (see D6).
- **Business risk:** the program fails quietly. People trust a report that is missing data.

### D5. Log readers are never closed (resource leak)
- **Evidence:** every stress test shows opened > 0 and **closed = 0**. 200 runs × 150 files = **30,000 opened, 0 closed**. It happens even with 1 thread.
- **Root cause:** `openLog` opens a reader and `processFile` never calls `close()`, and there is no `try`/`finally` or try-with-resources.
- **Why it looks intermittent:** it happens every time, but it only causes a failure when the operating system's open-file limit is reached or the garbage collector has not yet freed the readers. So it works for days, then breaks as the job runs longer or the file count grows.
- **Business risk:** the job eventually stops with "Too many open files" and cannot read the manifests at the busiest time.

### D6. Unknown or bad records are silently lost (found by reading the code, not yet run)
- **Evidence:** reading lines 48-60 and 47.
- **Root cause:** a type that is neither `DOMESTIC` nor `EXPORT` (for example `TRANSHIPMENT`, or `domestic` in lower case) matches neither `if`, so the record is ignored. A weight such as `2O000` throws `NumberFormatException` and the rest of the file is lost (see D4).
- **Why it is not intermittent:** it happens every time the data contains such a record, with any number of threads.
- **Business risk:** a container of an unexpected type is not counted and never checked against a limit.

## Most dangerous for this business
**D3 together with D4: overweight containers are missed, and the report still looks complete.**

The program exists to flag every overweight container before the ship sails. In run 7 the total was
almost correct and the count was correct, but 114 of 251 flags were missing, and the output and
exit code showed no problem. A wrong total or a crash can be noticed. A report that looks right
and is missing flags cannot. A missed overweight container can mean a fine or a refused shipment, and
nobody would find out until it is too late.

D5 is the second most serious: it will eventually stop the job, but at least it fails loudly.
 
