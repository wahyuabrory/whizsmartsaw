package com.grandwhiz.spk.util;

/**
 * Pengecualian untuk kegagalan kondisi matematis perhitungan SMART-SAW.
 */
public class CalculationException extends AppException {

    public CalculationException(String message) {
        super(message);
    }

    public CalculationException(String message, Throwable cause) {
        super(message, cause);
    }
}
