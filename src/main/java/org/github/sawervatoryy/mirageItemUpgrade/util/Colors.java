package org.github.sawervatoryy.mirageItemUpgrade.util;

import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Colors {

    private static final char SECTION = '\u00A7';
    private static final Pattern HEX_X = Pattern.compile("(?i)[&\u00A7]x(?:[&\u00A7][0-9a-f]){6}");
    private static final Pattern HEX_AMP = Pattern.compile("(?i)[&\u00A7]#([0-9a-f]{6})");
    private static final Pattern HEX_BRACE = Pattern.compile("(?i)\\{#([0-9a-f]{6})}");
    private static final Pattern CODE = Pattern.compile("(?i)[&\u00A7]([0-9a-fk-or])");
    private static final Map<Character, String> NAMES = Map.ofEntries(
            Map.entry('0', "black"), Map.entry('1', "dark_blue"), Map.entry('2', "dark_green"),
            Map.entry('3', "dark_aqua"), Map.entry('4', "dark_red"), Map.entry('5', "dark_purple"),
            Map.entry('6', "gold"), Map.entry('7', "gray"), Map.entry('8', "dark_gray"),
            Map.entry('9', "blue"), Map.entry('a', "green"), Map.entry('b', "aqua"),
            Map.entry('c', "red"), Map.entry('d', "light_purple"), Map.entry('e', "yellow"),
            Map.entry('f', "white"), Map.entry('k', "obfuscated"), Map.entry('l', "bold"),
            Map.entry('m', "strikethrough"), Map.entry('n', "underlined"), Map.entry('o', "italic"));

    private Colors() {
    }

    public static String toMiniMessage(String text) {
        if (text.indexOf('&') < 0 && text.indexOf(SECTION) < 0 && !text.contains("{#")) {
            return text;
        }
        String result = HEX_X.matcher(text).replaceAll(match -> {
            StringBuilder hex = new StringBuilder("#");
            for (char c : match.group().substring(2).toCharArray()) {
                if (c != '&' && c != SECTION) {
                    hex.append(c);
                }
            }
            return Matcher.quoteReplacement("<reset><" + hex.toString().toLowerCase(Locale.ROOT) + ">");
        });
        result = HEX_AMP.matcher(result).replaceAll(match ->
                Matcher.quoteReplacement("<reset><#" + match.group(1).toLowerCase(Locale.ROOT) + ">"));
        result = HEX_BRACE.matcher(result).replaceAll(match ->
                Matcher.quoteReplacement("<reset><#" + match.group(1).toLowerCase(Locale.ROOT) + ">"));
        return CODE.matcher(result).replaceAll(match -> {
            char code = Character.toLowerCase(match.group(1).charAt(0));
            if (code == 'r') {
                return "<reset>";
            }
            String name = NAMES.get(code);
            boolean color = (code >= '0' && code <= '9') || (code >= 'a' && code <= 'f');
            return Matcher.quoteReplacement(color ? "<reset><" + name + ">" : "<" + name + ">");
        });
    }
}
