/**
 * Copyright 2000-2026 Vaadin Ltd.
 *
 * This program is available under Vaadin Commercial License and Service Terms.
 *
 * See {@literal <https://vaadin.com/commercial-license-and-service-terms>} for the full
 * license.
 */
package com.vaadin.flow.component.spreadsheet.tests;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import org.apache.poi.ss.util.CellReference;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import com.vaadin.flow.component.spreadsheet.Spreadsheet;
import com.vaadin.flow.component.spreadsheet.Spreadsheet.CellValueChangeEvent;
import com.vaadin.flow.component.spreadsheet.Spreadsheet.ProtectedEditEvent;
import com.vaadin.flow.component.spreadsheet.SpreadsheetHandlerImpl;
import com.vaadin.tests.MockUIExtension;

class ClipboardTest {
    @RegisterExtension
    MockUIExtension ui = new MockUIExtension();

    private Spreadsheet spreadsheet;

    @BeforeEach
    void init() {
        spreadsheet = new Spreadsheet();
        spreadsheet.setLocale(Locale.US);
    }

    @Test
    void paste_cellHasValue() {
        spreadsheet.setSelection("A1:A2");
        paste("[\"A1\"]");
        Assertions.assertEquals("A1", getCellValue("A1"));
    }

    @Test
    void paste_numeric_cellHasValue() {
        spreadsheet.setSelection("A1:A2");
        paste("[\"1\"]");
        Assertions.assertEquals(1,
                spreadsheet.getCell("A1").getNumericCellValue(), 0.0);
    }

    @Test
    void paste_multiRow_cellHasValue() {
        spreadsheet.setSelection("A1:A2");
        paste("[\"A1\\nA2\"]");
        Assertions.assertEquals("A1", getCellValue("A1"));
        Assertions.assertEquals("A2", getCellValue("A2"));
    }

    @Test
    void paste_multiRowR_cellHasValue() {
        spreadsheet.setSelection("A1:A2");
        paste("[\"A1\\rA2\"]");
        Assertions.assertEquals("A1", getCellValue("A1"));
        Assertions.assertEquals("A2", getCellValue("A2"));
    }

    @Test
    void paste_multiRowRN_cellHasValue() {
        spreadsheet.setSelection("A1:A2");
        paste("[\"A1\\r\\nA2\"]");
        Assertions.assertEquals("A1", getCellValue("A1"));
        Assertions.assertEquals("A2", getCellValue("A2"));
    }

    @Test
    void paste_multiRow_multiColumn_cellHasValue() {
        spreadsheet.setSelection("A1:A2");
        paste("[\"A1\\tB1\\nA2\\tB2\"]");
        Assertions.assertEquals("A1", getCellValue("A1"));
        Assertions.assertEquals("A2", getCellValue("A2"));
        Assertions.assertEquals("B1", getCellValue("B1"));
        Assertions.assertEquals("B2", getCellValue("B2"));
    }

    @Test
    void lockedCell_paste_cellHasOriginalValue() {
        lockCell("A1");
        spreadsheet.setSelection("A1:A2");
        // Try pasting the value to a locked cell
        paste("[\"A1\"]");
        Assertions.assertEquals("locked", getCellValue("A1"));
    }

    @Test
    void lockedCell_paste_firesProtectedEditEvent() {
        lockCell("A1");
        spreadsheet.setSelection("A1:A2");

        var event = new AtomicReference<ProtectedEditEvent>();
        spreadsheet.addProtectedEditListener(e -> event.set(e));

        paste("[\"A1\"]");

        Assertions.assertNotNull(event.get());
    }

    @Test
    void lockSheet_pasteIntoNonExistingCell_cellNotCreated() {
        lockSheet();
        spreadsheet.setSelection("A1");
        // Try pasting the value to a non-existing cell in a locked sheet
        paste("[\"A1\"]");
        Assertions.assertNull(spreadsheet.getCell("A1"));
    }

    @Test
    void createCell_lockSheet_pasteIntoExistingCell_cellValueNotUpdated() {
        spreadsheet.createCell(9, 1, "initial");

        lockSheet();

        // Try pasting after locking
        spreadsheet.setSelection("B10");
        paste("[\"new data\"]");
        Assertions.assertEquals("initial", getCellValue("B10"));
    }

