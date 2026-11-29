package me.kall.narutoui.mui.color;

import icyllis.modernui.core.Context;
import icyllis.modernui.graphics.Canvas;
import icyllis.modernui.graphics.LinearGradient;
import icyllis.modernui.graphics.Paint;
import icyllis.modernui.graphics.Shader;
import icyllis.modernui.view.MotionEvent;
import icyllis.modernui.view.View;
import icyllis.modernui.view.ViewParent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A horizontal gradient bar with a draggable position indicator.
 * <p>
 * The same view backs the brightness bar, the alpha bar and the falloff preview of the color
 * picker. The gradient runs from the left color to the right color; the reported fraction is the
 * horizontal position in {@code 0..1}.
 */
public final class MuiColorSlider extends View {
    /**
     * Receives the dragged position.
     */
    @FunctionalInterface
    public interface Listener {
        /**
         * Called while the pointer is down.
         *
         * @param fraction position in {@code 0..1}
         */
        void onFraction(float fraction);

        /**
         * Called when the pointer is released, so callers can commit the final value once.
         */
        default void onRelease() {}
    }

    private final Paint shaderPaint = new Paint();
    private final Paint linePaint = new Paint();
    private int startColor = 0xFF000000;
    private int endColor = 0xFFFFFFFF;
    private float fraction;
    private @Nullable Listener listener;
    private @Nullable LinearGradient shader;
    private int shaderWidth;
    private int shaderStart;
    private int shaderEnd;

    /**
     * Creates a gradient bar.
     *
     * @param context the screen context
     */
    public MuiColorSlider(@NotNull Context context) {
        super(context);
        this.shaderPaint.setAntiAlias(true);
        this.linePaint.setAntiAlias(true);
        this.setClickable(true);
    }

    /**
     * Replaces the drag listener.
     *
     * @param listener the listener, or {@code null}
     */
    public void setListener(@Nullable Listener listener) {
        this.listener = listener;
    }

    /**
     * Sets the gradient end points.
     *
     * @param startColor left color
     * @param endColor   right color
     */
    public void setColors(int startColor, int endColor) {
        this.startColor = startColor;
        this.endColor = endColor;
        this.shader = null;
        this.invalidate();
    }

    /**
     * Moves the indicator without firing the listener.
     *
     * @param fraction position in {@code 0..1}
     */
    public void setFraction(float fraction) {
        this.fraction = Math.max(0.0F, Math.min(1.0F, fraction));
        this.invalidate();
    }

    private void ensureShader(int width) {
        if (this.shader != null && width == this.shaderWidth && this.startColor == this.shaderStart && this.endColor == this.shaderEnd) {
            return;
        }

        this.shaderWidth = width;
        this.shaderStart = this.startColor;
        this.shaderEnd = this.endColor;
        this.shader = new LinearGradient(0.0F, 0.0F, Math.max(1, width), 0.0F, this.startColor, this.endColor, Shader.TileMode.CLAMP, null);
    }

    @Override
    protected void onDraw(@NotNull Canvas canvas) {
        int width = this.getWidth();
        int height = this.getHeight();
        if (width <= 0 || height <= 0) return;

        this.ensureShader(width);
        this.shaderPaint.setShader(this.shader);
        canvas.drawRect(0.0F, 0.0F, width, height, this.shaderPaint);

        float x = this.fraction * width;
        this.linePaint.setStyle(Paint.STROKE);
        this.linePaint.setStrokeWidth(this.dp(2.0F));
        this.linePaint.setColor(0xFF000000);
        canvas.drawLine(x, 0.0F, x, height, this.linePaint);
        this.linePaint.setStrokeWidth(this.dp(1.0F));
        this.linePaint.setColor(0xFFFFFFFF);
        canvas.drawLine(x, 0.0F, x, height, this.linePaint);
    }

    @Override
    public boolean onTouchEvent(@NotNull MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                this.disallowParentScroll(true);
                float fraction = Math.max(0.0F, Math.min(1.0F, event.getX() / Math.max(1.0F, this.getWidth())));
                if (this.listener != null) this.listener.onFraction(fraction);
                return true;
            }
            case MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                this.disallowParentScroll(false);
                if (this.listener != null) this.listener.onRelease();
                return true;
            }
            default -> {
                return super.onTouchEvent(event);
            }
        }
    }

    /**
     * Keeps the surrounding scroll container from stealing a drag that started on the bar.
     *
     * @param disallow {@code true} while the pointer is down
     */
    private void disallowParentScroll(boolean disallow) {
        ViewParent parent = this.getParent();
        if (parent != null) parent.requestDisallowInterceptTouchEvent(disallow);
    }
}