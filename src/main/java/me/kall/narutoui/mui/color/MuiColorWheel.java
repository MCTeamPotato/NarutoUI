package me.kall.narutoui.mui.color;

import icyllis.modernui.core.Context;
import icyllis.modernui.graphics.Canvas;
import icyllis.modernui.graphics.Paint;
import icyllis.modernui.graphics.RadialGradient;
import icyllis.modernui.graphics.Shader;
import icyllis.modernui.view.MotionEvent;
import icyllis.modernui.view.View;
import icyllis.modernui.view.ViewParent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.awt.Color;

/**
 * The hue/saturation wheel shared by {@code MuiColorPicker} and the legacy color overlay.
 * <p>
 * The wheel paints a hue pie chart, overlays a white radial gradient for saturation and dims the
 * whole disc when the value is below one. Dragging reports the hue and saturation under the pointer;
 * the value is supplied by the caller so the same wheel renders any brightness.
 */
public final class MuiColorWheel extends View {
    /**
     * Receives the hue and saturation under the pointer.
     */
    @FunctionalInterface
    public interface Listener {
        /**
         * Called while the pointer is down.
         *
         * @param hue        hue in {@code 0..1}
         * @param saturation saturation in {@code 0..1}
         */
        void onPick(float hue, float saturation);

        /**
         * Called when the pointer is released, so callers can commit the final color once.
         */
        default void onRelease() {}
    }

    private static final float WHEEL_PADDING = 6.0F;
    private static final int HUE_SLICES = 180;

    private final Paint shaderPaint = new Paint();
    private final Paint solidPaint = new Paint();
    private @Nullable RadialGradient saturationShader;
    private float shaderCenterX;
    private float shaderCenterY;
    private float shaderRadius;

    private float hue;
    private float saturation;
    private float value = 1.0F;
    private @Nullable Listener listener;

    /**
     * Creates a wheel.
     *
     * @param context the screen context
     */
    public MuiColorWheel(@NotNull Context context) {
        super(context);
        this.solidPaint.setAntiAlias(true);
        this.shaderPaint.setAntiAlias(true);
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
     * Updates the rendered state.
     *
     * @param hue        hue in {@code 0..1}
     * @param saturation saturation in {@code 0..1}
     * @param value      brightness in {@code 0..1}
     */
    public void setState(float hue, float saturation, float value) {
        this.hue = hue;
        this.saturation = saturation;
        this.value = value;
        this.invalidate();
    }

    private float radius() {
        return Math.min(this.getWidth(), this.getHeight()) / 2.0F - this.dp(WHEEL_PADDING);
    }

    private void ensureShaders(float cx, float cy, float radius) {
        if (this.saturationShader != null && cx == this.shaderCenterX && cy == this.shaderCenterY && radius == this.shaderRadius) {
            return;
        }

        this.shaderCenterX = cx;
        this.shaderCenterY = cy;
        this.shaderRadius = radius;
        this.saturationShader = new RadialGradient(cx, cy, Math.max(1.0F, radius), 0xFFFFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP, null);
    }

    @Override
    protected void onDraw(@NotNull Canvas canvas) {
        float radius = this.radius();
        if (radius <= 0.0F) return;

        float cx = this.getWidth() / 2.0F;
        float cy = this.getHeight() / 2.0F;
        this.ensureShaders(cx, cy, radius);

        float sweep = 360.0F / HUE_SLICES;
        for (int i = 0; i < HUE_SLICES; i++) {
            this.solidPaint.setColor(0xFF000000 | Color.HSBtoRGB(i / (float) HUE_SLICES, 1.0F, 1.0F) & 0xFFFFFF);
            canvas.drawPie(cx, cy, radius, i * sweep, sweep + 0.5F, this.solidPaint);
        }

        this.shaderPaint.setShader(this.saturationShader);
        canvas.drawCircle(cx, cy, radius, this.shaderPaint);

        if (this.value < 1.0F) {
            this.solidPaint.setColor(Math.round((1.0F - this.value) * 255.0F) << 24);
            canvas.drawCircle(cx, cy, radius, this.solidPaint);
        }

        double angle = this.hue * Math.PI * 2.0D;
        float indicatorX = cx + (float) Math.cos(angle) * this.saturation * radius;
        float indicatorY = cy + (float) Math.sin(angle) * this.saturation * radius;

        this.solidPaint.setStyle(Paint.STROKE);
        this.solidPaint.setStrokeWidth(this.dp(2.0F));
        this.solidPaint.setColor(0xFF000000);
        canvas.drawCircle(indicatorX, indicatorY, this.dp(7.0F), this.solidPaint);
        this.solidPaint.setColor(0xFFFFFFFF);
        canvas.drawCircle(indicatorX, indicatorY, this.dp(5.0F), this.solidPaint);
        this.solidPaint.setStyle(Paint.FILL);
    }

    @Override
    public boolean onTouchEvent(@NotNull MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                // The picker usually sits inside a ScrollView (quick panel, editor detail pane).
                // Without this the parent steals the first vertical drag and scrolls instead of
                // tracking the wheel.
                this.disallowParentScroll(true);
                float radius = Math.max(1.0F, this.radius());
                float dx = event.getX() - this.getWidth() / 2.0F;
                float dy = event.getY() - this.getHeight() / 2.0F;
                float distance = (float) Math.sqrt(dx * dx + dy * dy);
                float newSaturation = Math.min(1.0F, distance / radius);

                float newHue = this.hue;
                if (distance > 1.0E-4F) {
                    float degrees = (float) Math.toDegrees(Math.atan2(dy, dx));
                    if (degrees < 0.0F) degrees += 360.0F;
                    newHue = degrees / 360.0F;
                }
                if (this.listener != null) this.listener.onPick(newHue, newSaturation);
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
     * Keeps the surrounding scroll container from stealing a drag that started on the wheel.
     *
     * @param disallow {@code true} while the pointer is down
     */
    private void disallowParentScroll(boolean disallow) {
        ViewParent parent = this.getParent();
        if (parent != null) parent.requestDisallowInterceptTouchEvent(disallow);
    }
}