    @Test
    void lockSheet_unlockRow_shouldAllowPaste() {
        lockSheet();

        // Unlock a row
        var workbook = spreadsheet.getActiveSheet().getWorkbook();
        var unlockedRowStyle = workbook.createCellStyle();
        unlockedRowStyle.setLocked(false);

        var row = spreadsheet.getActiveSheet().createRow(5);
        row.setRowStyle(unlockedRowStyle);

        // Try pasting to a cell in the unlocked row
        spreadsheet.setSelection("A6");
        paste("[\"test data\"]");
        Assertions.assertEquals("test data", getCellValue("A6"));

        // Try pasting again after cell has been created
        paste("[\"new data\"]");
        Assertions.assertEquals("new data", getCellValue("A6"));
    }

    @Test
    void lockSheet_unlockColumn_shouldAllowPaste() {
        lockSheet();

        // Unlock a column
        var workbook = spreadsheet.getActiveSheet().getWorkbook();
        var unlockedColumnStyle = workbook.createCellStyle();
        unlockedColumnStyle.setLocked(false);

        spreadsheet.getActiveSheet().setDefaultColumnStyle(1,
                unlockedColumnStyle);

        // Try pasting to a cell in the unlocked column
        spreadsheet.setSelection("B10");
        paste("[\"test data\"]");
        Assertions.assertEquals("test data", getCellValue("B10"));

        // Try pasting again after cell has been created
        paste("[\"new data\"]");
        Assertions.assertEquals("new data", getCellValue("B10"));
    }

    @Test
    void paste_selectionUpdated() {
        spreadsheet.setSelection("A1:A2");
        paste("[\"A1\\tB1\"]");
        Assertions.assertEquals("A1:B1", spreadsheet.getCellSelectionManager()
                .getSelectedCellRange().formatAsString());
    }

    @Test
    void paste_firesCellValueChangeEvent() {
        spreadsheet.setSelection("A1:A2");

        var event = new AtomicReference<CellValueChangeEvent>();
        spreadsheet.addCellValueChangeListener(e -> event.set(e));
        paste("[\"A1\"]");

        Assertions.assertNotNull(event.get());
    }

    @Test
    void paste_emptyCell() {
        spreadsheet.setSelection("A1:A2");
        paste("[\"A1\\tB1\\tC1\"]");
        paste("[\"A1\\t\\tC1\"]");

        Assertions.assertEquals("A1", getCellValue("A1"));
        Assertions.assertEquals("", getCellValue("B1"));
        Assertions.assertEquals("C1", getCellValue("C1"));
    }

    @Test
    void paste_undo_cellHasOriginalValue() {
        spreadsheet.setSelection("A1:A2");
        paste("[\"A1\"]");
        paste("[\"A1_updated\"]");
        undo();

        Assertions.assertEquals("A1", getCellValue("A1"));
    }

    @Test
    void paste_multiRow_multiColumn_undefinedCell() {
        spreadsheet.setSelection("A1:A2");
        // Paste a 2x2 matrix
        paste("[\"A1\\tB1\\nA2\\tB2\"]");
        // Paste the same matrix but with one cell undefined
        paste("[\"A1\\tB1\\nA2\"]");
        Assertions.assertEquals("A1", getCellValue("A1"));
        Assertions.assertEquals("A2", getCellValue("A2"));
        Assertions.assertEquals("B1", getCellValue("B1"));
        Assertions.assertEquals("", getCellValue("B2"));
    }

    @Test
    void cut_clearsSelectedCells() {
        spreadsheet.setSelection("A1:A2");
        paste("[\"A1\"]");
        cut();
        Assertions.assertEquals("", getCellValue("A1"));
    }

    @Test
    void lockedCell_cut_cellHasOriginalValue() {
        lockCell("A1");
        spreadsheet.setSelection("A1:A2");
        cut();
        Assertions.assertEquals("locked", getCellValue("A1"));
    }

    @Test
    void lockedCell_singleSelection_cut_cellHasOriginalValue() {
        lockCell("A1");
        spreadsheet.setSelection("A1");
        cut();
        Assertions.assertEquals("locked", getCellValue("A1"));
    }

    @Test
    void lockedCell_cut_firesProtectedEditEvent() {
        lockCell("A1");
        spreadsheet.setSelection("A1:A2");

        var event = new AtomicReference<ProtectedEditEvent>();
        spreadsheet.addProtectedEditListener(e -> event.set(e));

        cut();

        Assertions.assertNotNull(event.get());
    }

    @Test
    void lockedCell_singleSelection_cut_firesProtectedEditEvent() {
        lockCell("A1");
        spreadsheet.setSelection("A1");

        var event = new AtomicReference<ProtectedEditEvent>();
        spreadsheet.addProtectedEditListener(e -> event.set(e));

        cut();

        Assertions.assertNotNull(event.get());
    }

