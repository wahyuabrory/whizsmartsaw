package com.grandwhiz.spk.util;

/**
 * Kelas dasar pengecualian runtime aplikasi SPK Grand Whiz.
 */
public class AppException extends RuntimeException {

    public AppException(String message) {
        super(message);
    }

    public AppException(String message, Throwable cause) {
        super(message, cause);
    }
}
