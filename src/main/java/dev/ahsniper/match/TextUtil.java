package dev.ahsniper.match;

import java.text.Normalizer;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/** Pure Java text helpers. */
public final class TextUtil {
    private static final String SMALL_CAPS = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡʏᴢ";
    private static final String PLAIN = "abcdefghijklmnopqrstuvwyz";

    private TextUtil() {
    }

    /** Removes legacy colour codes, keeps case. */
    public static String clean(String s) {
        return s.replaceAll("§.", "").trim();
    }

    /** Case, spacing, fullwidth and small-caps insensitive form. */
    public static String normalize(String s) {
        String n = Normalizer.normalize(clean(s), Normalizer.Form.NFKC);
        StringBuilder out = new StringBuilder(n.length());
        for (char c : n.toCharArray()) {
            int i = SMALL_CAPS.indexOf(c);
            out.append(i >= 0 ? PLAIN.charAt(i) : c);
        }
        return out.toString().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").trim();
    }

    /** Dice coefficient on character pairs, 0..1. */
    public static double similarity(String a, String b) {
        if (a.equals(b)) return 1;
        if (a.length() < 2 || b.length() < 2) return 0;
        Set<String> x = pairs(a), y = pairs(b);
        int total = x.size() + y.size();
        x.retainAll(y);
        return 2.0 * x.size() / total;
    }

    private static Set<String> pairs(String s) {
        Set<String> set = new HashSet<>();
        for (int i = 0; i < s.length() - 1; i++) set.add(s.substring(i, i + 2));
        return set;
    }

    /** An invalid or blank user regex matches nothing. */
    public static boolean find(String regex, String input) {
        if (regex == null || regex.isBlank()) return false;
        try {
            return Pattern.compile(regex).matcher(input).find();
        } catch (java.util.regex.PatternSyntaxException e) {
            return false;
        }
    }
}