    @Test
    void cut_firesCellValueChangeEvent() {
        spreadsheet.setSelection("A1:A2");

        var event = new AtomicReference<CellValueChangeEvent>();
        spreadsheet.addCellValueChangeListener(e -> event.set(e));
        cut();

        Assertions.assertNotNull(event.get());
    }

    @Test
    void cut_undo_cellHasOriginalValue() {
        spreadsheet.setSelection("A1:A2");
        paste("[\"A1\"]");
        cut();
        undo();

        Assertions.assertEquals("A1", getCellValue("A1"));
    }

    @Test
    void paste_hiddenTargetRow_pastesIntoVisibleRowsOnly() {
        spreadsheet.setRowHidden(1, true);
        spreadsheet.setSelection("A1");
        paste("[\"A1\\nA2\"]");

        Assertions.assertEquals("A1", getCellValue("A1"));
        Assertions.assertNull(spreadsheet.getCell("A2"));
        Assertions.assertEquals("A2", getCellValue("A3"));
    }

    @Test
    void paste_hiddenTargetColumn_pastesIntoVisibleColumnsOnly() {
        spreadsheet.setColumnHidden(1, true);
        spreadsheet.setSelection("A1");
        paste("[\"A1\\tB1\"]");

        Assertions.assertEquals("A1", getCellValue("A1"));
        Assertions.assertNull(spreadsheet.getCell("B1"));
        Assertions.assertEquals("B1", getCellValue("C1"));
    }

    @Test
    void paste_hiddenTargetRow_selectionSpansToLastPastedRow() {
        spreadsheet.setRowHidden(1, true);
        spreadsheet.setSelection("A1");
        paste("[\"A1\\nA2\"]");

        Assertions.assertEquals("A1:A3", spreadsheet.getCellSelectionManager()
                .getSelectedCellRange().formatAsString());
    }

    @Test
    void paste_hiddenTargetRow_eventDoesNotContainHiddenCell() {
        spreadsheet.setRowHidden(1, true);
        spreadsheet.setSelection("A1");

        var event = new AtomicReference<CellValueChangeEvent>();
        spreadsheet.addCellValueChangeListener(e -> event.set(e));
        paste("[\"A1\\nA2\"]");

        var sheetName = spreadsheet.getActiveSheet().getSheetName();
        var changedCells = event.get().getChangedCells();
        Assertions.assertTrue(changedCells
                .contains(new CellReference(sheetName, 0, 0, false, false)));
        Assertions.assertFalse(changedCells
                .contains(new CellReference(sheetName, 1, 0, false, false)));
        Assertions.assertTrue(changedCells
                .contains(new CellReference(sheetName, 2, 0, false, false)));
    }

    @Test
    void paste_hiddenTargetRow_lockedVisibleTargetCell_cellHasOriginalValue() {
        lockCell("A3");
        spreadsheet.setRowHidden(1, true);
        spreadsheet.setSelection("A1");
        paste("[\"A1\\nA2\"]");

        Assertions.assertEquals("locked", getCellValue("A3"));
    }

    @Test
    void paste_hiddenTargetRow_undo_cellsHaveOriginalValues() {
        spreadsheet.setSelection("A1");
        paste("[\"A1\\nA2\\nA3\"]");

        spreadsheet.setRowHidden(1, true);
        spreadsheet.setSelection("A1");
        paste("[\"X1\\nX2\"]");
        undo();

        Assertions.assertEquals("A1", getCellValue("A1"));
        Assertions.assertEquals("A2", getCellValue("A2"));
        Assertions.assertEquals("A3", getCellValue("A3"));
    }

