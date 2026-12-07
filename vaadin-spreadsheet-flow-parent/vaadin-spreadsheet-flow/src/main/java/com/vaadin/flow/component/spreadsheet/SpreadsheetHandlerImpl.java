/**
 * Copyright 2000-2026 Vaadin Ltd.
 *
 * This program is available under Vaadin Commercial License and Service Terms.
 *
 * See {@literal <https://vaadin.com/commercial-license-and-service-terms>} for the full
 * license.
 */
package com.vaadin.flow.component.spreadsheet;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.StringTokenizer;

import org.apache.poi.ss.SpreadsheetVersion;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.ClientAnchor;
import org.apache.poi.ss.usermodel.Comment;
import org.apache.poi.ss.usermodel.CreationHelper;
import org.apache.poi.ss.usermodel.Drawing;
import org.apache.poi.ss.usermodel.RichTextString;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellAddress;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.ss.util.CellReference;

import com.vaadin.flow.component.spreadsheet.Spreadsheet.CellValueChangeEvent;
import com.vaadin.flow.component.spreadsheet.Spreadsheet.ProtectedEditEvent;
import com.vaadin.flow.component.spreadsheet.command.CellValueCommand;
import com.vaadin.flow.component.spreadsheet.rpc.SpreadsheetServerRpc;

/**
 * Implementation of the Spreadsheet Server RPC interface.
 * 
 * @since 23.1
 */
@SuppressWarnings("serial")
public class SpreadsheetHandlerImpl implements SpreadsheetServerRpc {

    private Spreadsheet spreadsheet;

    public SpreadsheetHandlerImpl(Spreadsheet spreadsheet) {
        this.spreadsheet = spreadsheet;
    }

    @Override
    public void onSheetScroll(int firstRow, int firstColumn, int lastRow,
            int lastColumn) {
        spreadsheet.onSheetScroll(firstRow, firstColumn, lastRow, lastColumn);
    }

    @Override
    public void cellSelected(int row, int column,
            boolean discardOldRangeSelection) {
        spreadsheet.getCellSelectionManager().onCellSelected(row, column,
                discardOldRangeSelection);
    }

    @Override
    public void sheetAddressChanged(String value) {
        spreadsheet.getCellSelectionManager().onSheetAddressChanged(value,
                false);
    }

    @Override
    public void cellRangeSelected(int row1, int col1, int row2, int col2) {
        spreadsheet.getCellSelectionManager().onCellRangeSelected(row1, col1,
                row2, col2);
    }

    /* */
    @Override
    public void cellRangePainted(int selectedCellRow, int selectedCellColumn,
            int row1, int col1, int row2, int col2) {
        spreadsheet.getCellSelectionManager().onCellRangePainted(
                selectedCellRow, selectedCellColumn, row1, col1, row2, col2);
    }

    @Override
    public void cellAddedToSelectionAndSelected(int row, int column) {
        spreadsheet.getCellSelectionManager()
                .onCellAddToSelectionAndSelected(row, column);
    }

    @Override
    public void cellsAddedToRangeSelection(int row1, int col1, int row2,
            int col2) {
        spreadsheet.getCellSelectionManager().onCellsAddedToRangeSelection(row1,
                col1, row2, col2);
    }

    @Override
    public void rowSelected(int row, int firstColumnIndex) {
        spreadsheet.getCellSelectionManager().onRowSelected(row,
                firstColumnIndex);
    }

    @Override
    public void rowAddedToRangeSelection(int row, int firstColumnIndex) {
        spreadsheet.getCellSelectionManager().onRowAddedToRangeSelection(row,
                firstColumnIndex);
    }

    @Override
    public void columnSelected(int col, int firstRowIndex) {
        spreadsheet.getCellSelectionManager().onColumnSelected(firstRowIndex,
                col);
    }

    @Override
    public void columnAddedToSelection(int firstRowIndex, int column) {
        spreadsheet.getCellSelectionManager()
                .onColumnAddedToSelection(firstRowIndex, column);
    }

    /* the actual selected cell hasn't changed */
    @Override
    public void selectionIncreasePainted(int r1, int c1, int r2, int c2) {
        spreadsheet.getCellShifter().onSelectionIncreasePainted(r1, c1, r2, c2);
    }

    /* the actual selected cell hasn't changed */
    @Override
    public void selectionDecreasePainted(int r, int c) {
        spreadsheet.getCellShifter().onSelectionDecreasePainted(r, c);
    }

