/**
 * Copyright 2000-2026 Vaadin Ltd.
 *
 * This program is available under Vaadin Commercial License and Service Terms.
 *
 * See {@literal <https://vaadin.com/commercial-license-and-service-terms>} for the full
 * license.
 */
package com.vaadin.addon.spreadsheet.client;

import java.util.ArrayList;
import java.util.List;

import com.vaadin.addon.spreadsheet.client.CopyPasteTextBox.CopyPasteHandler;

/**
 * The class that binds the {@link CopyPasteTextBox} and
 * {@link SpreadsheetWidget} together; copy operations are put into this class,
 * because we have the necessary info available. Hidden rows and columns are
 * omitted from the clipboard text. Paste is delegated to server-side.
 *
 * @author Thomas Mattsson / Vaadin Ltd.
 *
 */
public class CopyPasteHandlerImpl implements CopyPasteHandler {

    private SheetWidget sheetWidget;
    private String lastCopiedText;

    public CopyPasteHandlerImpl(SheetWidget sheetWidget) {
        this.sheetWidget = sheetWidget;
    }

    @Override
    public void onPaste(String text) {
        boolean internalCopy = lastCopiedText != null
                && lastCopiedText.equals(text);
        lastCopiedText = null;
        sheetWidget.getSheetHandler().onSheetPaste(text, internalCopy);
    }

    @Override
    public void onCut() {
        if (sheetWidget.isCoherentSelection()) {
            sheetWidget.clearSelectedCellsOnCut();
        }
    }

    @Override
    public void onCopy() {
        // NO-OP; TODO should we notify server-side?
    }

    @Override
    public String getClipboardText() {

        if (sheetWidget.isCoherentSelection()) {
            int xMax = sheetWidget.getSelectionRightCol();
            int xMin = sheetWidget.getSelectionLeftCol();
            int yMin = sheetWidget.getSelectionTopRow();
            int yMax = sheetWidget.getSelectionBottomRow();

            List<Integer> visibleColumns = new ArrayList<>();
            for (int col = xMin; col <= xMax; col++) {
                if (!sheetWidget.getSheetHandler().isColumnHidden(col)) {
                    visibleColumns.add(col);
                }
            }

            StringBuilder sb = new StringBuilder();

            boolean firstRow = true;
            for (int row = yMin; row <= yMax; row++) {
                if (sheetWidget.getSheetHandler().isRowHidden(row)) {
                    continue;
                }
                boolean firstColumn = true;
                for (int col : visibleColumns) {
                    if (firstColumn) {
                        if (!firstRow) {
                            sb.append("\n");
                        }
                        firstRow = false;
                    } else {
                        sb.append("\t");
                    }
                    firstColumn = false;
                    String cellValue = sheetWidget.getCellValue(col, row);
                    if (cellValue != null) {
                        sb.append(cellValue);
                    }
                }
            }

            String result = sb.toString();
            lastCopiedText = result;
            return result;
        }
        lastCopiedText = null;
        return "non-continous selection, can't copy";
    }

}
