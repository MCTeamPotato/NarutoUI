package me.kall.narutoui.mui.widget;

import icyllis.modernui.core.Context;
import icyllis.modernui.graphics.drawable.ShapeDrawable;
import icyllis.modernui.view.Gravity;
import icyllis.modernui.view.View;
import icyllis.modernui.widget.Button;
import icyllis.modernui.widget.LinearLayout;
import icyllis.modernui.widget.TextView;
import me.kall.narutoui.mui.color.MuiColorSlider;
import me.kall.narutoui.mui.color.MuiColorWheel;
import me.kall.narutoui.mui.field.MuiTextField;
import me.kall.narutoui.mui.layout.MuiControls;
import me.kall.narutoui.mui.theme.MuiTheme;
import me.kall.narutoui.mui.util.MuiLocalization;
import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.Predicate;

/**
 * An inline color picker that can be dropped into any layout.
 * <p>
 * Unlike {@code MuiColorPickerOverlay}, this widget does not draw a dimming backdrop and has no
 * apply/cancel buttons: edits are reported through {@link #onChanged(IntConsumer)} while the user
 * drags and through {@link #onCommitted(IntConsumer)} when the interaction ends (pointer release,
 * Enter in the hex field, a preset or a recent color). Callers that need a modal picker should keep
 * using the overlay.
 * <p>
 * The widget owns no persistence. Preset and recent colors are supplied by the caller, and a new
 * recent list is handed back through {@link #onRecentChanged(Consumer)} so the caller can store it.
 */
public final class MuiColorPicker extends LinearLayout {
    private static final int SWATCH_DP = 26;
    private static final int PRESET_DP = 20;
    private static final int MAX_RECENT_DISPLAY = 8;
    private static final int MAX_RECENT_STORED = 16;

    private final Context context;
    private final MuiTheme theme;
    private final MuiColorWheel wheel;
    private final MuiColorSlider brightnessBar;
    private final MuiColorSlider alphaBar;
    private final TextView alphaCaption;
    private final View swatch;
    private final MuiTextField hexField;
    private final LinearLayout valueRow;
    private final LinearLayout presetRow;
    private final LinearLayout recentRow;
    private final TextView presetCaption;
    private final TextView recentCaption;

    private float hue;
    private float saturation;
    private float value;
    private int alpha = 0xFF;
    private boolean alphaEnabled = true;
    private boolean guard;

    private int[] presets = new int[0];
    private final List<Integer> recent = new ArrayList<>();
    private @Nullable Consumer<List<Integer>> onRecentChanged;
    private @Nullable IntConsumer onChanged;
    private @Nullable IntConsumer onCommitted;
    private long throttleMs;
    private long lastChangedAt;

