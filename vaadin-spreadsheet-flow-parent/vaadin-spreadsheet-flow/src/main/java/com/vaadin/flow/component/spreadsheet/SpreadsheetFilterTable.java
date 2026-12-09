/**
 * Copyright 2000-2026 Vaadin Ltd.
 *
 * This program is available under Vaadin Commercial License and Service Terms.
 *
 * See {@literal <https://vaadin.com/commercial-license-and-service-terms>} for the full
 * license.
 */
package com.vaadin.flow.component.spreadsheet;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFTable;
import org.openxmlformats.schemas.spreadsheetml.x2006.main.CTAutoFilter;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.function.SerializableRunnable;

/**
 * Represents a "table" inside a spreadsheet, that has filters (
 * {@link SpreadsheetFilter}) inside the table's headers' pop-up buttons.
 * <p>
 * Does simple filtering by hiding the filtered rows from the table (as in
 * Excel).
 * <p>
 * Automatically generates "item filters" ({@link ItemFilter}) for each column.
 * <p>
 * Has a "Clear Filters" button inside the {@link PopupButton}s pop-up, that
 * clears all the filters for that column (contained within the same pop-up).
 *
 * @author Vaadin Ltd.
 * @since 23.1
 */
@SuppressWarnings("serial")
public class SpreadsheetFilterTable extends SpreadsheetTable {
    /**
     * @deprecated The "Clear filters" button will be removed in Vaadin 26. Use
     *             {@link #clearAllFilters()} and bind it to a button of your
     *             own instead.
     */
    @Deprecated(since = "25.3", forRemoval = true)
    public static final String CLEAR_FILTERS_BUTTON_CLASSNAME = "clear-filters-button";

    public static final String FILTER_TABLE_CONTENT_CLASSNAME = "spreadsheet-filter-table-content";

    protected final Map<PopupButton, HashSet<SpreadsheetFilter>> popupButtonToFiltersMap;
    /**
     * @deprecated The "Clear filters" button will be removed in Vaadin 26. Use
     *             {@link #clearAllFilters()} and bind it to a button of your
     *             own instead.
     */
    @Deprecated(since = "25.3", forRemoval = true)
    protected final Map<PopupButton, Button> popupButtonToClearButtonMap;
    protected CellRangeAddress filteringRegion;

    /**
     * Creates a new filter table for the given spreadsheet component, its
     * active sheet ({@link Spreadsheet#getActiveSheet()} and region. Pop-up
     * buttons and content (filters) are created.
     *
     * @param spreadsheet
     *            Target Spreadsheet
     * @param fullTableRegion
     *            Cell range to include in the table
     */
    public SpreadsheetFilterTable(Spreadsheet spreadsheet,
            CellRangeAddress fullTableRegion) {
        this(spreadsheet, spreadsheet.getActiveSheet(), fullTableRegion);
    }

    /**
     * Creates a new filter table for the given spreadsheet component, sheet and
     * region. If the component is currently displaying the sheet that the table
     * belongs to, pop-up buttons and content (filters) are created.
     *
     * @param spreadsheet
     *            Target Spreadsheet
     * @param sheet
     *            Target sheet within the Spreadsheet
     * @param fullTableRegion
     *            Cell range to include in the table
     */
    public SpreadsheetFilterTable(Spreadsheet spreadsheet, Sheet sheet,
            CellRangeAddress fullTableRegion) {
        this(spreadsheet, spreadsheet.getActiveSheet(), fullTableRegion, null,
                null);
    }

    public SpreadsheetFilterTable(Spreadsheet spreadsheet, Sheet sheet,
            CellRangeAddress fullTableRegion,
            CTAutoFilter ctWorksheetAutoFilter, XSSFTable xssfTable) {
        super(spreadsheet, sheet, fullTableRegion, ctWorksheetAutoFilter,
                xssfTable);

        popupButtonToFiltersMap = new HashMap<>();
        popupButtonToClearButtonMap = new HashMap<>();
        filteringRegion = new CellRangeAddress(
                fullTableRegion.getFirstRow() + 1, fullTableRegion.getLastRow(),
                fullTableRegion.getFirstColumn(),
                fullTableRegion.getLastColumn());

        if (isTableSheetCurrentlyActive()) {
            initFilters();
            initClearAllButtons();
        }
    }

    /**
     * Reloads all the pop-up buttons and the pop-up contents (filters).
     * <p>
     * If the pop-up buttons and filters have been cleared ({@link #clear()} has
     * been called) they will be recreated with "empty" filters. Otherwise the
     * existing pop-up buttons are just added to the component again.
     */
    @Override
    public void reload() {
        super.reload();
        if (isTableSheetCurrentlyActive()) {
            if (popupButtonToFiltersMap.isEmpty()) {
                initFilters();
            }
            if (popupButtonToClearButtonMap.isEmpty()) {
                initClearAllButtons();
            }
        }
    }

