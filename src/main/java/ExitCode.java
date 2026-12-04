// Code 1 is left to the JVM: it is what an uncaught exception (a crash) exits with.
enum ExitCode {

    OK(0),
    RECORDS_REJECTED(2),
    UNKNOWN_COMMAND(3);

    private final int code;

    ExitCode(int code) {
        this.code = code;
    }

    int code() {
        return code;
    }
}
