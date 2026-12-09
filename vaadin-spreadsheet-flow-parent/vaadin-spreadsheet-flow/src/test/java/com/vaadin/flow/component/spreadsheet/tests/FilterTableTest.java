/**
 * Copyright 2000-2026 Vaadin Ltd.
 *
 * This program is available under Vaadin Commercial License and Service Terms.
 *
 * See {@literal <https://vaadin.com/commercial-license-and-service-terms>} for the full
 * license.
 */
package com.vaadin.flow.component.spreadsheet.tests;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Set;

import org.apache.poi.ss.SpreadsheetVersion;
import org.apache.poi.ss.util.AreaReference;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFTable;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.checkbox.CheckboxGroup;
import com.vaadin.flow.component.spreadsheet.ItemFilter;
import com.vaadin.flow.component.spreadsheet.PopupButton;
import com.vaadin.flow.component.spreadsheet.Spreadsheet;
import com.vaadin.flow.component.spreadsheet.SpreadsheetFilterTable;
import com.vaadin.flow.component.spreadsheet.command.RowInsertOrDeleteCommand;

class FilterTableTest {

    private Spreadsheet spreadsheet;
    private SpreadsheetFilterTable table;

    @BeforeEach
    void init() {
        spreadsheet = new Spreadsheet();

        int maxColumns = 5;
        int maxRows = 5;

        for (int column = 1; column < maxColumns + 1; column++) {
            spreadsheet.createCell(1, column, "Column " + column);

            for (int row = 2; row < maxRows + 2; row++) {
                spreadsheet.createCell(row, column, row + column);
            }
        }

        var range = new CellRangeAddress(1, maxRows, 1, maxColumns);
        table = new SpreadsheetFilterTable(spreadsheet, range);
        spreadsheet.registerTable(table);
        spreadsheet.refreshAllCellValues();
    }

    @Test
    void init_filterRegion() {
        Assertions.assertEquals("B3:F6",
                table.getFilteringRegion().formatAsString());
    }

    @Test
    void init_fullTableRegion() {
        Assertions.assertEquals("B2:F6",
                table.getFullTableRegion().formatAsString());
    }

    @Test
    void init_filteredRows_empty() {
        Assertions.assertEquals(0, getItemFilter(1).getFilteredRows().size());
    }

    @Test
    void init_selectAllLabelIncludesItemCount() {
        Assertions.assertEquals("(Select all 4)",
                getSelectAllCheckbox(1).getLabel());
    }

    @Test
    void init_headerOnlyTable_hasNoFilterOptions() {
        spreadsheet.deleteTable(table);
        table = new SpreadsheetFilterTable(spreadsheet,
                new CellRangeAddress(1, 1, 1, 5));

        Assertions.assertEquals(2, table.getFilteringRegion().getFirstRow());
        Assertions.assertEquals(1, table.getFilteringRegion().getLastRow());
        Assertions.assertFalse(getSelectAllCheckbox(1).isVisible());
        Assertions.assertEquals(0,
                getFilterCheckboxGroup(1).getListDataView().getItemCount());
    }

    @Test
    void cellValuesChanged_reopenPopup_selectAllLabelUpdatesUniqueItemCount() {
        spreadsheet.getCell(2, 1).setCellValue(4);
        spreadsheet.refreshAllCellValues();
        getPopupButton(1).openPopup();

        Assertions.assertEquals("(Select all 3)",
                getSelectAllCheckbox(1).getLabel());

        spreadsheet.getCell(2, 1).setCellValue(3);
        spreadsheet.refreshAllCellValues();
        getPopupButton(1).openPopup();

        Assertions.assertEquals("(Select all 4)",
                getSelectAllCheckbox(1).getLabel());
    }

