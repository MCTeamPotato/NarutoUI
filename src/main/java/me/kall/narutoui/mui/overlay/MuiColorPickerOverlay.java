package me.kall.narutoui.mui.overlay;

import icyllis.modernui.animation.Animator;
import icyllis.modernui.animation.AnimatorListener;
import icyllis.modernui.animation.MotionEasingUtils;
import icyllis.modernui.animation.ValueAnimator;
import icyllis.modernui.core.Context;
import icyllis.modernui.graphics.drawable.ColorDrawable;
import icyllis.modernui.graphics.drawable.ShapeDrawable;
import icyllis.modernui.util.ColorStateList;
import icyllis.modernui.view.Gravity;
import icyllis.modernui.view.View;
import icyllis.modernui.view.ViewGroup;
import icyllis.modernui.widget.FrameLayout;
import icyllis.modernui.widget.LinearLayout;
import icyllis.modernui.widget.TextView;
import me.kall.narutoui.mui.color.MuiColorSlider;
import me.kall.narutoui.mui.color.MuiColorWheel;
import me.kall.narutoui.mui.layout.MuiControls;
import me.kall.narutoui.mui.theme.MuiTheme;
import me.kall.narutoui.mui.util.MuiLocalization;
import me.kall.narutoui.mui.widget.MuiColorPicker;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.awt.Color;
import java.util.List;
import java.util.Locale;

/**
 * Modal ARGB color picker with a hue wheel, brightness/alpha bars and apply/cancel actions.
 * <p>
 * The default constructor keeps the original compact layout. Passing {@link Options} switches to an
 * embedded {@link MuiColorPicker}, which adds a hex field, copy/paste, presets and recent colors;
 * the overlay itself still owns the title and the apply/cancel buttons.
 */
public final class MuiColorPickerOverlay extends FrameLayout {
    /**
     * Localized labels. Use {@link #builder()} when only some labels differ from the defaults;
     * the positional constructor is kept for callers that already have every string.
     *
     * @param title      picker title
     * @param brightness brightness label
     * @param alpha      alpha label
     * @param apply      apply button
     * @param cancel     cancel button
     */
    public record Labels(CharSequence title, CharSequence brightness, CharSequence alpha, CharSequence apply, CharSequence cancel) {
        /**
         * Starts a label builder with English defaults.
         *
         * @return a new builder
         */
        public static @NotNull Builder builder() {
            return new Builder();
        }

        /**
         * Mutable label builder. Every setter accepts a translation key or literal text and returns
         * {@code this}; the keys are resolved by {@link #build()}.
         */
        public static final class Builder {
            private CharSequence title = "Color";
            private CharSequence brightness = "Brightness";
            private CharSequence alpha = "Alpha";
            private CharSequence apply = "Apply";
            private CharSequence cancel = "Cancel";

            private Builder() {}

            /**
             * Sets the picker title.
             *
             * @param title title or translation key
             * @return this builder
             */
            public @NotNull Builder title(@NotNull CharSequence title) {
                this.title = title;
                return this;
            }

            /**
             * Sets the brightness label.
             *
             * @param brightness label or translation key
             * @return this builder
             */
            public @NotNull Builder brightness(@NotNull CharSequence brightness) {
                this.brightness = brightness;
                return this;
            }

            /**
             * Sets the alpha label.
             *
             * @param alpha label or translation key
             * @return this builder
             */
            public @NotNull Builder alpha(@NotNull CharSequence alpha) {
                this.alpha = alpha;
                return this;
            }

            /**
             * Sets the apply button label.
             *
             * @param apply label or translation key
             * @return this builder
             */
            public @NotNull Builder apply(@NotNull CharSequence apply) {
                this.apply = apply;
                return this;
            }

            /**
             * Sets the cancel button label.
             *
             * @param cancel label or translation key
             * @return this builder
             */
            public @NotNull Builder cancel(@NotNull CharSequence cancel) {
                this.cancel = cancel;
                return this;
            }

