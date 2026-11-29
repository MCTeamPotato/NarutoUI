package me.kall.narutoui.mui.widget;

import icyllis.modernui.core.Context;
import icyllis.modernui.view.Gravity;
import icyllis.modernui.widget.LinearLayout;
import me.kall.narutoui.mui.layout.MuiControls;
import me.kall.narutoui.mui.theme.MuiTheme;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * A row of selectable chips backed by a set of options.
 * <p>
 * Single-select mode behaves like a segmented filter; multi-select mode toggles each chip. Setting
 * the selection programmatically never fires the change callback, so a screen can restore its filter
 * state on rebuild without re-running the query.
 *
 * @param <T> option type
 */
public final class MuiChipGroup<T> extends LinearLayout {
    private final Context context;
    private final MuiTheme theme;
    private final Map<T, MuiChip> chips = new LinkedHashMap<>();
    private final Set<T> selected = new LinkedHashSet<>();

    private List<T> options = List.of();
    private Function<T, CharSequence> labels = String::valueOf;
    private boolean multi;
    private @Nullable Consumer<Set<T>> onChanged;

    /**
     * Creates an empty chip group.
     *
     * @param context the screen context
     * @param theme   active theme
     */
    public MuiChipGroup(@NotNull Context context, @NotNull MuiTheme theme) {
        super(context);
        this.context = context;
        this.theme = theme;
        this.setOrientation(HORIZONTAL);
        this.setGravity(Gravity.CENTER_VERTICAL);
    }

    /**
     * Replaces the options and rebuilds the chips.
     *
     * @param options the options
     * @param labels  label function, resolved through the language table
     * @return this group, for chaining
     */
    public @NotNull MuiChipGroup<T> options(@NotNull List<T> options, @NotNull Function<T, CharSequence> labels) {
        this.options = List.copyOf(options);
        this.labels = labels;
        this.rebuild();
        return this;
    }

    /**
     * Switches between single and multiple selection. Existing selections are reduced to the first
     * option in single mode.
     *
     * @param multi {@code true} for multiple selection
     * @return this group, for chaining
     */
    public @NotNull MuiChipGroup<T> multi(boolean multi) {
        this.multi = multi;
        if (!multi && this.selected.size() > 1) {
            T first = this.selected.iterator().next();
            this.selected.clear();
            if (first != null) this.selected.add(first);
        }
        this.applySelection();
        return this;
    }

    /**
     * Selects one option without firing the callback.
     *
     * @param option the option, or {@code null} to clear the selection
     * @return this group, for chaining
     */
    public @NotNull MuiChipGroup<T> selected(@Nullable T option) {
        this.selected.clear();
        if (option != null) this.selected.add(option);
        this.applySelection();
        return this;
    }

    /**
     * Replaces the selection without firing the callback.
     *
     * @param options the selected options
     * @return this group, for chaining
     */
    public @NotNull MuiChipGroup<T> selected(@NotNull Collection<T> options) {
        this.selected.clear();
        this.selected.addAll(options);
        if (!this.multi && this.selected.size() > 1) {
            T first = this.selected.iterator().next();
            this.selected.clear();
            if (first != null) this.selected.add(first);
        }
        this.applySelection();
        return this;
    }

    /**
     * Returns the current selection.
     *
     * @return an immutable copy
     */
    public @NotNull Set<T> selection() {
        return Set.copyOf(this.selected);
    }

    /**
     * Registers the change callback.
     *
     * @param listener the listener, or {@code null}
     * @return this group, for chaining
     */
    public @NotNull MuiChipGroup<T> onChanged(@Nullable Consumer<Set<T>> listener) {
        this.onChanged = listener;
        return this;
    }

    private void rebuild() {
        this.removeAllViews();
        this.chips.clear();

        for (T option : this.options) {
            MuiChip chip = new MuiChip(this.context, this.theme, this.labels.apply(option), false);
            chip.setOnClickListener(view -> this.toggle(option));
            this.chips.put(option, chip);

            LinearLayout.LayoutParams params = MuiControls.wrap();
            params.setMargins(0, 0, MuiControls.dp(this.context, 6), 0);
            this.addView(chip, params);
        }
        this.applySelection();
    }

    private void toggle(@NotNull T option) {
        if (this.multi) {
            if (!this.selected.remove(option)) this.selected.add(option);
        } else {
            this.selected.clear();
            this.selected.add(option);
        }

        this.applySelection();
        if (this.onChanged != null) this.onChanged.accept(Set.copyOf(this.selected));
    }

    private void applySelection() {
        List<T> copy = new ArrayList<>(this.chips.keySet());
        for (T option : copy) {
            MuiChip chip = this.chips.get(option);
            if (chip != null) chip.checked(this.selected.contains(option));
        }
    }
}
