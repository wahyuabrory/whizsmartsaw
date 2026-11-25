package com.grandwhiz.spk.util;

/**
 * Pengecualian untuk kegagalan akses atau transaksi basis data SQLite.
 */
public class DataAccessException extends AppException {

    public DataAccessException(String message) {
        super(message);
    }

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
