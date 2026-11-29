package me.kall.narutoui.mui.util;

import icyllis.modernui.text.SpannableString;
import icyllis.modernui.text.Spanned;
import icyllis.modernui.text.Typeface;
import icyllis.modernui.text.style.ForegroundColorSpan;
import icyllis.modernui.text.style.StrikethroughSpan;
import icyllis.modernui.text.style.StyleSpan;
import icyllis.modernui.text.style.UnderlineSpan;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds a Modern UI {@link Spanned} from plain runs of text and styles.
 * <p>
 * Kept separate from {@code Component} handling so the span logic can be tested without Minecraft
 * types. Mirrors {@link MuiFormatting}: a single solid color covering the whole text is returned as a
 * plain {@code String}, which avoids Modern UI's {@code setSingleLine} + {@code SpannableString}
 * crash on short labels.
 */
final class MuiSpannedBuilder {
    private final StringBuilder text = new StringBuilder();
    private final List<Range> ranges = new ArrayList<>();

    /**
     * Appends a styled run.
     *
     * @param content       visible text
     * @param color         ARGB color, or {@code 0} for "inherit"
     * @param bold          bold flag
     * @param italic        italic flag
     * @param underlined    underline flag
     * @param strikethrough strikethrough flag
     */
    void append(@NotNull String content, int color, boolean bold, boolean italic,
                boolean underlined, boolean strikethrough) {
        if (content.isEmpty()) {
            return;
        }
        int start = this.text.length();
        this.text.append(content);
        if (color != 0 || bold || italic || underlined || strikethrough) {
            this.ranges.add(new Range(start, this.text.length(), color, bold, italic, underlined, strikethrough));
        }
    }

    /**
     * Returns the built text.
     *
     * @return plain text when unstyled, a {@link Spanned} otherwise
     */
    @NotNull CharSequence build() {
        String plain = this.text.toString();
        if (plain.isEmpty()) {
            return "";
        }
        if (this.ranges.isEmpty()) {
            return plain;
        }
        if (this.ranges.size() == 1) {
            Range only = this.ranges.get(0);
            if (only.start == 0 && only.end == plain.length() && only.color != 0
                    && !only.bold && !only.italic && !only.underlined && !only.strikethrough) {
                return plain;
            }
        }

        SpannableString styled = new SpannableString(plain);
        for (Range range : this.ranges) {
            if (range.color != 0) {
                styled.setSpan(new ForegroundColorSpan(range.color), range.start, range.end,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
            int style = Typeface.NORMAL;
            if (range.bold) {
                style |= Typeface.BOLD;
            }
            if (range.italic) {
                style |= Typeface.ITALIC;
            }
            if (style != Typeface.NORMAL) {
                styled.setSpan(new StyleSpan(style), range.start, range.end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
            if (range.underlined) {
                styled.setSpan(new UnderlineSpan(), range.start, range.end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
            if (range.strikethrough) {
                styled.setSpan(new StrikethroughSpan(), range.start, range.end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
        }
        return styled;
    }

    private record Range(int start, int end, int color, boolean bold, boolean italic,
                         boolean underlined, boolean strikethrough) {}
}
