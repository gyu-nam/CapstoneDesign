package com.example.Cleanus.account;

import java.util.regex.Pattern;

public final class HashFormat {
    private static final Pattern P = Pattern.compile("^0x[0-9a-f]{64}$");

    public static boolean isValid66(String s) {
        return s != null && P.matcher(s).matches();
    }
}