    @Override
    public void cellValueEdited(int row, int col, String value) {
        if (spreadsheet.isCellLocked(new CellAddress(row - 1, col - 1))) {
            protectedCellWriteAttempted();
            return;
        }
        spreadsheet.getCellValueManager().onCellValueChange(col, row, value);
    }

    @Override
    public void sheetSelected(int tabIndex, int scrollLeft, int scrollTop) {
        spreadsheet.onSheetSelected(tabIndex, scrollLeft, scrollTop);
    }

    @Override
    public void sheetRenamed(int sheetIndex, String sheetName) {
        spreadsheet.onSheetRename(sheetIndex, sheetName);
    }

    @Override
    public void sheetCreated(int scrollLeft, int scrollTop) {
        spreadsheet.onNewSheetCreated(scrollLeft, scrollTop);
    }

    @Override
    public void deleteSelectedCells() {
        spreadsheet.getCellValueManager().onDeleteSelectedCells();
    }

    @Override
    public void linkCellClicked(int row, int column) {
        spreadsheet.onLinkCellClick(row, column);
    }

    @Override
    public void contextMenuOpenOnSelection(int row, int column) {
        spreadsheet.getContextMenuManager().onContextMenuOpenOnSelection(row,
                column);
    }

    @Override
    public void rowHeaderContextMenuOpen(int rowIndex) {
        spreadsheet.getContextMenuManager()
                .onRowHeaderContextMenuOpen(rowIndex);
    }

    @Override
    public void columnHeaderContextMenuOpen(int columnIndex) {
        spreadsheet.getContextMenuManager()
                .onColumnHeaderContextMenuOpen(columnIndex);
    }

    @Override
    public void actionOnCurrentSelection(String actionKey) {
        spreadsheet.getContextMenuManager()
                .onActionOnCurrentSelection(actionKey);
    }

    @Override
    public void actionOnRowHeader(String actionKey) {
        spreadsheet.getContextMenuManager().onActionOnRowHeader(actionKey);
    }

    @Override
    public void actionOnColumnHeader(String actionKey) {
        spreadsheet.getContextMenuManager().onActionOnColumnHeader(actionKey);
    }

    @Override
    public void contextMenuClosed() {
        spreadsheet.getContextMenuManager().onContextMenuClosed();
    }

    @Override
    public void rowsResized(Map<Integer, Float> newRowSizes, int row1, int col1,
            int row2, int col2) {
        spreadsheet.onRowResized(newRowSizes, row1, col1, row2, col2);
    }

    @Override
    public void columnResized(Map<Integer, Integer> newColumnSizes, int row1,
            int col1, int row2, int col2) {
        spreadsheet.onColumnResized(newColumnSizes, row1, col1, row2, col2);
    }

    @Override
    public void onRowAutofit(int rowIndex) {
        spreadsheet.onRowHeaderDoubleClick(rowIndex - 1);
    }

    @Override
    public void onColumnAutofit(int columnIndex) {
        spreadsheet.onColumnAutofit(columnIndex - 1);
    }

    @Override
    public void onUndo() {
        spreadsheet.getSpreadsheetHistoryManager().undo();
    }

    @Override
    public void onRedo() {
        spreadsheet.getSpreadsheetHistoryManager().redo();
    }

    @Override
    public void setCellStyleWidthRatios(
            HashMap<Integer, Float> cellStyleWidthRatioMap) {
        spreadsheet.getCellValueManager()
                .onCellStyleWidthRatioUpdate(cellStyleWidthRatioMap);
    }

    @Override
    public void onConnectorInit() {
        spreadsheet.onConnectorInit();
    }

    @Override
    public void protectedCellWriteAttempted() {
        spreadsheet.fireEvent(new ProtectedEditEvent(spreadsheet));
    }

