package me.kall.narutoui.mui.widget;

import icyllis.modernui.core.Context;
import icyllis.modernui.view.Gravity;
import icyllis.modernui.view.View;
import icyllis.modernui.view.ViewGroup;
import icyllis.modernui.widget.FrameLayout;
import icyllis.modernui.widget.LinearLayout;
import icyllis.modernui.widget.TextView;
import me.kall.narutoui.mui.layout.MuiControls;
import me.kall.narutoui.mui.theme.MuiTheme;
import me.kall.narutoui.mui.util.MuiLocalization;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Two-pane master/detail container.
 * <p>
 * The master pane keeps a fixed share of the width (about 4:6 by default) and the detail pane
 * takes the rest. When the window is narrower than {@link #minWidth(int)}, the panes stack
 * vertically instead, which keeps both usable on small GUI scales.
 */
public final class MuiMasterDetail extends LinearLayout {
    private static final float DEFAULT_RATIO = 0.42F;
    private static final int DEFAULT_MIN_WIDTH_DP = 520;

    private final Context context;
    private final FrameLayout masterFrame;
    private final FrameLayout detailFrame;
    private final TextView emptyLabel;

    private float ratio = DEFAULT_RATIO;
    private int minWidthDp = DEFAULT_MIN_WIDTH_DP;
    private boolean stacked;

    /**
     * Creates a master/detail container.
     *
     * @param context the screen context
     * @param theme   active theme
     */
    public MuiMasterDetail(@NotNull Context context, @NotNull MuiTheme theme) {
        super(context);
        this.context = context;
        this.setOrientation(HORIZONTAL);

        this.masterFrame = new FrameLayout(context);
        this.detailFrame = new FrameLayout(context);
        this.addView(this.masterFrame, new LinearLayout.LayoutParams(0, MuiControls.MATCH, this.ratio));
        this.addView(this.detailFrame, new LinearLayout.LayoutParams(0, MuiControls.MATCH, 1.0F - this.ratio));

        this.emptyLabel = MuiControls.text(context, theme, "", 12, theme.onSurfaceVariant());
        this.emptyLabel.setGravity(Gravity.CENTER);
        this.detailFrame.addView(this.emptyLabel, new FrameLayout.LayoutParams(MuiControls.MATCH, MuiControls.MATCH));
    }

    /**
     * Sets the master pane.
     *
     * @param view the pane, or {@code null} to clear
     * @return this container, for chaining
     */
    public @NotNull MuiMasterDetail master(@Nullable View view) {
        this.masterFrame.removeAllViews();
        if (view != null) this.masterFrame.addView(view, new FrameLayout.LayoutParams(MuiControls.MATCH, MuiControls.MATCH));
        return this;
    }

    /**
     * Sets the initial detail pane and hides the empty placeholder.
     *
     * @param view the pane, or {@code null} to show the placeholder
     * @return this container, for chaining
     */
    public @NotNull MuiMasterDetail detail(@Nullable View view) {
        if (view == null) return this.clearDetail();
        return this.showDetail(view);
    }

    /**
     * Shows a detail pane.
     *
     * @param view the pane
     * @return this container, for chaining
     */
    public @NotNull MuiMasterDetail showDetail(@NotNull View view) {
        this.detailFrame.removeAllViews();
        this.detailFrame.addView(view, new FrameLayout.LayoutParams(MuiControls.MATCH, MuiControls.MATCH));
        return this;
    }

    /**
     * Shows the empty placeholder again.
     *
     * @return this container, for chaining
     */
    public @NotNull MuiMasterDetail clearDetail() {
        this.detailFrame.removeAllViews();
        this.detailFrame.addView(this.emptyLabel, new FrameLayout.LayoutParams(MuiControls.MATCH, MuiControls.MATCH));
        return this;
    }

    /**
     * Sets the placeholder text shown when no detail is selected.
     *
     * @param text text or translation key
     * @return this container, for chaining
     */
    public @NotNull MuiMasterDetail emptyDetail(@NotNull CharSequence text) {
        this.emptyLabel.setText(MuiLocalization.resolve(text));
        return this;
    }

    /**
     * Sets the master pane share.
     *
     * @param ratio share in {@code 0.1..0.9}
     * @return this container, for chaining
     */
    public @NotNull MuiMasterDetail ratio(float ratio) {
        this.ratio = Math.max(0.1F, Math.min(0.9F, ratio));
        this.applyWeights();
        return this;
    }

    /**
     * Sets the width below which the panes stack vertically.
     *
     * @param widthDp threshold in DP
     * @return this container, for chaining
     */
    public @NotNull MuiMasterDetail minWidth(int widthDp) {
        this.minWidthDp = Math.max(0, widthDp);
        return this;
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);

        boolean shouldStack = width > 0 && width < MuiControls.dp(this.context, this.minWidthDp);
        if (shouldStack == this.stacked) return;

        this.stacked = shouldStack;
        this.setOrientation(shouldStack ? VERTICAL : HORIZONTAL);
        this.applyWeights();
    }

    private void applyWeights() {
        ViewGroup.LayoutParams masterParams = this.masterFrame.getLayoutParams();
        ViewGroup.LayoutParams detailParams = this.detailFrame.getLayoutParams();

        if (masterParams instanceof LinearLayout.LayoutParams master && detailParams instanceof LinearLayout.LayoutParams detail) {
            if (this.stacked) {
                master.width = MuiControls.MATCH;
                master.height = 0;
                master.weight = 0.45F;
                detail.width = MuiControls.MATCH;
                detail.height = 0;
                detail.weight = 0.55F;
            } else {
                master.width = 0;
                master.height = MuiControls.MATCH;
                master.weight = this.ratio;
                detail.width = 0;
                detail.height = MuiControls.MATCH;
                detail.weight = 1.0F - this.ratio;
            }
            this.masterFrame.setLayoutParams(master);
            this.detailFrame.setLayoutParams(detail);
        }
    }
}