    /**
     * Creates a picker.
     *
     * @param context the screen context
     * @param theme   active theme
     * @param argb    initial ARGB color
     */
    public MuiColorPicker(@NotNull Context context, @NotNull MuiTheme theme, int argb) {
        super(context);
        this.context = context;
        this.theme = theme;
        this.setOrientation(VERTICAL);

        this.alpha = (argb >>> 24) & 0xFF;
        float[] hsb = Color.RGBtoHSB((argb >> 16) & 0xFF, (argb >> 8) & 0xFF, argb & 0xFF, null);
        this.hue = hsb[0];
        this.saturation = hsb[1];
        this.value = hsb[2];

        this.wheel = new MuiColorWheel(context);
        this.wheel.setListener(new MuiColorWheel.Listener() {
            @Override
            public void onPick(float hue, float saturation) {
                MuiColorPicker.this.hue = hue;
                MuiColorPicker.this.saturation = saturation;
                MuiColorPicker.this.refresh();
                MuiColorPicker.this.notifyChanged();
            }

            @Override
            public void onRelease() {
                MuiColorPicker.this.commit();
            }
        });
        this.addView(this.wheel, new LinearLayout.LayoutParams(MuiControls.MATCH, MuiControls.dp(context, 150)));

        this.addView(this.caption("Brightness"), this.captionParams());
        this.brightnessBar = new MuiColorSlider(context);
        this.brightnessBar.setListener(new MuiColorSlider.Listener() {
            @Override
            public void onFraction(float fraction) {
                MuiColorPicker.this.value = 1.0F - fraction;
                MuiColorPicker.this.refresh();
                MuiColorPicker.this.notifyChanged();
            }

            @Override
            public void onRelease() {
                MuiColorPicker.this.commit();
            }
        });
        this.addView(this.brightnessBar, this.barParams(18));

        this.alphaCaption = this.caption("Alpha");
        this.addView(this.alphaCaption, this.captionParams());
        this.alphaBar = new MuiColorSlider(context);
        this.alphaBar.setListener(new MuiColorSlider.Listener() {
            @Override
            public void onFraction(float fraction) {
                MuiColorPicker.this.alpha = Math.round(fraction * 255.0F);
                MuiColorPicker.this.refresh();
                MuiColorPicker.this.notifyChanged();
            }

            @Override
            public void onRelease() {
                MuiColorPicker.this.commit();
            }
        });
        this.addView(this.alphaBar, this.barParams(18));

        LinearLayout valueRow = new LinearLayout(context);
        valueRow.setOrientation(HORIZONTAL);
        valueRow.setGravity(Gravity.CENTER_VERTICAL);
        this.valueRow = valueRow;
        this.addView(valueRow, this.valueRowParams());

        this.swatch = new View(context);
        valueRow.addView(this.swatch, new LinearLayout.LayoutParams(MuiControls.dp(context, SWATCH_DP), MuiControls.dp(context, SWATCH_DP)));

        this.hexField = MuiTextField.create(context, theme, "")
                .hint("#RRGGBB")
                .validator(this::validHex)
                .onCommit(text -> this.applyHex(text, true));
        LinearLayout.LayoutParams hexParams = new LinearLayout.LayoutParams(0, MuiControls.WRAP, 1.0F);
        hexParams.setMargins(MuiControls.dp(context, 8), 0, MuiControls.dp(context, 8), 0);
        valueRow.addView(this.hexField, hexParams);

        Button copy = MuiControls.button(context, theme, "Copy", true, view -> this.copy());
        copy.setTextSize(10.0F);
        valueRow.addView(copy, MuiControls.wrap());

        LinearLayout.LayoutParams pasteParams = MuiControls.wrap();
        pasteParams.setMargins(MuiControls.dp(context, 4), 0, 0, 0);
        Button paste = MuiControls.button(context, theme, "Paste", true, view -> this.paste());
        paste.setTextSize(10.0F);
        valueRow.addView(paste, pasteParams);

        this.presetCaption = this.caption("Presets");
        this.addView(this.presetCaption, this.captionParams());
        this.presetRow = this.swatchRow();
        this.addView(this.presetRow, MuiControls.fill());
        this.presetCaption.setVisibility(GONE);
        this.presetRow.setVisibility(GONE);

        this.recentCaption = this.caption("Recent");
        this.addView(this.recentCaption, this.captionParams());
        this.recentRow = this.swatchRow();
        this.addView(this.recentRow, MuiControls.fill());
        this.recentCaption.setVisibility(GONE);
        this.recentRow.setVisibility(GONE);

        this.refresh();
    }

    /**
     * Creates a picker.
     *
     * @param context the screen context
     * @param theme   active theme
     * @param argb    initial ARGB color
     * @return the picker
     */
    public static @NotNull MuiColorPicker create(@NotNull Context context, @NotNull MuiTheme theme, int argb) {
        return new MuiColorPicker(context, theme, argb);
    }

