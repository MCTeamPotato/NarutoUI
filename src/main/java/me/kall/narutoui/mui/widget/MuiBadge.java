package me.kall.narutoui.mui.widget;

import icyllis.modernui.core.Context;
import icyllis.modernui.graphics.drawable.ShapeDrawable;
import icyllis.modernui.view.Gravity;
import me.kall.narutoui.mui.layout.MuiControls;
import me.kall.narutoui.mui.theme.MuiTheme;
import me.kall.narutoui.mui.util.MuiLocalization;
import org.jetbrains.annotations.NotNull;

/**
 * A small read-only label used for state and role markers.
 * <p>
 * A badge is a tinted pill: the accent color drives the text, the tint and the outline, so a status
 * such as "modified", "added" or "API locked" only needs one color. It never handles clicks.
 */
public final class MuiBadge extends MuiTextView {
    private final Context context;
    private int accent;

    /**
     * Creates a badge.
     *
     * @param context the screen context
     * @param theme   active theme
     * @param text    label or translation key
     */
    public MuiBadge(@NotNull Context context, @NotNull MuiTheme theme, @NotNull CharSequence text) {
        this(context, theme, text, theme.onSurfaceVariant());
    }

    /**
     * Creates a badge with an accent color.
     *
     * @param context the screen context
     * @param theme   active theme
     * @param text    label or translation key
     * @param accent  ARGB accent color
     */
    public MuiBadge(@NotNull Context context, @NotNull MuiTheme theme, @NotNull CharSequence text, int accent) {
        super(context);
        this.context = context;
        this.accent = accent;

        this.setText(MuiLocalization.resolve(text));
        this.setTextSize(10.0F);
        this.setGravity(Gravity.CENTER);
        this.setPadding(MuiControls.dp(context, 7), MuiControls.dp(context, 2),
                MuiControls.dp(context, 7), MuiControls.dp(context, 2));
        this.applyStyle();
    }

    /**
     * Creates a badge.
     *
     * @param context the screen context
     * @param theme   active theme
     * @param text    label or translation key
     * @param accent  ARGB accent color
     * @return the badge
     */
    public static @NotNull MuiBadge create(@NotNull Context context, @NotNull MuiTheme theme, @NotNull CharSequence text, int accent) {
        return new MuiBadge(context, theme, text, accent);
    }

    /**
     * Replaces the label.
     *
     * @param text label or translation key
     * @return this badge, for chaining
     */
    public @NotNull MuiBadge text(@NotNull CharSequence text) {
        this.setText(MuiLocalization.resolve(text));
        return this;
    }

    /**
     * Replaces the accent color.
     *
     * @param accent ARGB accent color
     * @return this badge, for chaining
     */
    public @NotNull MuiBadge accent(int accent) {
        this.accent = accent;
        this.applyStyle();
        return this;
    }

    /**
     * Returns the current accent color.
     *
     * @return the accent color
     */
    public int accent() {
        return this.accent;
    }

    private void applyStyle() {
        ShapeDrawable background = new ShapeDrawable();
        background.setCornerRadius(MuiControls.dp(this.context, 8));
        background.setColor(MuiControls.alpha(this.accent, 0.16F));
        background.setStroke(Math.max(1, MuiControls.dp(this.context, 1)), MuiControls.alpha(this.accent, 0.45F));
        this.setBackground(background);
        this.setTextColor(this.accent);
    }
}
