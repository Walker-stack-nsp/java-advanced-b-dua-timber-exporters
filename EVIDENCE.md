# Evidence: before and after

The correct answer (from `data/EXPECTED.txt`) is **150 vessels, 191,802,923 kg, 251 overweight containers,
251 overweight flags**. The stress harness runs the whole job many times and compares every run with it.

## Before (original code)
```
java -cp target/classes BatchTally run
150 vessels loaded, 187408007 kg in total.
246 containers over their legal limit, for example:
(5 worker threads crashed with ConcurrentModificationException)

java -cp target/classes BatchTally stress            (200 runs, 16 threads)
run 0: grand 165764467 (expected 191802923), overweight containers 225 (expected 251), overweight flags 204 (expected 251), a worker thread crashed
run 4: grand 131338709 (expected 191802923), overweight containers 251 (expected 251), overweight flags 85 (expected 251)
run 7: grand 191685542 (expected 191802923), overweight containers 251 (expected 251), overweight flags 137 (expected 251)
--- 200 runs on 16 threads: 200 wrong, 6 with a crashed worker, 0 correct
--- log readers opened: 30000, closed: 0

java -cp target/classes BatchTally stress 50 4
--- 50 runs on 4 threads: 50 wrong, 4 with a crashed worker, 0 correct
--- log readers opened: 7500, closed: 0

java -cp target/classes BatchTally stress 200 1
--- 200 runs on 1 threads: 0 wrong, 0 with a crashed worker, 200 correct
--- log readers opened: 30000, closed: 0
```

## After (corrected code)
Repeated runs, same command each time:
```
java -cp target/classes BatchTally stress 200 16       (run 5 times = 1,000 runs)
--- 200 runs on 16 threads: 0 wrong, 0 with a crashed worker, 200 correct
--- log readers opened: 30000, closed: 30000
(the same two lines, 5 times)

java -cp target/classes BatchTally stress 500 8
--- 500 runs on 8 threads: 0 wrong, 0 with a crashed worker, 500 correct
--- log readers opened: 75000, closed: 75000

java -cp target/classes BatchTally stress 200 1
--- 200 runs on 1 threads: 0 wrong, 0 with a crashed worker, 200 correct
--- log readers opened: 30000, closed: 30000

java -cp target/classes BatchTally run       (5 times)
150 vessels loaded, 191802923 kg in total.
251 containers over their legal limit, for example:
(the same result every time, with the same 5 example flags)
```

## Side by side (16 threads, 200 runs)
| | Before | After |
|---|---|---|
| Wrong runs | 200 of 200 | **0 of 1,000** (5 × 200) |
| Runs with a crashed worker | 6 | **0** |
| Readers opened / closed | 30,000 / **0** | 30,000 / **30,000** |
| `run` total | different every time | **191,802,923 kg, 251, every time** |

The program is still parallel: the 16 threads read files at the same time. Only the final merge is on one thread.

## Automated tests (`mvn test`)
35 tests, 0 failed. Two of them are regression tests for the original defects:
- `closesTheLogReaderAfterReadingAFile` failed on the original code (`closed 0, expected 1`) and passes now.
- `givesTheExpectedResultOnEveryRunWithSixteenThreads` ran the job 50 times on 16 threads. On the code with
  only the leak fixed it failed (`expected 191802923 but was 185361249`). It passes now.

## Same report, same data
- `run` prints the same lines as the original on clean data.
- `generate` rebuilds data byte-for-byte identical to the starter `data/` (checked with `diff -r`).
- On bad data the program now says so: a `TRANSHIPMENT` line gives `1 records rejected and not counted`
  and exit code 2.
