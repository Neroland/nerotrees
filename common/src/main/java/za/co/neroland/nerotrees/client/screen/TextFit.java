package za.co.neroland.nerotrees.client.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;

/** Makes text fit a width: smaller first, then cut, or broken over lines. {@code width} measures a string. Pure. */
public final class TextFit {

    /** The smallest a text is drawn, of its full size. */
    public static final float SMALLEST = 0.75F;
    private static final String DOTS = "...";

    /** A text as drawn: cut when needed, and the size it is drawn at. */
    public record Fit(String text, float scale) { }

    private TextFit() {
    }

    /** {@code text} no wider than {@code room}, at most {@code scale} times its size. */
    public static Fit fit(String text, int room, float scale, ToIntFunction<String> width) {
        int wide = width.applyAsInt(text);
        if (wide * scale <= room) {
            return new Fit(text, scale);
        }
        float smaller = (float) room / wide;
        return smaller >= SMALLEST ? new Fit(text, smaller) : new Fit(cut(text, (int) (room / SMALLEST), width), SMALLEST);
    }

    /** A name somebody else may have made up, without colour codes and signs that show nothing. */
    static String clean(String name) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < name.length(); i++) {
            char letter = name.charAt(i);
            if (letter == '\u00A7') {
                // The letter behind it belongs to the colour code.
                i++;
            } else if (letter >= ' ' && letter != '\u007F') {
                out.append(letter);
            }
        }
        return out.toString().strip();
    }

    /** {@code text} cut to {@code room} with dots at the end, or as it is when it fits. */
    static String cut(String text, int room, ToIntFunction<String> width) {
        if (width.applyAsInt(text) <= room) {
            return text;
        }
        int end = text.length();
        while (end > 0 && width.applyAsInt(text.substring(0, end) + DOTS) > room) {
            end--;
        }
        return text.substring(0, end).stripTrailing() + DOTS;
    }

    /** {@code text} broken at spaces into at most {@code most} lines; the last one is cut when there is more. */
    public static List<String> lines(String text, int room, int most, ToIntFunction<String> width) {
        List<String> out = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        String[] words = text.strip().split(" +");
        for (int i = 0; i < words.length; i++) {
            String longer = line.isEmpty() ? words[i] : line + " " + words[i];
            if (line.isEmpty() || width.applyAsInt(longer) <= room) {
                line.setLength(0);
                line.append(longer);
                continue;
            }
            if (out.size() == most - 1) {
                String rest = line + " " + String.join(" ", List.of(words).subList(i, words.length));
                out.add(cut(rest, room, width));
                return out;
            }
            out.add(cut(line.toString(), room, width));
            line.setLength(0);
            line.append(words[i]);
        }
        out.add(cut(line.toString(), room, width));
        return out;
    }
}