    @Test
    void paste_hiddenRowsAndColumns_onlyChangesVisibleCellsIncludingUndoRedo() {
        spreadsheet.setSelection("A1");
        paste("[\"A1\\tB1\\tC1\\nA2\\tB2\\tC2\\nA3\\tB3\\tC3\"]");
        spreadsheet.setRowHidden(1, true);
        spreadsheet.setColumnHidden(1, true);
        spreadsheet.setSelection("A1");
        var event = new AtomicReference<CellValueChangeEvent>();
        spreadsheet.addCellValueChangeListener(event::set);
        var sheetName = spreadsheet.getActiveSheet().getSheetName();
        var visibleCells = Set.of(
                new CellReference(sheetName, 0, 0, false, false),
                new CellReference(sheetName, 0, 2, false, false),
                new CellReference(sheetName, 2, 0, false, false),
                new CellReference(sheetName, 2, 2, false, false));

        paste("[\"X1\\tY1\\nX2\"]");

        Assertions.assertEquals("X1", getCellValue("A1"));
        Assertions.assertEquals("Y1", getCellValue("C1"));
        Assertions.assertEquals("X2", getCellValue("A3"));
        Assertions.assertEquals("", getCellValue("C3"));
        Assertions.assertEquals("A1:C3", spreadsheet.getCellSelectionManager()
                .getSelectedCellRange().formatAsString());
        Assertions.assertEquals(visibleCells, event.get().getChangedCells());

        spreadsheet.getCell("B2").setCellValue("hidden edit");
        undo();
        Assertions.assertEquals("A1", getCellValue("A1"));
        Assertions.assertEquals("C1", getCellValue("C1"));
        Assertions.assertEquals("A3", getCellValue("A3"));
        Assertions.assertEquals("C3", getCellValue("C3"));
        Assertions.assertEquals(visibleCells, event.get().getChangedCells());

        TestHelper.fireClientEvent(spreadsheet, "onRedo", "[]");
        Assertions.assertEquals("X1", getCellValue("A1"));
        Assertions.assertNull(spreadsheet.getCell("C3"));
        Assertions.assertEquals(visibleCells, event.get().getChangedCells());
        Assertions.assertEquals("B1", getCellValue("B1"));
        Assertions.assertEquals("A2", getCellValue("A2"));
        Assertions.assertEquals("hidden edit", getCellValue("B2"));
        Assertions.assertEquals("C2", getCellValue("C2"));
        Assertions.assertEquals("B3", getCellValue("B3"));
    }

    @Test
    void paste_hiddenLockedCells_doesNotBlockVisibleTargets() {
        lockCell("B1");
        var unlockedStyle = spreadsheet.getWorkbook().createCellStyle();
        unlockedStyle.setLocked(false);
        spreadsheet.createCell(0, 0, "original").setCellStyle(unlockedStyle);
        spreadsheet.createCell(0, 2, "original").setCellStyle(unlockedStyle);
        spreadsheet.setColumnHidden(1, true);
        spreadsheet.setSelection("A1");
        var event = new AtomicReference<ProtectedEditEvent>();
        spreadsheet.addProtectedEditListener(event::set);

        paste("[\"X1\\tY1\"]");

        Assertions.assertNull(event.get());
        Assertions.assertEquals("X1", getCellValue("A1"));
        Assertions.assertEquals("Y1", getCellValue("C1"));
        Assertions.assertEquals("locked", getCellValue("B1"));
    }

    @Test
    void paste_trailingRecordTerminator_doesNotClearNextVisibleRow() {
        spreadsheet.createCell(2, 0, "original");
        spreadsheet.setRowHidden(1, true);
        spreadsheet.setSelection("A1");

        paste("[\"X1\\n\"]");

        Assertions.assertEquals("X1", getCellValue("A1"));
        Assertions.assertEquals("original", getCellValue("A3"));
        Assertions.assertEquals("A1", spreadsheet.getCellSelectionManager()
                .getSelectedCellRange().formatAsString());
    }

    @Test
    void paste_onlyRecordTerminator_clearsSelectedCell() {
        spreadsheet.createCell(0, 0, "original");
        spreadsheet.setSelection("A1");

        paste("[\"\\n\"]");

        Assertions.assertEquals("", getCellValue("A1"));
    }

    @Test
    void paste_trailingEmptyRowsBeforeTerminator_clearMatchingCells() {
        spreadsheet.createCell(1, 0, "original");
        spreadsheet.createCell(2, 0, "original");
        spreadsheet.createCell(3, 0, "unchanged");
        spreadsheet.setSelection("A1");

        paste("[\"value\\n\\n\\n\"]");

        Assertions.assertEquals("value", getCellValue("A1"));
        Assertions.assertEquals("", getCellValue("A2"));
        Assertions.assertEquals("", getCellValue("A3"));
        Assertions.assertEquals("unchanged", getCellValue("A4"));
    }

    @Test
    void paste_crlfTerminatedEmptyRow_clearsMatchingCell() {
        spreadsheet.createCell(1, 0, "original");
        spreadsheet.createCell(2, 0, "unchanged");
        spreadsheet.setSelection("A1");

        paste("[\"value\\r\\n\\r\\n\"]");

        Assertions.assertEquals("value", getCellValue("A1"));
        Assertions.assertEquals("", getCellValue("A2"));
        Assertions.assertEquals("unchanged", getCellValue("A3"));
    }

