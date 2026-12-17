package com.agrisense.common;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

public final class Credentials {
    private Credentials() {}

    public static String normalize(String email) {
        return email == null ? null : email.strip().toLowerCase(Locale.ROOT);
    }

    public static boolean validPassword(String password) {
        return password != null && password.codePointCount(0, password.length()) >= 8
                && password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }
}