    /**
     * Shows or hides the alpha bar. When alpha is disabled the output alpha is forced to {@code 0xFF}
     * and the hex field only accepts {@code #RRGGBB}.
     *
     * @param enabled {@code false} to hide alpha
     * @return this picker, for chaining
     */
    public @NotNull MuiColorPicker alpha(boolean enabled) {
        this.alphaEnabled = enabled;
        this.alphaCaption.setVisibility(enabled ? VISIBLE : GONE);
        this.alphaBar.setVisibility(enabled ? VISIBLE : GONE);
        if (!enabled) this.alpha = 0xFF;
        this.hexField.hint(enabled ? "#AARRGGBB" : "#RRGGBB");
        this.refresh();
        return this;
    }

    /**
     * Shows or hides the swatch/hex/copy/paste row.
     *
     * @param visible {@code false} to hide the row
     * @return this picker, for chaining
     */
    public @NotNull MuiColorPicker hexVisible(boolean visible) {
        this.valueRow.setVisibility(visible ? VISIBLE : GONE);
        return this;
    }

    /**
     * Replaces the preset swatches.
     *
     * @param colors ARGB colors, {@code null} to clear
     * @return this picker, for chaining
     */
    public @NotNull MuiColorPicker presets(int @Nullable [] colors) {
        this.presets = colors == null ? new int[0] : colors.clone();
        this.presetRow.removeAllViews();
        for (int color : this.presets) {
            this.presetRow.addView(this.swatchButton(color), this.swatchParams());
        }
        this.presetRow.setVisibility(this.presets.length == 0 ? GONE : VISIBLE);
        this.presetCaption.setVisibility(this.presets.length == 0 ? GONE : VISIBLE);
        return this;
    }

    /**
     * Replaces the recent-color list.
     *
     * @param colors ARGB colors, {@code null} to clear
     * @return this picker, for chaining
     */
    public @NotNull MuiColorPicker recent(@Nullable List<Integer> colors) {
        this.recent.clear();
        if (colors != null) {
            for (Integer color : colors) {
                if (color == null || this.recent.contains(color)) continue;
                this.recent.add(color);
                if (this.recent.size() >= MAX_RECENT_STORED) break;
            }
        }
        this.rebuildRecent();
        return this;
    }

    /**
     * Registers the callback that receives a new recent-color list after a commit. The widget does
     * not persist it; the caller owns the storage.
     *
     * @param listener the listener, or {@code null}
     * @return this picker, for chaining
     */
    public @NotNull MuiColorPicker onRecentChanged(@Nullable Consumer<List<Integer>> listener) {
        this.onRecentChanged = listener;
        return this;
    }

    /**
     * Registers the live edit callback. It fires while the user drags.
     *
     * @param listener the listener, or {@code null}
     * @return this picker, for chaining
     */
    public @NotNull MuiColorPicker onChanged(@Nullable IntConsumer listener) {
        this.onChanged = listener;
        this.throttleMs = 0L;
        return this;
    }

    /**
     * Registers the live edit callback with a minimum interval between calls.
     *
     * @param listener   the listener, or {@code null}
     * @param throttleMs minimum milliseconds between two calls, {@code 0} for none
     * @return this picker, for chaining
     */
    public @NotNull MuiColorPicker onChanged(@Nullable IntConsumer listener, long throttleMs) {
        this.onChanged = listener;
        this.throttleMs = Math.max(0L, throttleMs);
        return this;
    }

    /**
     * Registers the commit callback. It fires on pointer release, hex Enter and swatch clicks.
     *
     * @param listener the listener, or {@code null}
     * @return this picker, for chaining
     */
    public @NotNull MuiColorPicker onCommitted(@Nullable IntConsumer listener) {
        this.onCommitted = listener;
        return this;
    }

    /**
     * Replaces the current color without firing any callback.
     *
     * @param argb the new ARGB color
     * @return this picker, for chaining
     */
    public @NotNull MuiColorPicker color(int argb) {
        this.guard = true;
        this.applyArgb(argb);
        this.guard = false;
        return this;
    }

