package com.jpitstaffing.recruitflow.service;

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Decides whether a free-text location (e.g. "Dallas, TX" or "Remote (USA)") is in the United States.
 * <p>
 * Rules, in order: (1) the text names the United States / USA / US, (2) it contains a US state name,
 * (3) it contains a two-letter state code such as "TX". Words that are also common English words
 * (OR, IN, ME, OK, HI, ID, AL) only count as state codes when written after a comma, e.g. "Boise, ID".
 * A bare "Remote" is NOT treated as US because the country is unknown.
 */
public class UsLocationMatcher {

    /** Lower-case state name -> upper-case postal code. */
    private static final Map<String, String> STATE_CODE_BY_NAME = Map.ofEntries(
            Map.entry("alabama", "AL"), Map.entry("alaska", "AK"), Map.entry("arizona", "AZ"),
            Map.entry("arkansas", "AR"), Map.entry("california", "CA"), Map.entry("colorado", "CO"),
            Map.entry("connecticut", "CT"), Map.entry("delaware", "DE"), Map.entry("florida", "FL"),
            Map.entry("georgia", "GA"), Map.entry("hawaii", "HI"), Map.entry("idaho", "ID"),
            Map.entry("illinois", "IL"), Map.entry("indiana", "IN"), Map.entry("iowa", "IA"),
            Map.entry("kansas", "KS"), Map.entry("kentucky", "KY"), Map.entry("louisiana", "LA"),
            Map.entry("maine", "ME"), Map.entry("maryland", "MD"), Map.entry("massachusetts", "MA"),
            Map.entry("michigan", "MI"), Map.entry("minnesota", "MN"), Map.entry("mississippi", "MS"),
            Map.entry("missouri", "MO"), Map.entry("montana", "MT"), Map.entry("nebraska", "NE"),
            Map.entry("nevada", "NV"), Map.entry("new hampshire", "NH"), Map.entry("new jersey", "NJ"),
            Map.entry("new mexico", "NM"), Map.entry("new york", "NY"), Map.entry("north carolina", "NC"),
            Map.entry("north dakota", "ND"), Map.entry("ohio", "OH"), Map.entry("oklahoma", "OK"),
            Map.entry("oregon", "OR"), Map.entry("pennsylvania", "PA"), Map.entry("rhode island", "RI"),
            Map.entry("south carolina", "SC"), Map.entry("south dakota", "SD"), Map.entry("tennessee", "TN"),
            Map.entry("texas", "TX"), Map.entry("utah", "UT"), Map.entry("vermont", "VT"),
            Map.entry("virginia", "VA"), Map.entry("washington", "WA"), Map.entry("west virginia", "WV"),
            Map.entry("wisconsin", "WI"), Map.entry("wyoming", "WY"), Map.entry("district of columbia", "DC"));

    private static final Set<String> STATE_CODES = Set.copyOf(STATE_CODE_BY_NAME.values());

    private static final Set<String> AMBIGUOUS_CODES = Set.of("OR", "IN", "ME", "OK", "HI", "ID", "AL");

    private static final Pattern COUNTRY_WORDS =
            Pattern.compile("(?i)(?<![a-z])(?:united states(?: of america)?|usa)(?![a-z])");

    private static final Pattern COUNTRY_CODE =
            Pattern.compile("(?<![A-Za-z])(?:US|U\\.S\\.(?:A\\.?)?)(?![A-Za-z])");

    private static final Pattern STATE_NAMES = buildStateNamePattern();

    private static final Pattern TWO_LETTER_TOKEN =
            Pattern.compile("(?<![A-Za-z0-9])([A-Z]{2})(?![A-Za-z0-9])");

    public boolean isUsLocation(String location) {
        String text = TextUtils.trimToNull(location);
        if (text == null) {
            return false;
        }
        return COUNTRY_WORDS.matcher(text).find()
                || COUNTRY_CODE.matcher(text).find()
                || STATE_NAMES.matcher(text).find()
                || containsStateCode(text);
    }

    /**
     * Returns the spellings that mean the same place as the search term: "texas" gives {texas, tx},
     * "TX" gives {tx, texas}, any other text (a city, for example) gives just itself in lower case.
     */
    public Set<String> aliasesFor(String term) {
        String normalized = term == null ? "" : term.trim().toLowerCase(Locale.ROOT);
        Set<String> aliases = new LinkedHashSet<>();
        aliases.add(normalized);

        String codeForName = STATE_CODE_BY_NAME.get(normalized);
        if (codeForName != null) {
            aliases.add(codeForName.toLowerCase(Locale.ROOT));
        } else {
            STATE_CODE_BY_NAME.forEach((name, code) -> {
                if (code.toLowerCase(Locale.ROOT).equals(normalized)) {
                    aliases.add(name);
                }
            });
        }
        return aliases;
    }

    private boolean containsStateCode(String text) {
        Matcher matcher = TWO_LETTER_TOKEN.matcher(text);
        while (matcher.find()) {
            String code = matcher.group(1);
            if (!STATE_CODES.contains(code)) {
                continue;
            }
            if (!AMBIGUOUS_CODES.contains(code) || isAfterComma(text, matcher.start(1))) {
                return true;
            }
        }
        return false;
    }

    private boolean isAfterComma(String text, int tokenStart) {
        return text.substring(0, tokenStart).stripTrailing().endsWith(",");
    }

    private static Pattern buildStateNamePattern() {
        String names = STATE_CODE_BY_NAME.keySet().stream()
                .sorted(Comparator.comparingInt(String::length).reversed())
                .map(Pattern::quote)
                .collect(Collectors.joining("|"));
        return Pattern.compile("(?i)(?<![a-z])(?:" + names + ")(?![a-z])");
    }
}
