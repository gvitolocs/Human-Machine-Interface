package com.tirocinio1.tirocinio1;

import java.util.regex.Pattern;

public final class SqlIdentifier {
    private static final Pattern SAFE_IDENTIFIER = Pattern.compile("[A-Za-z][A-Za-z0-9_]*");

    private SqlIdentifier() {
    }

    public static String requireSafe(String identifier) {
        if (identifier == null || !SAFE_IDENTIFIER.matcher(identifier).matches()) {
            throw new IllegalArgumentException("Unsafe SQL identifier: " + identifier);
        }
        return identifier;
    }

    public static String quoted(String identifier) {
        return "`" + requireSafe(identifier) + "`";
    }
}
