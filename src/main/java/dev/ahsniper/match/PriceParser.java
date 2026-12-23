package dev.ahsniper.match;

import java.math.BigDecimal;
import java.util.List;
import java.util.OptionalLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads a price from lore. Returns empty whenever the value is doubtful. */
public final class PriceParser {
    private PriceParser() {
    }

    public static OptionalLong parse(List<String> lines, String labels) {
        Pattern p;
        try {
            p = Pattern.compile("(?i)\\b(?:" + labels + ")\\b[^0-9\\n-]{0,12}(\\d[\\d.,]*)(?:\\s?([kmbt])(?![a-z]))?");
        } catch (java.util.regex.PatternSyntaxException e) {
            return OptionalLong.empty();
        }
        Long found = null;
        for (String line : lines) {
            String text = TextUtil.normalize(line); // handles small-caps and fullwidth labels
            Matcher m = p.matcher(text);
            while (m.find()) {
                String rest = text.substring(m.end());
                // "1.2 million", "5x" and similar are not understood: refuse to guess
                if (rest.matches("(?i)^([a-z]|\\s*(thousand|million|billion|trillion)).*")) return OptionalLong.empty();
                Long value = toLong(m.group(1), m.group(2));
                if (value == null || (found != null && !found.equals(value))) return OptionalLong.empty();
                found = value;
            }
        }
        return found == null ? OptionalLong.empty() : OptionalLong.of(found);
    }

    /** Also used for the max-price field: accepts 2500, 2,500, 2.5k, 3m. */
    public static Long toLong(String number, String suffix) {
        String n = number.replace(",", "").replaceAll("\\.$", "");
        // 1.500.000 or 1.500 without suffix: dots are thousands separators
        if (n.indexOf('.') != n.lastIndexOf('.') || (suffix == null && n.matches("\\d+\\.\\d{3}"))) {
            n = n.replace(".", "");
        }
        long mult = 1;
        if (suffix != null) {
            mult = switch (Character.toLowerCase(suffix.charAt(0))) {
                case 'k' -> 1_000L;
                case 'm' -> 1_000_000L;
                case 'b' -> 1_000_000_000L;
                default -> 1_000_000_000_000L;
            };
        }
        try {
            return new BigDecimal(n).multiply(BigDecimal.valueOf(mult))
                    .setScale(0, java.math.RoundingMode.CEILING).longValueExact();
        } catch (NumberFormatException | ArithmeticException e) {
            return null;
        }
    }

    public static Long parseInput(String s) {
        Matcher m = Pattern.compile("(?i)^\\s*\\$?(\\d[\\d.,]*)\\s*([kmbt])?\\s*$").matcher(s);
        return m.matches() ? toLong(m.group(1), m.group(2)) : null;
    }
}