    @Override
    public void onPaste(String text, boolean internalCopy) {
        Workbook workbook = spreadsheet.getWorkbook();
        Sheet activesheet = workbook.getSheetAt(workbook.getActiveSheetIndex());

        CellReference selectedCellReference = spreadsheet
                .getSelectedCellReference();

        String[] lines;
        if (text.indexOf("\r\n") > -1) {
            if (!internalCopy && text.endsWith("\r\n")) {
                text = text.substring(0, text.length() - 2);
            }
            lines = text.split("\r\n", -1);
        } else if (text.indexOf("\n") > -1) {
            if (!internalCopy && text.endsWith("\n")) {
                text = text.substring(0, text.length() - 1);
            }
            lines = text.split("\n", -1);
        } else {
            if (!internalCopy && text.endsWith("\r")) {
                text = text.substring(0, text.length() - 1);
            }
            lines = text.split("\r", -1);
        }

        int pasteHeight = lines.length;
        int pasteWidth = 1;
        for (String line : lines) {
            String[] tokens = splitOnTab(line);
            pasteWidth = Math.max(pasteWidth, tokens.length);
        }

        int rowIndex = selectedCellReference.getRow();
        int colIndex = selectedCellReference.getCol();

        SpreadsheetVersion version = workbook.getSpreadsheetVersion();
        List<Integer> targetRows = new ArrayList<>();
        for (int row = rowIndex; row <= version.getLastRowIndex()
                && targetRows.size() < pasteHeight; row++) {
            if (!spreadsheet.isRowHidden(row)) {
                targetRows.add(row);
            }
        }
        if (targetRows.size() < pasteHeight) {
            throw new IllegalArgumentException(
                    "Paste range exceeds the spreadsheet row limit");
        }
        List<Integer> targetColumns = new ArrayList<>();
        for (int col = colIndex; col <= version.getLastColumnIndex()
                && targetColumns.size() < pasteWidth; col++) {
            if (!spreadsheet.isColumnHidden(col)) {
                targetColumns.add(col);
            }
        }
        if (targetColumns.size() < pasteWidth) {
            throw new IllegalArgumentException(
                    "Paste range exceeds the spreadsheet column limit");
        }
        CellRangeAddress affectedRange = new CellRangeAddress(targetRows.get(0),
                targetRows.get(pasteHeight - 1), targetColumns.get(0),
                targetColumns.get(pasteWidth - 1));

        // Check for protected cells at target
        Set<CellReference> changedCells = new HashSet<>();
        for (int row : targetRows) {
            for (int col : targetColumns) {
                CellAddress cellAddress = new CellAddress(row, col);
                if (spreadsheet.isCellLocked(cellAddress)) {
                    protectedCellWriteAttempted();
                    return;
                }
                changedCells.add(new CellReference(activesheet.getSheetName(),
                        row, col, false, false));
            }
        }

        CellValueCommand command = new CellValueCommand(spreadsheet);
        command.captureCellValues(changedCells.toArray(new CellReference[0]));

        if (affectedRange.getLastRow() >= spreadsheet.getRows()) {
            spreadsheet.setMaxRows(affectedRange.getLastRow() + 1);
        }
        if (affectedRange.getLastColumn() >= spreadsheet.getColumns()) {
            spreadsheet.setMaxColumns(affectedRange.getLastColumn() + 1);
        }

        for (int i = 0; i < pasteHeight; i++) {
            String line = lines[i];
            int targetRow = targetRows.get(i);
            Row row = activesheet.getRow(targetRow);
            if (row == null) {
                row = activesheet.createRow(targetRow);
            }
            String[] tokens = splitOnTab(line);
            for (int j = 0; j < pasteWidth; j++) {
                int targetColumn = targetColumns.get(j);
                Cell cell = row.getCell(targetColumn);
                if (cell == null) {
                    cell = row.createCell(targetColumn);
                }
                if (j < tokens.length) {
                    String cellContent = tokens[j];
                    Double numVal = SpreadsheetUtil.parseNumber(cell,
                            cellContent, spreadsheet.getLocale());
                    if (numVal != null) {
                        cell.setCellValue(numVal);
                    } else {
                        cell.setCellValue(cellContent);
                    }
                } else {
                    cell.setBlank();
                    spreadsheet.markCellAsDeleted(cell, true);
                }

                spreadsheet.getCellValueManager().markCellForUpdate(cell);
                spreadsheet.getCellValueManager().getFormulaEvaluator()
                        .notifyUpdateCell(cell);
            }
        }

        spreadsheet.getSpreadsheetHistoryManager().addCommand(command);
        spreadsheet.updateMarkedCells();
        // re-set selection to copied area
        spreadsheet.setSelectionRange(affectedRange.getFirstRow(),
                affectedRange.getFirstColumn(), affectedRange.getLastRow(),
                affectedRange.getLastColumn());

        fireCellValueChangeEvent(changedCells);
    }

    private void fireCellValueChangeEvent(Set<CellReference> cells) {
        spreadsheet.fireEvent(new CellValueChangeEvent(spreadsheet, cells));
    }

