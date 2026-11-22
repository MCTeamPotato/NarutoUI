package me.kall.narutoui.mui.widget;

import icyllis.modernui.core.Context;
import icyllis.modernui.graphics.Canvas;
import icyllis.modernui.graphics.Paint;
import icyllis.modernui.view.View;
import me.kall.narutoui.mui.color.MuiThemePalette;
import me.kall.narutoui.mui.layout.MuiControls;
import me.kall.narutoui.mui.theme.MuiTheme;
import org.jetbrains.annotations.NotNull;

/**
 * Miniature settings panel used as the artwork of a color-scheme card.
 * <p>
 * The preview paints the candidate's own surface, card, accent and text colors, so picking a
 * scheme is a visual decision instead of reading ids. It is deliberately static: the swatch never
 * borrows the active theme's shimmer, otherwise every card would be tinted by the current choice.
 * <p>
 * This is the default artwork of {@link me.kall.narutoui.mui.choice.MuiThemePicker}, and the shared
 * implementation for mods that build their own choice grid around {@code MuiOption}.
 */
public final class MuiSchemeSwatch extends View {
    private final MuiThemePalette palette;
    private final Paint paint = new Paint();

    private MuiSchemeSwatch(@NotNull Context context, @NotNull MuiThemePalette palette) {
        super(context);
        this.palette = palette;
        this.paint.setAntiAlias(true);
        this.setMinimumHeight(MuiControls.dp(context, 56));
        this.setClickable(false);
    }

    /**
     * Builds a swatch for one palette.
     *
     * @param context screen context
     * @param palette candidate palette
     * @return the preview view
     */
    public static @NotNull View of(@NotNull Context context, @NotNull MuiThemePalette palette) {
        return new MuiSchemeSwatch(context, palette);
    }

    /**
     * Builds a swatch for one theme.
     *
     * @param context screen context
     * @param theme   candidate theme
     * @return the preview view
     */
    public static @NotNull View of(@NotNull Context context, @NotNull MuiTheme theme) {
        return new MuiSchemeSwatch(context, theme.toPalette());
    }

    /**
     * Builds a swatch for the host Modern UI theme.
     *
     * @param context screen context
     * @return the preview view
     */
    public static @NotNull View modern(@NotNull Context context) {
        return new MuiSchemeSwatch(context, MuiTheme.modern(context).toPalette());
    }

    @Override
    protected void onDraw(@NotNull Canvas canvas) {
        int width = this.getWidth();
        int height = this.getHeight();
        if (width <= 0 || height <= 0) {
            return;
        }

        Context context = this.getContext();
        int inset = MuiControls.dp(context, 6);
        int accentWidth = MuiControls.dp(context, 6);
        int lineLeft = inset + MuiControls.dp(context, 18);
        int lineRight = width - inset - MuiControls.dp(context, 10);
        float panelRadius = MuiControls.dp(context, 4);

        this.paint.setColor(this.palette.surface());
        canvas.drawRect(0.0F, 0.0F, width, height, this.paint);

        this.paint.setColor(this.palette.surfaceLow());
        canvas.drawRoundRect(inset, inset, width - inset, height - inset, panelRadius, this.paint);

        this.paint.setColor(this.palette.primary());
        canvas.drawRoundRect(inset + MuiControls.dp(context, 6), inset + MuiControls.dp(context, 6),
                inset + MuiControls.dp(context, 6) + accentWidth, height - inset - MuiControls.dp(context, 6),
                MuiControls.dp(context, 3), this.paint);

        this.paint.setColor(this.palette.onSurface());
        canvas.drawRoundRect(lineLeft, inset + MuiControls.dp(context, 8),
                Math.max(lineLeft, lineRight), inset + MuiControls.dp(context, 12),
                MuiControls.dp(context, 2), this.paint);

        this.paint.setColor(this.palette.onSurfaceVariant());
        canvas.drawRoundRect(lineLeft, inset + MuiControls.dp(context, 17),
                Math.max(lineLeft, width - inset - MuiControls.dp(context, 24)),
                inset + MuiControls.dp(context, 20), MuiControls.dp(context, 2), this.paint);

        this.paint.setColor(this.palette.surfaceHigh());
        canvas.drawRoundRect(lineLeft, inset + MuiControls.dp(context, 27),
                Math.max(lineLeft, width - inset - MuiControls.dp(context, 30)),
                height - inset - MuiControls.dp(context, 6), MuiControls.dp(context, 3), this.paint);
    }
}