            /**
             * Resolves every label through the current language table.
             *
             * @return the labels
             */
            public @NotNull Labels build() {
                return new Labels(
                        MuiLocalization.resolve(this.title),
                        MuiLocalization.resolve(this.brightness),
                        MuiLocalization.resolve(this.alpha),
                        MuiLocalization.resolve(this.apply),
                        MuiLocalization.resolve(this.cancel));
            }
        }
    }

    /**
     * Optional features of the embedded picker. The defaults reproduce the legacy layout.
     *
     * @param alpha   whether the alpha bar is shown
     * @param hex     whether the hex field is shown
     * @param presets preset swatches
     * @param recent  initial recent colors
     */
    public record Options(boolean alpha, boolean hex, int[] presets, List<Integer> recent) {
        /**
         * Returns the legacy behaviour: no hex field, no swatches, alpha enabled.
         *
         * @return the default options
         */
        public static @NotNull Options defaults() {
            return new Options(true, false, new int[0], List.of());
        }

        /**
         * Starts an options builder.
         *
         * @return a new builder
         */
        public static @NotNull Builder builder() {
            return new Builder();
        }

        private boolean extras() {
            return !this.alpha || this.hex || this.presets.length > 0 || !this.recent.isEmpty();
        }

        /**
         * Mutable options builder.
         */
        public static final class Builder {
            private boolean alpha = true;
            private boolean hex;
            private int[] presets = new int[0];
            private List<Integer> recent = List.of();

            private Builder() {}

            /**
             * Enables or disables the alpha bar.
             *
             * @param alpha {@code false} to hide alpha
             * @return this builder
             */
            public @NotNull Builder alpha(boolean alpha) {
                this.alpha = alpha;
                return this;
            }

            /**
             * Enables or disables the hex field.
             *
             * @param hex {@code true} to show the hex field
             * @return this builder
             */
            public @NotNull Builder hex(boolean hex) {
                this.hex = hex;
                return this;
            }

            /**
             * Sets the preset swatches.
             *
             * @param presets ARGB colors
             * @return this builder
             */
            public @NotNull Builder presets(int @Nullable [] presets) {
                this.presets = presets == null ? new int[0] : presets.clone();
                return this;
            }

            /**
             * Sets the initial recent colors.
             *
             * @param recent ARGB colors
             * @return this builder
             */
            public @NotNull Builder recent(@Nullable List<Integer> recent) {
                this.recent = recent == null ? List.of() : List.copyOf(recent);
                return this;
            }

            /**
             * Builds the options.
             *
             * @return the options
             */
            public @NotNull Options build() {
                return new Options(this.alpha, this.hex, this.presets, this.recent);
            }
        }
    }

    /**
     * Receives the selected color.
     */
    @FunctionalInterface
    public interface Listener {
        /**
         * Called when the user confirms a color.
         *
         * @param argb selected ARGB color
         */
        void onPick(int argb);
    }

    private final MuiTheme theme;
    private final Listener listener;
    private final @Nullable MuiColorPicker picker;

    private final @Nullable MuiColorWheel wheel;
    private final @Nullable MuiColorSlider brightnessBar;
    private final @Nullable MuiColorSlider alphaBar;
    private final @Nullable View swatch;
    private final @Nullable TextView hexLabel;

    private float hue;
    private float saturation;
    private float value;
    private int alpha;

    /**
     * Creates a color picker overlay with the legacy layout.
     *
     * @param context  the screen context
     * @param theme    visual theme
     * @param argb     initial ARGB color
     * @param labels   localized labels
     * @param listener pick callback
     */
    public MuiColorPickerOverlay(@NotNull Context context, @NotNull MuiTheme theme, int argb, @NotNull Labels labels, @NotNull Listener listener) {
        this(context, theme, argb, labels, Options.defaults(), listener);
    }