    /**
     * Splits tab-delimited string into an array of Strings, inserting empty
     * strings between any tab characters and the beginning and end of the line
     * if it would be a tab. Length of array will equal number of tabs + 1.
     * <p>
     * E.g.<br/>
     * "1\t2" - {"1","2"}<br/>
     * "\t\t" - {"","",""}<br/>
     *
     * @param line
     *            input
     * @return output string parts split at tabs
     */
    private static String[] splitOnTab(String line) {

        List<String> list = new LinkedList<String>();
        StringTokenizer tokenizer = new StringTokenizer(line, "\t", true);

        // marker for when last token is a tab, meaning we need one
        // additional empty string
        boolean lastCharWasTab = false;

        while (tokenizer.hasMoreTokens()) {

            String content = tokenizer.nextToken();

            if (content.equals("\t")) {
                // empty content; insert empty string here
                content = "";

                if (!tokenizer.hasMoreTokens()) {
                    lastCharWasTab = true;
                }

            } else {
                // normal cell content, value in 'content'

                // skip to next content by skipping tab token
                // (we process 'content\t' on the same loop)
                if (tokenizer.countTokens() > 1) {
                    tokenizer.nextToken();
                } else if (tokenizer.countTokens() == 1) {
                    // if the tab is the last char we need to mark it
                    tokenizer.nextToken();
                    lastCharWasTab = true;
                }
            }

            list.add(content);

            if (lastCharWasTab) {
                list.add("");
            }
        }

        return list.toArray(new String[list.size()]);
    }

    /**
     * Clears values from selected cells in visible rows and columns.
     */
    @Override
    public void clearSelectedCellsOnCut() {
        List<Cell> targetCells = new ArrayList<Cell>();
        Set<CellReference> targetReferences = new HashSet<>();
        for (CellReference reference : spreadsheet
                .getSelectedCellReferences()) {
            if (spreadsheet.isRowHidden(reference.getRow())
                    || spreadsheet.isColumnHidden(reference.getCol())) {
                continue;
            }
            Cell cell = spreadsheet.getCell(reference.getRow(),
                    reference.getCol());
            if (cell != null) {
                if (spreadsheet.isCellLocked(cell.getAddress())) {
                    protectedCellWriteAttempted();
                    return;
                }
                targetCells.add(cell);
            }
            targetReferences.add(reference);
        }
        if (targetReferences.isEmpty()) {
            return;
        }
        CellValueCommand command = new CellValueCommand(spreadsheet);
        command.captureCellValues(
                targetReferences.toArray(new CellReference[0]));
        spreadsheet.getSpreadsheetHistoryManager().addCommand(command);

        for (Cell targetCell : targetCells) {
            targetCell.setBlank();
            spreadsheet.markCellAsDeleted(targetCell, true);
        }

        fireCellValueChangeEvent(targetReferences);
        spreadsheet.refreshAllCellValues();
    }

    @Override
    public void updateCellComment(String text, int col, int row) {
        if (spreadsheet.isCellLocked(new CellAddress(row - 1, col - 1))) {
            protectedCellWriteAttempted();
            return;
        }
        CreationHelper factory = spreadsheet.getWorkbook().getCreationHelper();
        RichTextString str = factory.createRichTextString(text);
        Cell cell = getOrCreateCell(spreadsheet.getActiveSheet(), row - 1,
                col - 1); // poi is 0 based, but spreadsheet is 1 based
        Comment comment = cell.getCellComment();
        if (comment == null) {
            Drawing<?> drawingPatriarch = spreadsheet.getActiveSheet()
                    .createDrawingPatriarch();
            ClientAnchor anchor = factory.createClientAnchor();
            anchor.setCol1(cell.getColumnIndex());
            anchor.setCol2(cell.getColumnIndex());
            anchor.setRow1(cell.getRowIndex());
            anchor.setRow2(cell.getRowIndex());
            comment = drawingPatriarch.createCellComment(anchor);
            cell.setCellComment(comment);
        }
        comment.setString(str);
    }

    public Cell getOrCreateCell(Sheet sheet, int rowIdx, int colIdx) {
        Row row = sheet.getRow(rowIdx);
        if (row == null) {
            row = sheet.createRow(rowIdx);
        }

        Cell cell = row.getCell(colIdx);
        if (cell == null) {
            cell = row.createCell(colIdx);
        }

        return cell;
    }

    @Override
    public void setGroupingCollapsed(boolean isCols, int colIndex,
            boolean collapsed) {
        spreadsheet.setGroupingCollapsed(isCols, colIndex, collapsed);
    }

    @Override
    public void levelHeaderClicked(boolean isCols, int level) {
        spreadsheet.levelHeaderClicked(isCols, level);
    }

    public void onPopupButtonClick(int row, int column) {
        spreadsheet.onPopupButtonClick(row, column);
    }

    public void onPopupClose(int row, int column) {
        spreadsheet.onPopupClose(row, column);
    }
}
