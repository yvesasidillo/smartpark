package com.smartpark.common;

public final class InputNormalizer {

    private InputNormalizer() {}

    public static String normalize(String value) {
        return value == null ? null : value.trim().toUpperCase();
    }
}
