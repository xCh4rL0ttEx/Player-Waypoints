package info.xcharlottex.playerwaypoints;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/** Works out what someone typed. Kept apart so it can be tested. */
final class Words {

    static final Map<String, Integer> COLOURS = Map.of("red", 0xFF3B3B, "orange", 0xFF9500, "yellow", 0xFFD83D,
            "green", 0x3DFF6E, "cyan", 0x00E5FF, "blue", 0x4D8DFF, "purple", 0xD62BFF, "pink", 0xFF7AC6, "white", 0xFFFFFF);
    static final int PLAIN = 0xFFFFFF;
    private static final Pattern NAME = Pattern.compile("[\\p{L}\\p{N} '!?.,&()_-]{1,24}");
    private static final int EDGE = 30_000_000;

    private Words() {
    }

    /** A name, with a colour and a place if they gave them. */
    record Typed(String name, int colour, int[] at) {
    }

    /** Null if it isn't a colour. */
    static Integer colour(String text) {
        Integer named = COLOURS.get(text.toLowerCase(Locale.ROOT));
        if (named != null) return named;
        return text.matches("#[0-9a-fA-F]{6}") ? Integer.valueOf(text.substring(1), 16) : null;
    }

    /** Like "Shop", "Shop orange" or "10 64 -20 #ff9500 Shop". Null if the name isn't allowed. */
    static Typed read(List<String> words) {
        if (words.size() >= 5) {
            Integer x = number(words.get(0));
            Integer y = number(words.get(1));
            Integer z = number(words.get(2));
            Integer colour = colour(words.get(3));
            if (x != null && y != null && z != null && colour != null) {
                String name = name(words.subList(4, words.size()));
                return name == null ? null : new Typed(name, colour, new int[]{x, y, z});
            }
        }
        Integer last = words.size() > 1 ? colour(words.getLast()) : null;
        String name = name(last == null ? words : words.subList(0, words.size() - 1));
        return name == null ? null : new Typed(name, last == null ? PLAIN : last, null);
    }

    static String name(List<String> words) {
        String name = String.join(" ", words).trim();
        return NAME.matcher(name).matches() ? name : null;
    }

    private static Integer number(String text) {
        try {
            int number = Integer.parseInt(text);
            return Math.abs((long) number) <= EDGE ? number : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