    /**
     * Returns the current ARGB color.
     *
     * @return the color
     */
    public int color() {
        return this.currentArgb();
    }

    /**
     * Sets the picker to the given color and immediately reports it as committed.
     *
     * @param argb the ARGB color
     * @return this picker, for chaining
     */
    public @NotNull MuiColorPicker pick(int argb) {
        this.applyArgb(argb);
        this.commit();
        return this;
    }

    private void applyArgb(int argb) {
        if (!this.alphaEnabled) argb |= 0xFF000000;
        this.alpha = this.alphaEnabled ? (argb >>> 24) & 0xFF : 0xFF;
        float[] hsb = Color.RGBtoHSB((argb >> 16) & 0xFF, (argb >> 8) & 0xFF, argb & 0xFF, null);
        this.hue = hsb[0];
        this.saturation = hsb[1];
        this.value = hsb[2];
        this.refresh();
    }

    private void commit() {
        if (this.guard) return;
        int argb = this.currentArgb();
        this.remember(argb);
        if (this.onCommitted != null) this.onCommitted.accept(argb);
    }

    private void notifyChanged() {
        if (this.guard || this.onChanged == null) return;

        long now = System.currentTimeMillis();
        if (this.throttleMs > 0L && now - this.lastChangedAt < this.throttleMs) return;
        this.lastChangedAt = now;
        this.onChanged.accept(this.currentArgb());
    }

    private void remember(int argb) {
        this.recent.remove(Integer.valueOf(argb));
        this.recent.add(0, argb);
        while (this.recent.size() > MAX_RECENT_STORED) this.recent.remove(this.recent.size() - 1);
        this.rebuildRecent();
        if (this.onRecentChanged != null) this.onRecentChanged.accept(List.copyOf(this.recent));
    }

    private void rebuildRecent() {
        this.recentRow.removeAllViews();
        int shown = Math.min(MAX_RECENT_DISPLAY, this.recent.size());
        for (int index = 0; index < shown; index++) {
            this.recentRow.addView(this.swatchButton(this.recent.get(index)), this.swatchParams());
        }
        boolean visible = shown > 0;
        this.recentRow.setVisibility(visible ? VISIBLE : GONE);
        this.recentCaption.setVisibility(visible ? VISIBLE : GONE);
    }

    private @NotNull View swatchButton(int argb) {
        View view = new View(this.context);
        // Callers routinely pass RGB (0xRRGGBB, alpha byte zero); with alpha disabled that would
        // paint a fully transparent swatch, so force an opaque colour here.
        view.setBackground(this.rounded(this.alphaEnabled ? argb : (0xFF000000 | argb), true));
        view.setClickable(true);
        view.setOnClickListener(clicked -> {
            this.applyArgb(argb);
            this.commit();
        });
        return view;
    }

    private @NotNull LinearLayout swatchRow() {
        LinearLayout row = new LinearLayout(this.context);
        row.setOrientation(HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        return row;
    }

    private @NotNull LinearLayout.LayoutParams swatchParams() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(MuiControls.dp(this.context, PRESET_DP), MuiControls.dp(this.context, PRESET_DP));
        params.setMargins(0, 0, MuiControls.dp(this.context, 4), 0);
        return params;
    }

    private boolean validHex(@NotNull String text) {
        return parseHex(text, this.alphaEnabled) != null;
    }

    private void applyHex(@NotNull String text, boolean commit) {
        Integer argb = parseHex(text, this.alphaEnabled);
        if (argb == null) return;

        this.applyArgb(argb);
        this.hexField.text(this.format(argb));
        this.notifyChanged();
        if (commit) this.commit();
    }

