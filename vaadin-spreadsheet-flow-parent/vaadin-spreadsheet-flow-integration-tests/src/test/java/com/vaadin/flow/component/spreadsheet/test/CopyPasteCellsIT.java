/**
 * Copyright 2000-2026 Vaadin Ltd.
 *
 * This program is available under Vaadin Commercial License and Service Terms.
 *
 * See {@literal <https://vaadin.com/commercial-license-and-service-terms>} for the full
 * license.
 */
package com.vaadin.flow.component.spreadsheet.test;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedCondition;

import com.vaadin.flow.component.spreadsheet.testbench.SpreadsheetElement;
import com.vaadin.flow.testutil.TestPath;

@TestPath("vaadin-spreadsheet")
public class CopyPasteCellsIT extends AbstractSpreadsheetIT {

    @Before
    public void init() {
        open();
    }

    @Test
    public void spreadsheetHandlerOnPaste_PasteCellsWhichOtherCellsDependingOn_UpdatesDependentCells() {
        createNewSpreadsheet();
        final SpreadsheetElement spreadsheet = $(SpreadsheetElement.class)
                .first();
        spreadsheet.getCellAt("A1").setValue("1");
        spreadsheet.getCellAt("A2").setValue("2");
        spreadsheet.getCellAt("A3").setValue("3");
        spreadsheet.getCellAt("B3").setValue("=A3+1");
        spreadsheet.getCellAt("E4").setValue("=E3+10");

        copyPasteRegion("A3", "B3", "D3", false);
        final String expectedValue = "14";
        waitUntil(new ExpectedCondition<Object>() {
            @Override
            public Object apply(WebDriver webDriver) {
                return spreadsheet.getCellAt("E4").getValue()
                        .equals(expectedValue);
            }
        });
    }

    @Test
    public void copyRangeEndingInEmptyRow_paste_clearsMatchingTargetCell() {
        createNewSpreadsheet();
        final SpreadsheetElement spreadsheet = $(SpreadsheetElement.class)
                .first();
        spreadsheet.getCellAt("A1").setValue("1");
        spreadsheet.getCellAt("C2").setValue("original");
        spreadsheet.getCellAt("C3").setValue("original");
        spreadsheet.getCellAt("C4").setValue("unchanged");

        selectRegion("A1", "A3");
        copy();
        clickCell("C1");
        waitUntil(driver -> "C1".equals(getSelectionFormula()));
        paste();

        waitUntil(driver -> "1".equals(spreadsheet.getCellAt("C1").getValue()));
        Assert.assertEquals("", spreadsheet.getCellAt("C2").getValue());
        Assert.assertEquals("", spreadsheet.getCellAt("C3").getValue());
        Assert.assertEquals("unchanged",
                spreadsheet.getCellAt("C4").getValue());
    }

    private void copyPasteRegion(String startCopyCell, String endCopyCell,
            String pasteStartCell, boolean clearLog) {
        selectRegion(startCopyCell, endCopyCell);
        copy();
        clickCell(pasteStartCell);

        waitUntil(new ExpectedCondition<Boolean>() {
            @Override
            public Boolean apply(WebDriver webDriver) {
                return "D3".equals(getSelectionFormula());
            }
        });
        paste();
    }
}