    @ParameterizedTest
    @ValueSource(ints = { 2, 3, 5 })
    void deleteDataRow_openPopup_rangeAndItemCountShrink(int row) {
        getPopupButton(1).openPopup();
        var command = new RowInsertOrDeleteCommand(spreadsheet,
                new CellRangeAddress(row, row, 0, 0));

        command.deleteRow();

        Assertions.assertEquals("B2:F5",
                table.getFullTableRegion().formatAsString());
        Assertions.assertEquals("B3:F5",
                table.getFilteringRegion().formatAsString());
        Assertions.assertEquals("(Select all 3)",
                getSelectAllCheckbox(1).getLabel());
        Assertions.assertEquals(3,
                getFilterCheckboxGroup(1).getListDataView().getItemCount());
        Assertions
                .assertFalse(getFilterCheckboxGroup(1).getValue().contains(""));

        command.execute();

        Assertions.assertEquals("B2:F6",
                table.getFullTableRegion().formatAsString());
        Assertions.assertEquals("B3:F6",
                table.getFilteringRegion().formatAsString());
        Assertions.assertEquals("(Select all 4)",
                getSelectAllCheckbox(1).getLabel());
        Assertions.assertEquals(Set.of("3", "4", "5", "6"),
                getFilterCheckboxGroup(1).getValue());

        command.execute();

        Assertions.assertEquals("(Select all 3)",
                getSelectAllCheckbox(1).getLabel());
    }

    @Test
    void deleteDataRow_blankOptionRetained() {
        spreadsheet.getCell(2, 1).setBlank();
        spreadsheet.refreshAllCellValues();
        getPopupButton(1).openPopup();

        new RowInsertOrDeleteCommand(spreadsheet,
                new CellRangeAddress(3, 3, 0, 0)).deleteRow();

        Assertions.assertEquals("(Select all 3)",
                getSelectAllCheckbox(1).getLabel());
        Assertions.assertEquals(Set.of("", "5", "6"),
                getFilterCheckboxGroup(1).getValue());
    }

    @Test
    void deleteDataRow_activeFilter_followsShiftedRow() {
        getFilterCheckboxGroup(1).deselect("5");

        var command = new RowInsertOrDeleteCommand(spreadsheet,
                new CellRangeAddress(3, 3, 0, 0));
        command.deleteRow();

        Assertions.assertEquals(Set.of(3), getItemFilter(1).getFilteredRows());
        Assertions.assertEquals(Set.of("3", "6"),
                getFilterCheckboxGroup(1).getValue());
        Assertions.assertTrue(spreadsheet.isRowHidden(3));
        Assertions.assertEquals("(Select all 3)",
                getSelectAllCheckbox(1).getLabel());

        command.execute();

        Assertions.assertEquals(Set.of(4), getItemFilter(1).getFilteredRows());
        Assertions.assertEquals(Set.of("3", "4", "6"),
                getFilterCheckboxGroup(1).getValue());
        Assertions.assertTrue(spreadsheet.isRowHidden(4));
    }

    @Test
    void deleteAllDataRows_reloadFilters_undoRestoresLastOption() {
        RowInsertOrDeleteCommand command = null;
        for (int row = 5; row >= 2; row--) {
            command = new RowInsertOrDeleteCommand(spreadsheet,
                    new CellRangeAddress(row, row, 0, 0));
            command.deleteRow();
        }

        Assertions.assertEquals("B2:F2",
                table.getFullTableRegion().formatAsString());
        Assertions.assertEquals("(Select all 0)",
                getSelectAllCheckbox(1).getLabel());
        Assertions.assertFalse(getSelectAllCheckbox(1).isVisible());
        Assertions.assertEquals(0,
                getFilterCheckboxGroup(1).getListDataView().getItemCount());

        table.clear();
        table.reload();

        Assertions.assertFalse(getSelectAllCheckbox(1).isVisible());
        Assertions.assertEquals(0,
                getFilterCheckboxGroup(1).getListDataView().getItemCount());

        command.execute();

        Assertions.assertTrue(getSelectAllCheckbox(1).isVisible());
        Assertions.assertEquals("(Select all 1)",
                getSelectAllCheckbox(1).getLabel());
        Assertions.assertEquals(Set.of("3"),
                getFilterCheckboxGroup(1).getValue());
    }

