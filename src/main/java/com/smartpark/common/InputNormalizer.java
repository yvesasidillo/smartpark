package com.smartpark.common;

import java.util.Locale;

public final class InputNormalizer {

    private InputNormalizer() {}

    public static String normalize(String value) {
        return value == null ? null : value.trim().toUpperCase();
    }
}