    @Test
    void paste_customHandlerOverrideReceivesText() {
        var calls = new ArrayList<String>();
        spreadsheet
                .setSpreadsheetHandler(new SpreadsheetHandlerImpl(spreadsheet) {
                    @Override
                    public void onPaste(String text) {
                        calls.add(text);
                        super.onPaste(text);
                    }
                });
        spreadsheet.setSelection("A1");

        paste("[\"external\"]");
        Assertions.assertEquals("external", getCellValue("A1"));
        paste("[\"legacy\"]");
        Assertions.assertEquals("legacy", getCellValue("A1"));
        Assertions.assertEquals(List.of("external", "legacy"), calls);
    }

    @Test
    void paste_hiddenTargetsBeyondDisplayedRows_discardsOverflow() {
        spreadsheet.setRowHidden(2, true);
        spreadsheet.setSheetMaxSize(3, 3);
        spreadsheet.setSelection("A2");

        paste("[\"first\\nsecond\"]");

        Assertions.assertEquals("first", getCellValue("A2"));
        Assertions.assertNull(spreadsheet.getCell("A4"));
        Assertions.assertEquals(3, spreadsheet.getRows());
        Assertions.assertEquals(3, spreadsheet.getColumns());
        Assertions.assertEquals("A2", spreadsheet.getCellSelectionManager()
                .getSelectedCellRange().formatAsString());
    }

    @Test
    void paste_hiddenTargetsBeyondDisplayedColumns_discardsOverflow() {
        spreadsheet.setColumnHidden(2, true);
        spreadsheet.setSheetMaxSize(3, 3);
        spreadsheet.setSelection("B1");

        paste("[\"first\\tsecond\"]");

        Assertions.assertEquals("first", getCellValue("B1"));
        Assertions.assertNull(spreadsheet.getCell("D1"));
        Assertions.assertEquals(3, spreadsheet.getRows());
        Assertions.assertEquals(3, spreadsheet.getColumns());
        Assertions.assertEquals("B1", spreadsheet.getCellSelectionManager()
                .getSelectedCellRange().formatAsString());
    }

    @Test
    void paste_noVisibleTargetRows_discardsData() {
        spreadsheet.setSheetMaxSize(3, 3);
        spreadsheet.setRowHidden(2, true);
        spreadsheet.setSelection("A3");

        paste("[\"discarded\"]");

        Assertions.assertNull(spreadsheet.getCell("A3"));
    }

    @Test
    void paste_lockedCellBeyondDisplayedRows_keepsDisplayedSize() {
        spreadsheet.createCell(1, 0, "locked");
        lockCell("A2");
        spreadsheet.setSheetMaxSize(1, 1);
        spreadsheet.setSelection("A1");

        paste("[\"first\\nsecond\"]");

        Assertions.assertEquals("locked", getCellValue("A2"));
        Assertions.assertEquals(1, spreadsheet.getRows());
        Assertions.assertEquals(1, spreadsheet.getColumns());
    }

    @Test
    void cut_hiddenRow_keepsHiddenCellValue() {
        spreadsheet.setSelection("A1");
        paste("[\"A1\\nA2\\nA3\"]");

        spreadsheet.setRowHidden(1, true);
        spreadsheet.setSelection("A1:A3");
        cut();

        Assertions.assertEquals("", getCellValue("A1"));
        Assertions.assertEquals("A2", getCellValue("A2"));
        Assertions.assertEquals("", getCellValue("A3"));
    }

    @Test
    void cut_hiddenColumn_keepsHiddenCellValue() {
        spreadsheet.setSelection("A1");
        paste("[\"A1\\tB1\\tC1\"]");

        spreadsheet.setColumnHidden(1, true);
        spreadsheet.setSelection("A1:C1");
        cut();

        Assertions.assertEquals("", getCellValue("A1"));
        Assertions.assertEquals("B1", getCellValue("B1"));
        Assertions.assertEquals("", getCellValue("C1"));
    }