    @Test
    void deleteFilteredRow_undo_restoresFilter() {
        getFilterCheckboxGroup(1).deselect("4");
        var command = new RowInsertOrDeleteCommand(spreadsheet,
                new CellRangeAddress(3, 3, 0, 0));

        command.deleteRow();

        Assertions.assertTrue(getItemFilter(1).getFilteredRows().isEmpty());
        Assertions.assertFalse(getPopupButton(1).isActive());

        command.execute();

        Assertions.assertEquals(Set.of(3), getItemFilter(1).getFilteredRows());
        Assertions.assertEquals(Set.of("3", "5", "6"),
                getFilterCheckboxGroup(1).getValue());
        Assertions.assertTrue(spreadsheet.isRowHidden(3));
        Assertions.assertTrue(getPopupButton(1).isActive());
    }

    @Test
    void insertDataRow_undo_restoresRangeAndFilter() {
        getFilterCheckboxGroup(1).deselect("5");
        var command = new RowInsertOrDeleteCommand(spreadsheet,
                new CellRangeAddress(3, 3, 0, 0));

        command.insertNewRow();

        Assertions.assertEquals("B2:F7",
                table.getFullTableRegion().formatAsString());
        Assertions.assertEquals("(Select all 5)",
                getSelectAllCheckbox(1).getLabel());
        Assertions.assertEquals(Set.of(5), getItemFilter(1).getFilteredRows());

        command.execute();

        Assertions.assertEquals("B2:F6",
                table.getFullTableRegion().formatAsString());
        Assertions.assertEquals("(Select all 4)",
                getSelectAllCheckbox(1).getLabel());
        Assertions.assertEquals(Set.of(4), getItemFilter(1).getFilteredRows());
        Assertions.assertTrue(spreadsheet.isRowHidden(4));
    }

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    void deleteDataRow_backingTableReferenceShrinks_undoRestoresReference(
            boolean useXssfTable) {
        var range = table.getFullTableRegion().copy();
        spreadsheet.deleteTable(table);
        var sheet = (XSSFSheet) spreadsheet.getActiveSheet();
        XSSFTable xssfTable = null;
        if (useXssfTable) {
            xssfTable = sheet.createTable(new AreaReference(
                    range.formatAsString(), SpreadsheetVersion.EXCEL2007));
        } else {
            sheet.setAutoFilter(range);
        }
        var autoFilter = useXssfTable ? null
                : sheet.getCTWorksheet().getAutoFilter();
        table = new SpreadsheetFilterTable(spreadsheet, sheet, range,
                autoFilter, xssfTable);
        spreadsheet.registerTable(table);
        var command = new RowInsertOrDeleteCommand(spreadsheet,
                new CellRangeAddress(3, 3, 0, 0));

        command.deleteRow();

        Assertions.assertEquals("B2:F5",
                useXssfTable ? xssfTable.getCTTable().getRef()
                        : autoFilter.getRef());
        if (useXssfTable) {
            Assertions.assertEquals(4, xssfTable.getEndRowIndex());
        }

        command.execute();

        Assertions.assertEquals("B2:F6",
                useXssfTable ? xssfTable.getCTTable().getRef()
                        : autoFilter.getRef());
    }

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    void deleteAllDataRows_saveAndReload_tableHasNoFilterOptions(
            boolean useXssfTable) throws IOException {
        var range = table.getFullTableRegion().copy();
        spreadsheet.deleteTable(table);
        var sheet = (XSSFSheet) spreadsheet.getActiveSheet();
        XSSFTable xssfTable = null;
        if (useXssfTable) {
            xssfTable = sheet.createTable(new AreaReference(
                    range.formatAsString(), SpreadsheetVersion.EXCEL2007));
            xssfTable.getCTTable().addNewAutoFilter()
                    .setRef(range.formatAsString());
        } else {
            sheet.setAutoFilter(range);
        }
        var autoFilter = useXssfTable ? null
                : sheet.getCTWorksheet().getAutoFilter();
        table = new SpreadsheetFilterTable(spreadsheet, sheet, range,
                autoFilter, xssfTable);
        spreadsheet.registerTable(table);
        for (int row = 5; row >= 2; row--) {
            new RowInsertOrDeleteCommand(spreadsheet,
                    new CellRangeAddress(row, row, 0, 0)).deleteRow();
        }

        var output = new ByteArrayOutputStream();
        spreadsheet.write(output);
        spreadsheet = new Spreadsheet(
                new ByteArrayInputStream(output.toByteArray()));
        Assertions.assertEquals(1, spreadsheet.getTables().size());
        table = (SpreadsheetFilterTable) spreadsheet.getTables().iterator()
                .next();

        Assertions.assertEquals("B2:F2",
                table.getFullTableRegion().formatAsString());
        Assertions.assertEquals(2, table.getFilteringRegion().getFirstRow());
        Assertions.assertEquals(1, table.getFilteringRegion().getLastRow());
        Assertions.assertFalse(getSelectAllCheckbox(1).isVisible());
        Assertions.assertEquals(0,
                getFilterCheckboxGroup(1).getListDataView().getItemCount());
    }

