package me.kall.narutoui.mui.widget;

import icyllis.modernui.core.Context;
import icyllis.modernui.view.Gravity;
import icyllis.modernui.widget.Button;
import icyllis.modernui.widget.LinearLayout;
import me.kall.narutoui.mui.field.MuiTextField;
import me.kall.narutoui.mui.layout.MuiControls;
import me.kall.narutoui.mui.theme.MuiTheme;
import me.kall.narutoui.mui.util.MuiLocalization;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

/**
 * A search input: text field, placeholder, clear button and a debounced query callback.
 * <p>
 * Keystrokes are coalesced for {@link #debounce(long)} milliseconds so a filter over hundreds of
 * entries is not rebuilt on every character. A pending callback is cancelled when the field leaves
 * the window, which matters for screens that are closed while the player is still typing.
 */
public final class MuiSearchField extends LinearLayout {
    /** Default debounce interval. */
    public static final long DEFAULT_DEBOUNCE_MS = 200L;

    private final MuiTextField field;
    private final Button clear;
    private @Nullable Consumer<String> onQuery;
    private long debounceMs = DEFAULT_DEBOUNCE_MS;

    private final Runnable pending = new Runnable() {
        @Override
        public void run() {
            if (MuiSearchField.this.onQuery != null) MuiSearchField.this.onQuery.accept(MuiSearchField.this.query());
        }
    };

    /**
     * Creates a search field.
     *
     * @param context the screen context
     * @param theme   active theme
     * @param hint    placeholder or translation key
     */
    public MuiSearchField(@NotNull Context context, @NotNull MuiTheme theme, @NotNull CharSequence hint) {
        super(context);
        this.setOrientation(HORIZONTAL);
        this.setGravity(Gravity.CENTER_VERTICAL);

        this.clear = MuiControls.button(context, theme, "Clear", true, view -> {
            this.query("");
            if (this.onQuery != null) this.onQuery.accept("");
        });
        this.clear.setTextSize(10.0F);
        this.clear.setVisibility(INVISIBLE);

        this.field = MuiTextField.create(context, theme, "").hint(hint);
        this.field.onChange(text -> {
            this.clear.setVisibility(text.isEmpty() ? INVISIBLE : VISIBLE);
            this.schedule();
        });
        this.addView(this.field, new LinearLayout.LayoutParams(0, MuiControls.WRAP, 1.0F));

        LinearLayout.LayoutParams clearParams = MuiControls.wrap();
        clearParams.setMargins(MuiControls.dp(context, 6), 0, 0, 0);
        this.addView(this.clear, clearParams);
    }

    /**
     * Creates a search field.
     *
     * @param context the screen context
     * @param theme   active theme
     * @param hint    placeholder or translation key
     * @return the field
     */
    public static @NotNull MuiSearchField create(@NotNull Context context, @NotNull MuiTheme theme, @NotNull CharSequence hint) {
        return new MuiSearchField(context, theme, hint);
    }

    /**
     * Registers the debounced query callback.
     *
     * @param listener the listener, or {@code null}
     * @return this field, for chaining
     */
    public @NotNull MuiSearchField onQuery(@Nullable Consumer<String> listener) {
        this.onQuery = listener;
        return this;
    }

    /**
     * Sets the debounce interval. A value of {@code 0} reports every keystroke immediately.
     *
     * @param milliseconds interval in milliseconds
     * @return this field, for chaining
     */
    public @NotNull MuiSearchField debounce(long milliseconds) {
        this.debounceMs = Math.max(0L, milliseconds);
        return this;
    }

    /**
     * Replaces the query. The clear button and the pending callback are updated, but the debounced
     * listener is not fired.
     *
     * @param text the new query
     * @return this field, for chaining
     */
    public @NotNull MuiSearchField query(@NotNull String text) {
        this.removeCallbacks(this.pending);
        this.field.text(text);
        this.clear.setVisibility(text.isEmpty() ? INVISIBLE : VISIBLE);
        return this;
    }

    /**
     * Returns the current query.
     *
     * @return the query
     */
    public @NotNull String query() {
        return this.field.text();
    }

    /**
     * Replaces the placeholder.
     *
     * @param hint placeholder or translation key
     * @return this field, for chaining
     */
    public @NotNull MuiSearchField hint(@NotNull CharSequence hint) {
        this.field.hint(MuiLocalization.resolve(hint));
        return this;
    }

    /**
     * Enables or disables the whole row.
     *
     * @param enabled {@code false} to disable
     * @return this field, for chaining
     */
    public @NotNull MuiSearchField enabled(boolean enabled) {
        this.field.enabled(enabled);
        this.clear.setEnabled(enabled);
        return this;
    }

    private void schedule() {
        this.removeCallbacks(this.pending);
        if (this.onQuery == null) return;
        if (this.debounceMs <= 0L) {
            this.pending.run();
            return;
        }
        this.postDelayed(this.pending, this.debounceMs);
    }

    @Override
    protected void onDetachedFromWindow() {
        this.removeCallbacks(this.pending);
        super.onDetachedFromWindow();
    }
}
