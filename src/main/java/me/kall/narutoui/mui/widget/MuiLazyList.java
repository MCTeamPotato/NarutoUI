package me.kall.narutoui.mui.widget;

import icyllis.modernui.core.Context;
import icyllis.modernui.graphics.drawable.ColorDrawable;
import icyllis.modernui.view.View;
import icyllis.modernui.view.ViewGroup;
import icyllis.modernui.widget.AdapterView;
import icyllis.modernui.widget.BaseAdapter;
import icyllis.modernui.widget.ListView;
import me.kall.narutoui.mui.layout.MuiControls;
import me.kall.narutoui.mui.theme.MuiTheme;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * A vertical list that creates row views on demand.
 * <p>
 * Rows are recycled by {@link ListView}, so opening a page with hundreds of entries only builds the
 * few visible rows. {@link #refreshRow(Object)} re-binds a single visible row without rebuilding the
 * adapter or resetting the scroll position, which is what the editor needs after a color edit.
 *
 * @param <T> row item type
 */
public final class MuiLazyList<T> extends ListView {
    /**
     * Creates a row view.
     *
     * @param <T> row item type
     */
    @FunctionalInterface
    public interface RowFactory<T> {
        /**
         * Creates an empty row.
         *
         * @param context the screen context
         * @return the row view
         */
        @NotNull View create(@NotNull Context context);
    }

    /**
     * Binds an item to a row view.
     *
     * @param <T> row item type
     */
    @FunctionalInterface
    public interface RowBinder<T> {
        /**
         * Applies the item to the row.
         *
         * @param row      the row view
         * @param item     the item
         * @param selected whether the row is the current selection
         */
        void bind(@NotNull View row, @NotNull T item, boolean selected);
    }

    private final Context context;
    private final RowAdapter adapter = new RowAdapter();

    private List<T> items = List.of();
    private RowFactory<T> rowFactory;
    private RowBinder<T> rowBinder;
    private @Nullable T selected;
    private @Nullable Consumer<T> onRowClicked;

    /**
     * Creates a list.
     *
     * @param context the screen context
     * @param theme   active theme
     */
    public MuiLazyList(@NotNull Context context, @NotNull MuiTheme theme) {
        super(context);
        this.context = context;
        this.setDivider(new ColorDrawable(MuiControls.alpha(theme.outline(), 0.25F)));
        this.setDividerHeight(MuiControls.dp(context, 1));
        this.setAdapter(this.adapter);
        this.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                T item = MuiLazyList.this.itemAt(position);
                if (item == null) return;

                MuiLazyList.this.selected = item;
                MuiLazyList.this.adapter.notifyDataSetChanged();
                if (MuiLazyList.this.onRowClicked != null) MuiLazyList.this.onRowClicked.accept(item);
            }
        });
    }

    /**
     * Sets the row factory. Called only when a row view has to be created.
     *
     * @param factory the factory, or {@code null}
     * @return this list, for chaining
     */
    public @NotNull MuiLazyList<T> rowFactory(@Nullable RowFactory<T> factory) {
        this.rowFactory = factory;
        this.adapter.notifyDataSetChanged();
        return this;
    }

    /**
     * Sets the row binder. Called for every row that becomes visible.
     *
     * @param binder the binder, or {@code null}
     * @return this list, for chaining
     */
    public @NotNull MuiLazyList<T> rowBinder(@Nullable RowBinder<T> binder) {
        this.rowBinder = binder;
        this.adapter.notifyDataSetChanged();
        return this;
    }

    /**
     * Replaces the items.
     *
     * @param items the new items
     * @return this list, for chaining
     */
    public @NotNull MuiLazyList<T> items(@NotNull List<T> items) {
        this.items = List.copyOf(items);
        if (this.selected != null && !this.items.contains(this.selected)) this.selected = null;
        this.adapter.notifyDataSetChanged();
        return this;
    }

    /**
     * Registers the row click callback.
     *
     * @param listener the listener, or {@code null}
     * @return this list, for chaining
     */
    public @NotNull MuiLazyList<T> onRowClicked(@Nullable Consumer<T> listener) {
        this.onRowClicked = listener;
        return this;
    }

    /**
     * Marks an item as selected without firing the click callback.
     *
     * @param item the item, or {@code null}
     * @return this list, for chaining
     */
    public @NotNull MuiLazyList<T> selected(@Nullable T item) {
        this.selected = item;
        this.adapter.notifyDataSetChanged();
        return this;
    }

    /**
     * Returns the selected item.
     *
     * @return the item, or {@code null}
     */
    public @Nullable T selected() {
        return this.selected;
    }

    /**
     * Re-binds one visible row. A row outside the viewport is left alone; it will be bound by
     * {@link RowBinder} when it scrolls into view.
     *
     * @param item the item to refresh
     * @return {@code true} when a visible row was updated
     */
    public boolean refreshRow(@NotNull T item) {
        RowBinder<T> binder = this.rowBinder;
        if (binder == null) return false;

        boolean refreshed = false;
        for (int index = 0; index < this.getChildCount(); index++) {
            View child = this.getChildAt(index);
            if (child == null || !item.equals(child.getTag())) continue;

            binder.bind(child, item, item.equals(this.selected));
            child.invalidate();
            refreshed = true;
        }
        return refreshed;
    }

    /**
     * Runs {@link #refreshRow(Object)} for every item and falls back to a full rebind when nothing
     * visible matched.
     *
     * @param items the items to refresh
     */
    public void refreshRows(@NotNull Iterable<T> items) {
        boolean any = false;
        for (T item : items) any |= this.refreshRow(item);
        if (!any) this.adapter.notifyDataSetChanged();
    }

    private @Nullable T itemAt(int position) {
        return position < 0 || position >= this.items.size() ? null : this.items.get(position);
    }

    /**
     * Adapter that recycles rows through the configured factory and binder.
     */
    private final class RowAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return MuiLazyList.this.items.size();
        }

        @Override
        public T getItem(int position) {
            return MuiLazyList.this.items.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, @Nullable View convertView, @Nullable ViewGroup parent) {
            T item = MuiLazyList.this.items.get(position);

            View row = convertView;
            if (row == null) {
                RowFactory<T> factory = MuiLazyList.this.rowFactory;
                if (factory == null) {
                    row = new View(MuiLazyList.this.context);
                } else {
                    row = Objects.requireNonNull(factory.create(MuiLazyList.this.context));
                }
            }

            row.setTag(item);
            RowBinder<T> binder = MuiLazyList.this.rowBinder;
            if (binder != null) binder.bind(row, item, item.equals(MuiLazyList.this.selected));
            return row;
        }
    }
}