    @Test
    void deleteRowBelowTable_rangeAndItemCountUnchanged() {
        new RowInsertOrDeleteCommand(spreadsheet,
                new CellRangeAddress(6, 6, 0, 0)).deleteRow();

        Assertions.assertEquals("B2:F6",
                table.getFullTableRegion().formatAsString());
        Assertions.assertEquals("(Select all 4)",
                getSelectAllCheckbox(1).getLabel());
    }

    @Test
    void filter_filteredRows_hasFilteredRow() {
        // Filter out row 4
        getFilterCheckboxGroup(1).deselect("4");

        Assertions.assertEquals(1, getItemFilter(1).getFilteredRows().size());
        Assertions.assertEquals(3, getItemFilter(1).getFilteredRows().iterator()
                .next().intValue());
    }

    @Test
    void filter_filteredRows_rowHidden() {
        getFilterCheckboxGroup(1).deselect("4");

        Assertions.assertTrue(spreadsheet.isRowHidden(3));
    }

    @Test
    void init_clearButtonDisabled() {
        Assertions.assertFalse(getClearButton(1).isEnabled());
    }

    @Test
    void filter_filteredAllRows_clearButtonEnabled() {
        getFilterCheckboxGroup(1).deselectAll();

        Assertions.assertTrue(getClearButton(1).isEnabled());
    }

    @Test
    void init_popupButtonInactive() {
        Assertions.assertFalse(getPopupButton(1).isActive());
    }

    @Test
    void filter_popupButtonActive() {
        getFilterCheckboxGroup(1).deselect("4");

        Assertions.assertTrue(getPopupButton(1).isActive());
    }

    @Test
    void filter_clearAllButtonClick_filtersCleared() {
        getFilterCheckboxGroup(1).deselect("4");
        getClearButton(1).click();

        Assertions.assertEquals(0, getItemFilter(1).getFilteredRows().size());
        Assertions.assertFalse(spreadsheet.isRowHidden(3));
        Assertions.assertFalse(getClearButton(1).isEnabled());
        Assertions.assertFalse(getPopupButton(1).isActive());
    }

    @Test
    void filter_clearAndReload_filtersCleared() {
        getFilterCheckboxGroup(1).deselect("4");
        table.clear();
        table.reload();
        table.onFiltersUpdated();

        Assertions.assertEquals(0, getItemFilter(1).getFilteredRows().size());
        Assertions.assertFalse(spreadsheet.isRowHidden(3));
        Assertions.assertFalse(getClearButton(1).isEnabled());
        Assertions.assertFalse(getPopupButton(1).isActive());
    }

    @Test
    void filter_unregisterFilter_filtersCleared() {
        getFilterCheckboxGroup(1).deselect("4");
        table.unRegisterFilter(getPopupButton(1), getItemFilter(1));
        table.onFiltersUpdated();

        Assertions.assertFalse(spreadsheet.isRowHidden(3));
    }

