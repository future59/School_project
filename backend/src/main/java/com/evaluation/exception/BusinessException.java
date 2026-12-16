package com.evaluation.exception;

/**
 * A business error the user should see (bad credentials, disabled account,
 * not found, already reviewed, ...). The global handler turns it into
 * {code, message} with HTTP 200.
 */
public class BusinessException extends RuntimeException {

    private final int code;

    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }

    public int getCode() {
        return code;
    }
}
