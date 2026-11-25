package com.grandwhiz.spk.util;

/**
 * Pengecualian untuk kesalahan validasi input pengguna atau aturan bisnis.
 */
public class ValidationException extends AppException {

    public ValidationException(String message) {
        super(message);
    }

    public ValidationException(String message, Throwable cause) {
        super(message, cause);
    }
}
