package me.kall.narutoui.mui.widget;

import icyllis.modernui.core.Context;
import icyllis.modernui.graphics.drawable.ShapeDrawable;
import icyllis.modernui.view.Gravity;
import icyllis.modernui.view.View;
import icyllis.modernui.widget.LinearLayout;
import icyllis.modernui.widget.TextView;
import me.kall.narutoui.mui.color.MuiColorMath;
import me.kall.narutoui.mui.color.MuiHudPalette;
import me.kall.narutoui.mui.layout.MuiControls;
import org.jetbrains.annotations.NotNull;

/**
 * Miniature HUD card used as the artwork of an overlay theme card.
 * <p>
 * Unlike {@link MuiSchemeSwatch}, which previews a settings screen, this paints the metric rows the
 * HUD actually shows: a label, a value and a unit per line, with the scheme's own accent bar, panel
 * color and border.
 * <p>
 * The preview is deliberately static: it shows the candidate palette exactly as it will be drawn,
 * without borrowing the shimmer ramp of the currently selected theme.
 */
public final class MuiHudPreview extends LinearLayout {
    /**
     * Creates a preview for one palette.
     *
     * @param context the screen context
     * @param palette the candidate palette
     */
    public MuiHudPreview(@NotNull Context context, @NotNull MuiHudPalette palette) {
        super(context);
        this.setOrientation(HORIZONTAL);
        this.setGravity(Gravity.CENTER_VERTICAL);
        this.setMinimumHeight(MuiControls.dp(context, 76));

        ShapeDrawable background = new ShapeDrawable();
        background.setCornerRadius(MuiControls.dp(context, 7));
        background.setColor(palette.backplane());
        background.setStroke(Math.max(1, MuiControls.dp(context, 1)), palette.border());
        this.setBackground(background);

        if (palette.hasAccent()) {
            View accent = bar(context, palette.accent(), 2);
            LinearLayout.LayoutParams accentParams = new LinearLayout.LayoutParams(MuiControls.dp(context, 3), MuiControls.dp(context, 60));
            accentParams.leftMargin = MuiControls.dp(context, 4);
            accentParams.rightMargin = MuiControls.dp(context, 6);
            this.addView(accent, accentParams);
        }

        LinearLayout content = new LinearLayout(context);
        content.setOrientation(VERTICAL);
        content.setPadding(MuiControls.dp(context, 8), MuiControls.dp(context, 6), MuiControls.dp(context, 8), MuiControls.dp(context, 6));

        int ramColor = MuiColorMath.opaque(palette.hasAccent() ? palette.warn() : palette.normal());
        content.addView(field(context, palette, "FPS", "144", "fps", MuiColorMath.opaque(palette.normal())), rowParams(context));
        content.addView(separator(context, MuiColorMath.opaque(palette.separator())), separatorParams(context));
        content.addView(field(context, palette, "GC", "12", "ms", MuiColorMath.opaque(palette.normal())), rowParams(context));
        content.addView(separator(context, MuiColorMath.opaque(palette.separator())), separatorParams(context));
        content.addView(field(context, palette, "RAM", "62", "%", ramColor), rowParams(context));

        this.addView(content, new LinearLayout.LayoutParams(0, MuiControls.WRAP, 1.0F));
    }

    private static @NotNull View field(
            @NotNull Context context,
            @NotNull MuiHudPalette palette,
            @NotNull String label,
            @NotNull String value,
            @NotNull String unit,
            int valueColor
    ) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        row.addView(text(context, label, 9, MuiColorMath.opaque(palette.label())), MuiControls.wrap());

        LinearLayout.LayoutParams valueParams = MuiControls.wrap();
        valueParams.leftMargin = MuiControls.dp(context, 5);
        row.addView(text(context, value, 11, valueColor), valueParams);

        LinearLayout.LayoutParams unitParams = MuiControls.wrap();
        unitParams.leftMargin = MuiControls.dp(context, 2);
        row.addView(text(context, unit, 8, MuiColorMath.opaque(palette.unit())), unitParams);

        return row;
    }

    private static @NotNull TextView text(@NotNull Context context, @NotNull String text, float size, int color) {
        TextView view = new TextView(context);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(color);
        return view;
    }

    private static @NotNull View bar(@NotNull Context context, int color, int cornerRadiusDp) {
        View bar = new View(context);
        ShapeDrawable background = new ShapeDrawable();
        background.setCornerRadius(MuiControls.dp(context, cornerRadiusDp));
        background.setColor(color);
        bar.setBackground(background);
        return bar;
    }

    private static @NotNull View separator(@NotNull Context context, int color) {
        return bar(context, color, 0);
    }

    private static @NotNull LinearLayout.LayoutParams separatorParams(@NotNull Context context) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(MuiControls.MATCH, Math.max(1, MuiControls.dp(context, 1)));
        params.topMargin = MuiControls.dp(context, 2);
        params.bottomMargin = MuiControls.dp(context, 2);
        return params;
    }

    private static @NotNull LinearLayout.LayoutParams rowParams(@NotNull Context context) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(MuiControls.MATCH, MuiControls.WRAP);
        params.topMargin = MuiControls.dp(context, 2);
        params.bottomMargin = MuiControls.dp(context, 2);
        return params;
    }
}