    @Test
    void cut_hiddenRowsAndColumns_onlyChangesVisibleCellsIncludingUndoRedo() {
        spreadsheet.setSelection("A1");
        paste("[\"A1\\tB1\\tC1\\nA2\\tB2\\tC2\\nA3\\tB3\\tC3\"]");
        spreadsheet.setRowHidden(1, true);
        spreadsheet.setColumnHidden(1, true);
        spreadsheet.setSelection("A1:C3");
        var event = new AtomicReference<CellValueChangeEvent>();
        spreadsheet.addCellValueChangeListener(event::set);
        var sheetName = spreadsheet.getActiveSheet().getSheetName();
        var visibleCells = Set.of(
                new CellReference(sheetName, 0, 0, false, false),
                new CellReference(sheetName, 0, 2, false, false),
                new CellReference(sheetName, 2, 0, false, false),
                new CellReference(sheetName, 2, 2, false, false));

        cut();

        for (var reference : visibleCells) {
            Assertions.assertEquals("",
                    spreadsheet.getCell(reference.getRow(), reference.getCol())
                            .getStringCellValue());
        }
        Assertions.assertEquals(visibleCells, event.get().getChangedCells());

        spreadsheet.getCell("B2").setCellValue("hidden edit");
        undo();

        Assertions.assertEquals("A1", getCellValue("A1"));
        Assertions.assertEquals("C1", getCellValue("C1"));
        Assertions.assertEquals("A3", getCellValue("A3"));
        Assertions.assertEquals("C3", getCellValue("C3"));
        Assertions.assertEquals(visibleCells, event.get().getChangedCells());

        TestHelper.fireClientEvent(spreadsheet, "onRedo", "[]");

        for (var reference : visibleCells) {
            Assertions.assertNull(spreadsheet.getCell(reference.getRow(),
                    reference.getCol()));
        }
        Assertions.assertEquals(visibleCells, event.get().getChangedCells());
        Assertions.assertEquals("B1", getCellValue("B1"));
        Assertions.assertEquals("A2", getCellValue("A2"));
        Assertions.assertEquals("hidden edit", getCellValue("B2"));
        Assertions.assertEquals("C2", getCellValue("C2"));
        Assertions.assertEquals("B3", getCellValue("B3"));
    }

    @Test
    void cut_hiddenLockedCells_doesNotBlockVisibleTargets() {
        lockCell("B1");
        var unlockedStyle = spreadsheet.getWorkbook().createCellStyle();
        unlockedStyle.setLocked(false);
        spreadsheet.createCell(0, 0, "A1").setCellStyle(unlockedStyle);
        spreadsheet.createCell(0, 2, "C1").setCellStyle(unlockedStyle);
        spreadsheet.setColumnHidden(1, true);
        spreadsheet.setSelection("A1:C1");
        var event = new AtomicReference<ProtectedEditEvent>();
        spreadsheet.addProtectedEditListener(event::set);

        cut();

        Assertions.assertNull(event.get());
        Assertions.assertEquals("", getCellValue("A1"));
        Assertions.assertEquals("", getCellValue("C1"));
        Assertions.assertEquals("locked", getCellValue("B1"));
    }

    @Test
    void cut_hiddenSelectedCell_keepsValueWithoutEventOrUndoCommand() {
        spreadsheet.createCell(0, 0, "hidden");
        spreadsheet.setRowHidden(0, true);
        spreadsheet.setSelection("A1");
        var event = new AtomicReference<CellValueChangeEvent>();
        spreadsheet.addCellValueChangeListener(event::set);
        spreadsheet.getSpreadsheetHistoryManager().clear();

        cut();

        Assertions.assertEquals("hidden", getCellValue("A1"));
        Assertions.assertNull(event.get());
        Assertions.assertFalse(
                spreadsheet.getSpreadsheetHistoryManager().canUndo());
    }

    private String getCellValue(String cellAddress) {
        return spreadsheet.getCell(cellAddress).getStringCellValue();
    }

    private void paste(String clipboardContent) {
        TestHelper.fireClientEvent(spreadsheet, "onPaste", clipboardContent);
    }

    private void undo() {
        TestHelper.fireClientEvent(spreadsheet, "onUndo", "[]");
    }

    private void cut() {
        TestHelper.fireClientEvent(spreadsheet, "clearSelectedCellsOnCut",
                "[]");
    }

    private void lockSheet() {
        spreadsheet.setSheetProtected(0, "password");
    }

    private void lockCell(String cellAddress) {
        lockSheet();
        var cellReference = new CellReference(cellAddress);
        spreadsheet.createCell(cellReference.getRow(), cellReference.getCol(),
                "locked");
        var lockedCellStyle = spreadsheet.getActiveSheet().getWorkbook()
                .createCellStyle();
        lockedCellStyle.setLocked(true);
        spreadsheet.getCell(cellAddress).setCellStyle(lockedCellStyle);
    }

}