    private static @Nullable Integer parseHex(@NotNull String text, boolean alpha) {
        String value = text.trim();
        if (value.startsWith("#")) value = value.substring(1);
        if (value.length() != 6 && !(alpha && value.length() == 8)) return null;

        try {
            long parsed = Long.parseLong(value, 16);
            if (value.length() == 6) return (int) (0xFF000000L | parsed);
            return (int) parsed;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private void copy() {
        try {
            Minecraft.getInstance().keyboardHandler.setClipboard(this.hexText());
        } catch (Throwable ignored) {
        }
    }

    private void paste() {
        String text;
        try {
            text = Minecraft.getInstance().keyboardHandler.getClipboard();
        } catch (Throwable ignored) {
            return;
        }
        if (text == null) return;

        Integer argb = parseHex(text, this.alphaEnabled);
        if (argb == null) return;

        this.hexField.text(this.format(argb));
        this.applyHex(this.format(argb), true);
    }

    private @NotNull TextView caption(@NotNull CharSequence text) {
        return MuiControls.text(this.context, this.theme, MuiLocalization.resolve(text), 11, this.theme.onSurfaceVariant());
    }

    private @NotNull LinearLayout.LayoutParams captionParams() {
        LinearLayout.LayoutParams params = MuiControls.wrap();
        params.setMargins(0, MuiControls.dp(this.context, 10), 0, MuiControls.dp(this.context, 4));
        return params;
    }

    private @NotNull LinearLayout.LayoutParams barParams(int heightDp) {
        return new LinearLayout.LayoutParams(MuiControls.MATCH, MuiControls.dp(this.context, heightDp));
    }

    private @NotNull LinearLayout.LayoutParams valueRowParams() {
        LinearLayout.LayoutParams params = MuiControls.fill();
        params.topMargin = MuiControls.dp(this.context, 10);
        return params;
    }

    private int currentArgb() {
        int rgb = Color.HSBtoRGB(this.hue, this.saturation, this.value);
        return (this.alphaEnabled ? this.alpha : 0xFF) << 24 | rgb & 0xFFFFFF;
    }

    private int pureColor() {
        return 0xFF000000 | Color.HSBtoRGB(this.hue, this.saturation, 1.0F) & 0xFFFFFF;
    }

    private @NotNull String hexText() {
        return this.format(this.currentArgb());
    }

    private @NotNull String format(int argb) {
        return this.alphaEnabled
                ? String.format(Locale.ROOT, "#%08X", argb)
                : String.format(Locale.ROOT, "#%06X", argb & 0xFFFFFF);
    }

    private void refresh() {
        this.wheel.setState(this.hue, this.saturation, this.value);
        this.brightnessBar.setColors(this.pureColor(), 0xFF000000);
        this.brightnessBar.setFraction(1.0F - this.value);
        this.alphaBar.setColors(this.currentArgb() & 0x00FFFFFF, 0xFF000000 | this.currentArgb() & 0xFFFFFF);
        this.alphaBar.setFraction(this.alpha / 255.0F);

        int argb = this.currentArgb();
        this.swatch.setBackground(this.rounded(argb, false));
        if (!this.hexField.isFocused()) this.hexField.text(this.hexText());
    }

    private @NotNull ShapeDrawable rounded(int argb, boolean compact) {
        ShapeDrawable drawable = new ShapeDrawable();
        drawable.setCornerRadius(MuiControls.dp(this.context, compact ? 5 : 6));
        drawable.setColor(argb);
        drawable.setStroke(Math.max(1, MuiControls.dp(this.context, 1)),
                icyllis.modernui.util.ColorStateList.modulateColor(0xFFFFFFFF, 0.25F));
        return drawable;
    }

    /**
     * Returns a predicate that accepts {@code #RRGGBB} or, when alpha is enabled,
     * {@code #AARRGGBB}. Useful for a caller-owned hex field that mirrors this picker.
     *
     * @param alpha whether eight-digit input is accepted
     * @return the predicate
     */
    public static @NotNull Predicate<String> hexValidator(boolean alpha) {
        return text -> parseHex(text, alpha) != null;
    }
}
