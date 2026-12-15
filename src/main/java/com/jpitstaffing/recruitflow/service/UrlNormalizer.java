package com.jpitstaffing.recruitflow.service;

import java.util.Locale;

/**
 * Turns different spellings of the same post URL into one canonical form so duplicates can be compared:
 * lower case, https, no "www.", no query string or fragment, no trailing slash.
 */
public final class UrlNormalizer {

    private UrlNormalizer() {
    }

    public static String normalize(String url) {
        String value = TextUtils.trimToNull(url);
        if (value == null) {
            return null;
        }
        value = value.toLowerCase(Locale.ROOT);

        int cut = firstIndexOfQueryOrFragment(value);
        if (cut >= 0) {
            value = value.substring(0, cut);
        }
        if (value.startsWith("http://")) {
            value = "https://" + value.substring("http://".length());
        }
        value = value.replace("https://www.", "https://");
        while (value.endsWith("/")) {
            value = value.substring(0, value.length() - 1);
        }
        return value;
    }

    private static int firstIndexOfQueryOrFragment(String value) {
        int query = value.indexOf('?');
        int fragment = value.indexOf('#');
        if (query < 0) {
            return fragment;
        }
        if (fragment < 0) {
            return query;
        }
        return Math.min(query, fragment);
    }
}
