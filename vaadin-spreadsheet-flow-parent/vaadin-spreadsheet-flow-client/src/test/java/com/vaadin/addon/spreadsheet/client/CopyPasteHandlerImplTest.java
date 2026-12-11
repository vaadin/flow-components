/**
 * Copyright 2000-2026 Vaadin Ltd.
 *
 * This program is available under Vaadin Commercial License and Service Terms.
 *
 * See {@literal <https://vaadin.com/commercial-license-and-service-terms>} for the full
 * license.
 */
package com.vaadin.addon.spreadsheet.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.google.gwt.core.client.GWT;

class CopyPasteHandlerImplTest {
    private SheetWidget widget;
    private SheetHandler sheetHandler;
    private CopyPasteHandlerImpl handler;

    @BeforeEach
    void init() {
        try (var gwt = mockStatic(GWT.class)) {
            widget = mock(SheetWidget.class);
        }
        sheetHandler = mock(SheetHandler.class);
        when(widget.getSheetHandler()).thenReturn(sheetHandler);
        when(widget.isCoherentSelection()).thenReturn(true);
        when(widget.getSelectionLeftCol()).thenReturn(1);
        when(widget.getSelectionRightCol()).thenReturn(3);
        when(widget.getSelectionTopRow()).thenReturn(1);
        when(widget.getSelectionBottomRow()).thenReturn(3);
        for (int row = 1; row <= 3; row++) {
            for (int col = 1; col <= 3; col++) {
                when(widget.getCellValue(col, row)).thenReturn(row + ":" + col);
            }
        }
        handler = new CopyPasteHandlerImpl(widget);
    }

    @Test
    void copy_visibleCells_preservesRowsAndColumns() {
        assertEquals("1:1\t1:2\t1:3\n2:1\t2:2\t2:3\n3:1\t3:2\t3:3",
                handler.getClipboardText());
        for (int col = 1; col <= 3; col++) {
            verify(sheetHandler, times(1)).isColumnHidden(col);
        }
    }

    @Test
    void copy_hiddenRowsAndColumns_omitsHiddenValues() {
        when(sheetHandler.isRowHidden(2)).thenReturn(true);
        when(sheetHandler.isColumnHidden(2)).thenReturn(true);

        assertEquals("1:1\t1:3\n3:1\t3:3", handler.getClipboardText());
    }

    @Test
    void copy_hiddenSelectionEdges_hasNoExtraSeparators() {
        when(sheetHandler.isRowHidden(1)).thenReturn(true);
        when(sheetHandler.isRowHidden(3)).thenReturn(true);
        when(sheetHandler.isColumnHidden(1)).thenReturn(true);
        when(sheetHandler.isColumnHidden(3)).thenReturn(true);

        assertEquals("2:2", handler.getClipboardText());
    }

    @Test
    void copy_emptyVisibleCells_preservesSeparators() {
        when(sheetHandler.isRowHidden(2)).thenReturn(true);
        when(sheetHandler.isColumnHidden(2)).thenReturn(true);
        when(widget.getCellValue(1, 1)).thenReturn(null);
        when(widget.getCellValue(3, 1)).thenReturn("");
        when(widget.getCellValue(1, 3)).thenReturn(null);
        when(widget.getCellValue(3, 3)).thenReturn(null);

        assertEquals("\t\n\t", handler.getClipboardText());
    }

    @Test
    void paste_forwardsText() {
        handler.onPaste("pasted");

        verify(sheetHandler).onSheetPaste("pasted");
    }

    @Test
    void paste_customOverrideReceivesText() {
        var calls = new ArrayList<String>();
        handler = new CopyPasteHandlerImpl(widget) {
            @Override
            public void onPaste(String text) {
                calls.add(text);
                super.onPaste(text);
            }
        };

        handler.onPaste("external");
        handler.onPaste("legacy");

        assertEquals(List.of("external", "legacy"), calls);
        verify(sheetHandler).onSheetPaste("external");
        verify(sheetHandler).onSheetPaste("legacy");
    }

    @Test
    void copy_allColumnsHidden_hasNoClipboardValues() {
        for (int col = 1; col <= 3; col++) {
            when(sheetHandler.isColumnHidden(col)).thenReturn(true);
        }

        assertEquals("", handler.getClipboardText());
    }
}