    /**
     * Creates a color picker overlay.
     *
     * @param context  the screen context
     * @param theme    visual theme
     * @param argb     initial ARGB color
     * @param labels   localized labels
     * @param options  optional picker features
     * @param listener pick callback
     */
    public MuiColorPickerOverlay(@NotNull Context context, @NotNull MuiTheme theme, int argb, @NotNull Labels labels, @NotNull Options options, @NotNull Listener listener) {
        super(context);
        this.theme = theme;
        this.listener = listener;

        this.alpha = (argb >>> 24) & 0xFF;
        float[] hsb = Color.RGBtoHSB((argb >> 16) & 0xFF, (argb >> 8) & 0xFF, argb & 0xFF, null);
        this.hue = hsb[0];
        this.saturation = hsb[1];
        this.value = hsb[2];

        this.setBackground(new ColorDrawable(0xF2090A0F));
        this.setClickable(true);

        int padding = MuiControls.dp(context, 20);
        LinearLayout column = new LinearLayout(context);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(padding, padding, padding, padding);
        this.addView(column, new FrameLayout.LayoutParams(MuiControls.MATCH, MuiControls.MATCH));

        column.addView(MuiControls.heading(context, this.theme, labels.title(), 18, this.theme.onSurface()), MuiControls.wrap());

        if (options.extras()) {
            MuiColorPicker picker = new MuiColorPicker(context, theme, argb)
                    .alpha(options.alpha())
                    .hexVisible(options.hex())
                    .presets(options.presets())
                    .recent(options.recent());
            LinearLayout.LayoutParams pickerParams = new LinearLayout.LayoutParams(MuiControls.MATCH, 0, 1.0F);
            pickerParams.topMargin = MuiControls.dp(context, 12);
            column.addView(picker, pickerParams);

            this.picker = picker;
            this.wheel = null;
            this.brightnessBar = null;
            this.alphaBar = null;
            this.swatch = null;
            this.hexLabel = null;
        } else {
            this.picker = null;

            this.wheel = new MuiColorWheel(context);
            this.wheel.setListener((h, s) -> {
                this.hue = h;
                this.saturation = s;
                this.refresh();
            });
            LinearLayout.LayoutParams wheelParams = new LinearLayout.LayoutParams(MuiControls.MATCH, 0, 1.0F);
            wheelParams.topMargin = MuiControls.dp(context, 12);
            column.addView(this.wheel, wheelParams);

            column.addView(this.caption(labels.brightness()), this.captionParams());
            this.brightnessBar = new MuiColorSlider(context);
            this.brightnessBar.setListener(fraction -> {
                this.value = 1.0F - fraction;
                this.refresh();
            });
            column.addView(this.brightnessBar, this.barParams(18));

            column.addView(this.caption(labels.alpha()), this.captionParams());
            this.alphaBar = new MuiColorSlider(context);
            this.alphaBar.setListener(fraction -> {
                this.alpha = Math.round(fraction * 255.0F);
                this.refresh();
            });
            column.addView(this.alphaBar, this.barParams(18));

            LinearLayout footer = MuiControls.row(context);
            this.swatch = new View(context);
            footer.addView(this.swatch, new LinearLayout.LayoutParams(
                    MuiControls.dp(context, 26), MuiControls.dp(context, 26)));
            this.hexLabel = MuiControls.text(context, this.theme, "", 12, this.theme.onSurfaceVariant());
            LinearLayout.LayoutParams hexParams = new LinearLayout.LayoutParams(0, MuiControls.WRAP, 1.0F);
            hexParams.setMargins(MuiControls.dp(context, 12), 0, 0, 0);
            footer.addView(this.hexLabel, hexParams);
            column.addView(footer, MuiControls.fill());

            this.refresh();
        }

        LinearLayout buttons = new LinearLayout(context);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams buttonsParams = MuiControls.fill();
        buttonsParams.topMargin = MuiControls.dp(context, 10);
        column.addView(buttons, buttonsParams);

        LinearLayout.LayoutParams cancelParams = MuiControls.wrap();
        cancelParams.setMargins(0, 0, MuiControls.dp(context, 8), 0);
        buttons.addView(MuiControls.button(context, this.theme, labels.cancel(), true, view -> this.dismiss()), cancelParams);
        buttons.addView(MuiControls.button(context, this.theme, labels.apply(), false, view -> this.confirm()), MuiControls.wrap());

        float offset = MuiControls.dp(this.getContext(), 10);
        this.setTranslationY(offset);
        this.post(() -> {
            ValueAnimator animator = ValueAnimator.ofFloat(0.0F, 1.0F);
            animator.setDuration(160L);
            animator.setInterpolator(MotionEasingUtils.MOTION_EASING_STANDARD_DECELERATE);
            animator.addUpdateListener(animation -> this.setTranslationY(offset * (1.0F - (Float) animation.getAnimatedValue())));
            animator.addListener(new AnimatorListener() {
                @Override
                public void onAnimationEnd(@NotNull Animator animation) {
                    MuiColorPickerOverlay.this.setTranslationY(0.0F);
                }
            });
            animator.start();
        });
    }