    /**
     * Clears all the pop-up buttons and their contents (filters).
     * <p>
     * If this Table is reloaded after this method has been called, the filters
     * will have cleared their states.
     */
    @Override
    public void clear() {
        super.clear();
        popupButtonToClearButtonMap.clear();
        popupButtonToFiltersMap.clear();
    }

    /**
     * Clears all filters for this table. Does not remove the actual filter
     * components.
     */
    public void clearAllFilters() {
        for (Entry<PopupButton, HashSet<SpreadsheetFilter>> entry : popupButtonToFiltersMap
                .entrySet()) {
            PopupButton popupButton = entry.getKey();
            HashSet<SpreadsheetFilter> filters = entry.getValue();
            for (SpreadsheetFilter filter : filters) {
                filter.clearFilter();
            }
            popupButtonToClearButtonMap.get(popupButton).setEnabled(false);
            popupButton.markActive(false);
        }

        // Refresh option lists after all filters cleared, so each ItemFilter
        // sees the now-empty filteredRows of its siblings.
        refreshFilterOptions();

        getSpreadsheet().setRowsHidden(IntStream
                .range(filteringRegion.getFirstRow(),
                        filteringRegion.getLastRow() + 1)
                .boxed().collect(
                        Collectors.toMap(Function.identity(), index -> false)));
    }

    /**
     * Creates the "Clear filters" buttons for the pop-ups.
     *
     * @deprecated The "Clear filters" button will be removed in Vaadin 26. Use
     *             {@link #clearAllFilters()} and bind it to a button of your
     *             own instead.
     */
    @Deprecated(since = "25.3", forRemoval = true)
    protected void initClearAllButtons() {
        for (PopupButton popupButton : getPopupButtons()) {
            Button clearButton = createClearButton();
            addComponentToPopup(popupButton, clearButton);
            popupButtonToClearButtonMap.put(popupButton, clearButton);
        }
    }

    /**
     * Creates all filters for this table. Override this in an extending class
     * for adding filters on class construction.
     */
    protected void initFilters() {
        initItemFilters();
    }

    /**
     * Creates item filters for this table.
     */
    protected void initItemFilters() {
        int firstRow = filteringRegion.getFirstRow();
        int lastRow = filteringRegion.getLastRow();
        for (PopupButton popupButton : getPopupButtons()) {
            int column = popupButton.getColumn();
            // A header-only table has an empty filtering range.
            CellRangeAddress columnRange = new CellRangeAddress(firstRow,
                    Math.max(firstRow, lastRow), column, column);
            columnRange.setLastRow(lastRow);
            ItemFilter itemFilter = new ItemFilter(columnRange,
                    getSpreadsheet(), popupButton, this);
            addComponentToPopup(popupButton, itemFilter);
            registerFilter(popupButton, itemFilter);
        }
    }

    private void addComponentToPopup(PopupButton popupButton,
            Component component) {
        if (popupButton.getContent() == null) {
            Div content = new Div();
            content.addClassName(FILTER_TABLE_CONTENT_CLASSNAME);
            popupButton.setContent(content);
        }

        ((Div) popupButton.getContent()).add(component);
    }

    /**
     * Creates a "Clear filters" button. It has the
     * {@value #CLEAR_FILTERS_BUTTON_CLASSNAME} class name.
     *
     * @return Button for clearing the filters
     * @deprecated The "Clear filters" button will be removed in Vaadin 26. Use
     *             {@link #clearAllFilters()} and bind it to a button of your
     *             own instead.
     */
    @Deprecated(since = "25.3", forRemoval = true)
    protected Button createClearButton() {
        final Button button = new Button("Clear filters");
        button.setDisableOnClick(true);
        button.setEnabled(false);
        button.addThemeVariants(ButtonVariant.LUMO_TERTIARY,
                ButtonVariant.SMALL);
        button.addClassName(CLEAR_FILTERS_BUTTON_CLASSNAME);
        button.addClickListener(event -> clearAllFilters());
        return button;
    }

    /**
     * Gets the filtering region, {@link CellRangeAddress} for this table.
     * <p>
     * If the range is empty, its last row precedes its first row.
     *
     * @return The filtering region
     */
    public CellRangeAddress getFilteringRegion() {
        return filteringRegion;
    }

