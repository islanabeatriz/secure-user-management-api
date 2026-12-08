package com.islanacarvalho.userhub.infrastructure.util;

import java.util.Locale;

public final class Emails {

    private Emails() {
    }

    /** Emails are compared case-insensitively: "Ana@X.com" and "ana@x.com" are the same account. */
    public static String normalize(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }
}