    private @NotNull TextView caption(@NotNull CharSequence text) {
        return MuiControls.text(this.getContext(), this.theme, text, 11, this.theme.onSurfaceVariant());
    }

    private @NotNull LinearLayout.LayoutParams captionParams() {
        LinearLayout.LayoutParams params = MuiControls.wrap();
        params.setMargins(0, MuiControls.dp(this.getContext(), 14), 0, MuiControls.dp(this.getContext(), 4));
        return params;
    }

    private @NotNull LinearLayout.LayoutParams barParams(int heightDp) {
        return new LinearLayout.LayoutParams(MuiControls.MATCH, MuiControls.dp(this.getContext(), heightDp));
    }

    private int currentArgb() {
        MuiColorPicker picker = this.picker;
        if (picker != null) return picker.color();

        int rgb = Color.HSBtoRGB(this.hue, this.saturation, this.value);
        return this.alpha << 24 | rgb & 0xFFFFFF;
    }

    private int pureColor() {
        return 0xFF000000 | Color.HSBtoRGB(this.hue, this.saturation, 1.0F) & 0xFFFFFF;
    }

    private void refresh() {
        MuiColorWheel wheel = this.wheel;
        MuiColorSlider brightnessBar = this.brightnessBar;
        MuiColorSlider alphaBar = this.alphaBar;
        if (wheel == null || brightnessBar == null || alphaBar == null) return;

        wheel.setState(this.hue, this.saturation, this.value);
        brightnessBar.setColors(this.pureColor(), 0xFF000000);
        brightnessBar.setFraction(1.0F - this.value);
        alphaBar.setColors(this.currentArgb() & 0x00FFFFFF, 0xFF000000 | this.currentArgb() & 0xFFFFFF);
        alphaBar.setFraction(this.alpha / 255.0F);

        int argb = this.currentArgb();
        View swatch = this.swatch;
        TextView hexLabel = this.hexLabel;
        if (swatch != null) swatch.setBackground(this.coloredRoundRect(argb));
        if (hexLabel != null) hexLabel.setText(String.format(Locale.ROOT, "#%08X", argb));
    }

    private @NotNull ShapeDrawable coloredRoundRect(int argb) {
        ShapeDrawable drawable = new ShapeDrawable();
        drawable.setCornerRadius(MuiControls.dp(this.getContext(), 6));
        drawable.setColor(argb);
        drawable.setStroke(Math.max(1, MuiControls.dp(this.getContext(), 1)), ColorStateList.modulateColor(0xFFFFFFFF, 0.25F));
        return drawable;
    }

    private void confirm() {
        int argb = this.currentArgb();
        this.dismiss();
        this.listener.onPick(argb);
    }

    private void dismiss() {
        ViewGroup parent = (ViewGroup) this.getParent();
        if (parent != null) parent.removeView(this);
    }
}