    /*
     * Resize the filtering range and shift each item filter's hidden-row
     * indices before refreshing options. Each filter also reads rows hidden by
     * its siblings, so all indices must be updated first. Refreshing then keeps
     * an open popup's options and "select all" count in sync.
     *
     * Save restoration actions for undo, including the previous ranges and
     * filtered rows. If filters have been recreated before undo, apply the
     * inverse row change to those new filters instead of restoring old ones.
     */
    @Override
    public SerializableRunnable onRowCountChanged(int row, int delta) {
        SerializableRunnable restoreTable = super.onRowCountChanged(row, delta);
        int previousLastRow = filteringRegion.getLastRow();
        Map<ItemFilter, SerializableRunnable> restoreFilters = new HashMap<>();
        filteringRegion.setLastRow(filteringRegion.getLastRow() + delta);
        for (var filters : popupButtonToFiltersMap.values()) {
            for (var filter : filters) {
                if (filter instanceof ItemFilter itemFilter) {
                    restoreFilters.put(itemFilter,
                            itemFilter.onRowCountChanged(row, delta));
                }
            }
        }
        refreshFilterOptions();
        onFiltersUpdated();
        return () -> {
            restoreTable.run();
            filteringRegion.setLastRow(previousLastRow);
            for (var filters : popupButtonToFiltersMap.values()) {
                for (var filter : filters) {
                    if (filter instanceof ItemFilter itemFilter) {
                        var restore = restoreFilters.get(itemFilter);
                        if (restore != null) {
                            restore.run();
                        } else {
                            // Filters may have been recreated since the change.
                            itemFilter.onRowCountChanged(row, -delta);
                        }
                    }
                }
            }
            refreshFilterOptions();
            onFiltersUpdated();
        };
    }

    /**
     * Refreshes all default item filters' options, selections and "select all"
     * counts from the current cell values and sibling filters' hidden rows.
     * Call this after updating every filter's row indices or clearing every
     * filter, so each option list reflects the same filtering state.
     */
    private void refreshFilterOptions() {
        for (var filters : popupButtonToFiltersMap.values()) {
            for (var filter : filters) {
                if (filter instanceof ItemFilter itemFilter) {
                    itemFilter.updateOptions();
                }
            }
        }
    }

    /**
     * Called when one of the filters ({@link SpreadsheetFilter}) has been
     * updated, and the sheet ({@link #getSheet()}) and component (
     * {@link #getSpreadsheet()}) need to be updated to reflect to the filters'
     * values.
     * <p>
     * NOTE: The default ItemFilters will call this method automatically on
     * change. You only need to call this method when you have implemented and
     * added your own SpreadsheetFilter.
     */
    public void onFiltersUpdated() {
        Set<Integer> filteredRows = new HashSet<>();
        for (Entry<PopupButton, HashSet<SpreadsheetFilter>> entry : popupButtonToFiltersMap
                .entrySet()) {
            PopupButton popupButton = entry.getKey();
            HashSet<SpreadsheetFilter> filters = entry.getValue();
            HashSet<Integer> temp = new HashSet<Integer>();
            for (SpreadsheetFilter filter : filters) {
                temp.addAll(filter.getFilteredRows());
            }
            popupButtonToClearButtonMap.get(popupButton)
                    .setEnabled(!temp.isEmpty());
            popupButton.markActive(!temp.isEmpty());
            filteredRows.addAll(temp);
        }
        getSpreadsheet().setRowsHidden(IntStream
                .range(filteringRegion.getFirstRow(),
                        filteringRegion.getLastRow() + 1)
                .boxed().collect(Collectors.toMap(Function.identity(),
                        filteredRows::contains)));
    }

    /**
     * Gets the union of rows hidden by all filters in this table except the
     * given one.
     *
     * @param self
     *            Filter to exclude from the union
     * @return Rows hidden by other filters
     */
    Set<Integer> getRowsHiddenByOtherFilters(SpreadsheetFilter self) {
        Set<Integer> hidden = new HashSet<>();
        for (HashSet<SpreadsheetFilter> filters : popupButtonToFiltersMap
                .values()) {
            for (SpreadsheetFilter filter : filters) {
                if (!filter.equals(self)) {
                    hidden.addAll(filter.getFilteredRows());
                }
            }
        }
        return hidden;
    }

    /**
     * Registers a new filter to this filter table and adds it inside the given
     * pop-up button.
     * <p>
     * NOTE: Does not apply updates, if the registered filter is filtering some
     * rows, {@link #onFiltersUpdated()} should be called.
     *
     * @param popupButton
     *            The pop-up button this filter is added to
     * @param filter
     *            The filter to apply
     */
    public void registerFilter(PopupButton popupButton,
            SpreadsheetFilter filter) {
        if (getPopupButtons().contains(popupButton)) {
            if (popupButtonToFiltersMap.containsKey(popupButton)) {
                popupButtonToFiltersMap.get(popupButton).add(filter);
            } else {
                HashSet<SpreadsheetFilter> filters = new HashSet<SpreadsheetFilter>();
                filters.add(filter);
                popupButtonToFiltersMap.put(popupButton, filters);
            }
        } else {
            throw new IllegalArgumentException(
                    "PopupButton is not inside this filterable Table");
        }
    }

    /**
     * Unregisters the filter from this filter table and removes it from the
     * given pop-up button.
     *
     * @param popupButton
     *            The pop-up button this filter is removed from
     * @param filter
     *            The filter to remove
     */
    public void unRegisterFilter(PopupButton popupButton,
            SpreadsheetFilter filter) {
        HashSet<SpreadsheetFilter> filters = popupButtonToFiltersMap
                .get(popupButton);
        filters.remove(filter);
        if (filters.isEmpty()) {
            popupButtonToFiltersMap.remove(popupButton);
        }
    }
}