    @Test
    void registerFilter_uknownPopupButton_throws() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> table
                .registerFilter(new PopupButton(), getItemFilter(1)));
    }

    @Test
    void filteredTable_unhideRowAndOpenPopup_rowIsUnhidden() {
        getFilterCheckboxGroup(1).deselect("4");

        spreadsheet.setRowHidden(3, false);
        getPopupButton(1).openPopup();

        Assertions.assertFalse(spreadsheet.isRowHidden(3));
    }

    @Test
    void deselectAll_allRowsHidden() {
        getSelectAllCheckbox(1).setValue(false);

        Assertions.assertEquals(4, getItemFilter(1).getFilteredRows().size());
        Assertions.assertTrue(spreadsheet.isRowHidden(2));
        Assertions.assertTrue(spreadsheet.isRowHidden(3));
        Assertions.assertTrue(spreadsheet.isRowHidden(4));
        Assertions.assertTrue(spreadsheet.isRowHidden(5));
    }

    @Test
    void deselectAll_reopenPopup_staysDeselectedAndHidden() {
        getSelectAllCheckbox(1).setValue(false);

        getPopupButton(1).openPopup();

        Assertions.assertFalse(getSelectAllCheckbox(1).getValue());
        Assertions.assertTrue(getFilterCheckboxGroup(1).getValue().isEmpty());
        Assertions.assertEquals(4, getItemFilter(1).getFilteredRows().size());
        Assertions.assertTrue(spreadsheet.isRowHidden(2));
        Assertions.assertEquals("(Select all 4)",
                getSelectAllCheckbox(1).getLabel());
    }

    @Test
    void deselectAll_reopenPopup_selectAllNotIndeterminate() {
        getSelectAllCheckbox(1).setValue(false);

        getPopupButton(1).openPopup();

        Assertions.assertFalse(getSelectAllCheckbox(1).isIndeterminate());
        Assertions.assertFalse(getSelectAllCheckbox(1).getValue());
    }

    @Test
    void allValuesHiddenByOtherFilter_selectAllHidden() {
        // Hide every row through another column's filter
        getFilterCheckboxGroup(2).deselectAll();

        // Refresh this column's options by reopening its popup
        getPopupButton(1).openPopup();

        Assertions.assertFalse(getSelectAllCheckbox(1).isVisible());
        Assertions.assertEquals("(Select all 0)",
                getSelectAllCheckbox(1).getLabel());
    }

    @Test
    void someValuesHiddenByOtherFilter_selectAllVisible() {
        // Hide a single row through another column's filter
        getFilterCheckboxGroup(2).deselect("4");

        getPopupButton(1).openPopup();

        Assertions.assertTrue(getSelectAllCheckbox(1).isVisible());
        Assertions.assertEquals("(Select all 3)",
                getSelectAllCheckbox(1).getLabel());

        getFilterCheckboxGroup(2).select("4");
        getPopupButton(1).openPopup();

        Assertions.assertEquals("(Select all 4)",
                getSelectAllCheckbox(1).getLabel());
    }

    @Test
    void deselectLastRemainingValue_lastRowHidden() {
        // Keep only the value of row 5 selected, then deselect it too
        CheckboxGroup<String> group = getFilterCheckboxGroup(1);
        group.deselect("3");
        group.deselect("4");
        group.deselect("5");
        // Only "6" (row 5) remains selected
        group.deselect("6");

        Assertions.assertEquals(4, getItemFilter(1).getFilteredRows().size());
        Assertions.assertTrue(getFilterCheckboxGroup(1).getValue().isEmpty());
        Assertions.assertTrue(spreadsheet.isRowHidden(5));
    }

    private Checkbox getSelectAllCheckbox(int column) {
        return (Checkbox) getItemFilter(column).getChildren()
                .filter(component -> component instanceof Checkbox).findFirst()
                .get();
    }

    private CheckboxGroup<String> getFilterCheckboxGroup(int column) {
        return (CheckboxGroup<String>) getItemFilter(column).getChildren()
                .filter(component -> component instanceof CheckboxGroup)
                .findFirst().get();
    }

    private ItemFilter getItemFilter(int column) {
        return (ItemFilter) getPopupButtonChildren(column).get(0);
    }

    private Button getClearButton(int column) {
        return (Button) getPopupButtonChildren(column).get(1);
    }

    private List<Component> getPopupButtonChildren(int column) {
        return getPopupButton(column).getContent().getChildren().toList();
    }

    private PopupButton getPopupButton(int column) {
        return table.getPopupButton(column);
    }
}
