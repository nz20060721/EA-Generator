package io.eagenerator;

final class CliFailure extends RuntimeException {
    enum Code {
        IO_ERROR(1), USAGE(2), INVALID_JSON(3), INVALID_MODEL(3), UNSUPPORTED_IR_VERSION(3),
        INVALID_PROJECT(4), INVALID_TEMPLATE(4), OUTPUT_EXISTS(5), UNSUPPORTED_FEATURE(6), CONFLICT(7);

        final int exit;

        Code(int exit) {
            this.exit = exit;
        }
    }

    final Code code;
    final String path;

    CliFailure(Code code, String message) {
        this(code, message, null);
    }

    CliFailure(Code code, String message, String path) {
        super(message);
        this.code = code;
        this.path = path;
    }
}
