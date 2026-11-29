package me.kall.narutoui.mui.util;

import icyllis.modernui.widget.TextView;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import org.jetbrains.annotations.NotNull;

/**
 * Converts Minecraft {@link Component} text into Modern UI styled text.
 * <p>
 * Preserved: color (including 24-bit hex), bold, italic, underline, strikethrough. Dropped:
 * click/hover events (Modern UI has no equivalent in a plain label), insertion, font, and the
 * obfuscated flag — like {@link MuiFormatting}, obfuscated text is kept readable instead of being
 * randomised every frame.
 * <p>
 * Text is flattened with {@link Component#toFlatList()}, so sibling styles are applied per run.
 * Translation arguments that are themselves components are rendered through
 * {@link Component#getString()} and inherit the parent run's style.
 * <p>
 * <b>Modern UI quirk:</b> spans only survive when the text is installed as a
 * {@link TextView.BufferType#SPANNABLE} buffer. {@code setText(CharSequence)} uses the view's
 * default (NORMAL) buffer, which drops the styling and paints the whole line with the view's base
 * color. Use {@link #applyTo(TextView, Component)} instead of calling {@code setText} directly.
 * <p>
 * Usage:
 * <pre>{@code
 * MuiComponents.applyTo(label, Component.translatable("item.minecraft.apple")
 *         .withStyle(ChatFormatting.GOLD));
 * }</pre>
 */
public final class MuiComponents {
    private MuiComponents() {
    }

    /**
     * Converts a component into plain or styled text.
     * <p>
     * Returns a plain {@code String} when the whole component has no styles or exactly one solid
     * color. This is intentional: Modern UI crashes when a {@code SpannableString} is combined with
     * {@code TextView#setSingleLine(true)} on very short labels.
     *
     * @param component source component
     * @return text that can be passed to {@code TextView#setText(CharSequence)}
     */
    public static @NotNull CharSequence toSpanned(@NotNull Component component) {
        MuiSpannedBuilder builder = new MuiSpannedBuilder();
        for (Component part : component.toFlatList()) {
            Style style = part.getStyle();
            TextColor color = style.getColor();
            builder.append(
                    part.getString(),
                    opaque(color == null ? 0 : color.getValue()),
                    style.isBold(),
                    style.isItalic(),
                    style.isUnderlined(),
                    style.isStrikethrough()
            );
        }
        return builder.build();
    }

    /**
     * Forces a raw RGB value to opaque.
     * <p>
     * Vanilla accepts {@code withColor(0xRRGGBB)} and the font renderer adds the alpha; Modern UI
     * would paint a fully transparent run instead.
     *
     * @param argb color from a style
     * @return the color with alpha 0xFF, or {@code 0} when there was no color
     */
    private static int opaque(int argb) {
        if (argb == 0) {
            return 0;
        }
        return (argb & 0xFF000000) == 0 ? argb | 0xFF000000 : argb;
    }

    /**
     * Converts a component and installs it on a text view with a spannable buffer.
     * <p>
     * This is the supported way to display a component: it keeps the per-run colors and styles.
     * The view's own text color still applies to runs without an explicit color, so set a base
     * color on the view when the component mixes styled and unstyled text.
     *
     * @param view      target text view
     * @param component source component
     */
    public static void applyTo(@NotNull TextView view, @NotNull Component component) {
        view.setText(toSpanned(component), TextView.BufferType.SPANNABLE);
    }

    /**
     * Returns the visible text of a component without any styling.
     * <p>
     * Use this for search keys, log lines and other places where spans are noise.
     *
     * @param component source component
     * @return the plain string
     */
    public static @NotNull String toPlainText(@NotNull Component component) {
        return component.getString();
    }
}
