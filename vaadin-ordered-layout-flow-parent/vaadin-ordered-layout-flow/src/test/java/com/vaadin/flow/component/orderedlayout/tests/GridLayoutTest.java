/*
 * Copyright 2000-2026 Vaadin Ltd.
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not
 * use this file except in compliance with the License. You may obtain a copy of
 * the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the
 * License for the specific language governing permissions and limitations under
 * the License.
 */
package com.vaadin.flow.component.orderedlayout.tests;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.vaadin.flow.component.ClickNotifier;
import com.vaadin.flow.component.HasComponents;
import com.vaadin.flow.component.HasSize;
import com.vaadin.flow.component.HasStyle;
import com.vaadin.flow.component.Unit;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.FlexComponent.Alignment;
import com.vaadin.flow.component.orderedlayout.GridLayout;
import com.vaadin.flow.dom.Style;

class GridLayoutTest {

    private static final String DEFAULT_SPACING = "var(--vaadin-gap-s, 8px)";
    private static final String COLUMNS = "grid-template-columns";
    private static final String ROWS = "grid-template-rows";

    private GridLayout layout;
    private Div item;
    private Div otherItem;

    @BeforeEach
    void setup() {
        layout = new GridLayout();
        item = new Div();
        otherItem = new Div();
        layout.add(item, otherItem);
    }

    @Test
    void implementsMixins() {
        Assertions.assertInstanceOf(HasComponents.class, layout);
        Assertions.assertInstanceOf(HasSize.class, layout);
        Assertions.assertInstanceOf(HasStyle.class, layout);
        Assertions.assertInstanceOf(ClickNotifier.class, layout);
    }

    @Test
    void defaultConstructor_isGridWithDefaultSpacing() {
        layout = new GridLayout();
        Assertions.assertEquals("div", layout.getElement().getTag());
        Assertions.assertEquals("grid", getStyle("display"));
        Assertions.assertEquals(DEFAULT_SPACING, getStyle("column-gap"));
        Assertions.assertEquals(DEFAULT_SPACING, getStyle("row-gap"));
        Assertions.assertNull(getStyle(COLUMNS));
        Assertions.assertNull(getStyle(ROWS));
        Assertions.assertEquals(0, layout.getChildren().count());
    }

    @Test
    void columnsConstructor_setsColumns() {
        layout = new GridLayout(3);
        Assertions.assertEquals(3, layout.getColumns());
        Assertions.assertEquals("repeat(3, minmax(0, 1fr))", getStyle(COLUMNS));
        Assertions.assertEquals(0, layout.getChildren().count());
    }

    @Test
    void childrenConstructor_addsChildren() {
        Span first = new Span();
        Span second = new Span();
        layout = new GridLayout(first, second);
        Assertions.assertEquals(2, layout.getChildren().count());
        Assertions.assertEquals(first, layout.getChildren().findFirst().get());
        Assertions.assertNull(layout.getColumns());
    }

    @Test
    void setColumns_getColumns() {
        Assertions.assertNull(layout.getColumns());
        Assertions.assertNull(getStyle(COLUMNS));

        layout.setColumns(4);
        Assertions.assertEquals(4, layout.getColumns());
        Assertions.assertEquals("repeat(4, minmax(0, 1fr))", getStyle(COLUMNS));

        layout.setColumns(null);
        Assertions.assertNull(layout.getColumns());
        Assertions.assertNull(getStyle(COLUMNS));
    }

    @Test
    void setColumns_invalidCount_throws() {
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> layout.setColumns(0));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> new GridLayout(-1));
        Assertions.assertNull(layout.getColumns());
    }

    @Test
    void setMinimumColumnWidth_getMinimumColumnWidth() {
        Assertions.assertNull(layout.getMinimumColumnWidth());

        layout.setMinimumColumnWidth("200px");
        Assertions.assertEquals("200px", layout.getMinimumColumnWidth());
        Assertions.assertEquals(
                "repeat(auto-fill, minmax(min(200px, 100%), 1fr))",
                getStyle(COLUMNS));

        layout.setMinimumColumnWidth(15, Unit.REM);
        Assertions.assertEquals("15.0rem", layout.getMinimumColumnWidth());
        Assertions.assertEquals(
                "repeat(auto-fill, minmax(min(15.0rem, 100%), 1fr))",
                getStyle(COLUMNS));

        layout.setMinimumColumnWidth(null);
        Assertions.assertNull(layout.getMinimumColumnWidth());
        Assertions.assertNull(getStyle(COLUMNS));
    }

    @Test
    void setMinimumColumnWidth_withColumns_columnsAreTheMaximum() {
        layout.setColumns(3);
        layout.setMinimumColumnWidth("200px");
        Assertions.assertEquals(
                "repeat(auto-fill, minmax(max(min(200px, 100%), 100% / 4 + 0.1%), 1fr))",
                getStyle(COLUMNS));

        layout.setColumns(1);
        Assertions.assertEquals(
                "repeat(auto-fill, minmax(max(min(200px, 100%), 100% / 2 + 0.1%), 1fr))",
                getStyle(COLUMNS));

        layout.setColumns(null);
        Assertions.assertEquals(
                "repeat(auto-fill, minmax(min(200px, 100%), 1fr))",
                getStyle(COLUMNS));

        layout.setColumns(2);
        layout.setMinimumColumnWidth(null);
        Assertions.assertEquals("repeat(2, minmax(0, 1fr))", getStyle(COLUMNS));
    }

    @Test
    void setMinimumColumnWidth_individualColumnSizesNotUsed() {
        layout.setColumns(2);
        layout.setColumnWidth(0, "100px");
        layout.setColumnFlexGrow(1, 2);
        layout.setMinimumColumnWidth("200px");
        Assertions.assertEquals(
                "repeat(auto-fill, minmax(max(min(200px, 100%), 100% / 3 + 0.1%), 1fr))",
                getStyle(COLUMNS));

        layout.setMinimumColumnWidth(null);
        Assertions.assertEquals("100px minmax(0, 2fr)", getStyle(COLUMNS));
    }

    @Test
    void setColumnWidth_getColumnWidth() {
        layout.setColumns(3);
        Assertions.assertNull(layout.getColumnWidth(0));

        layout.setColumnWidth(0, "200px");
        Assertions.assertEquals("200px", layout.getColumnWidth(0));
        Assertions.assertNull(layout.getColumnWidth(1));
        Assertions.assertEquals("200px minmax(0, 1fr) minmax(0, 1fr)",
                getStyle(COLUMNS));

        layout.setColumnWidth(2, 10, Unit.REM);
        Assertions.assertEquals("10.0rem", layout.getColumnWidth(2));
        Assertions.assertEquals("200px minmax(0, 1fr) 10.0rem",
                getStyle(COLUMNS));

        layout.setColumnWidth(0, null);
        layout.setColumnWidth(2, null);
        Assertions.assertNull(layout.getColumnWidth(0));
        Assertions.assertEquals("repeat(3, minmax(0, 1fr))", getStyle(COLUMNS));
    }

    @Test
    void setColumnFlexGrow_getColumnFlexGrow() {
        layout.setColumns(3);
        Assertions.assertEquals(1, layout.getColumnFlexGrow(1));

        layout.setColumnFlexGrow(1, 2);
        Assertions.assertEquals(2, layout.getColumnFlexGrow(1));
        Assertions.assertEquals(1, layout.getColumnFlexGrow(0));
        Assertions.assertEquals("minmax(0, 1fr) minmax(0, 2fr) minmax(0, 1fr)",
                getStyle(COLUMNS));

        layout.setColumnFlexGrow(0, 0);
        layout.setColumnFlexGrow(2, 0.5);
        Assertions.assertEquals(0, layout.getColumnFlexGrow(0));
        Assertions.assertEquals("auto minmax(0, 2fr) minmax(0, 0.5fr)",
                getStyle(COLUMNS));

        layout.setColumnFlexGrow(0, 1);
        layout.setColumnFlexGrow(1, 1);
        layout.setColumnFlexGrow(2, 1);
        Assertions.assertEquals(1, layout.getColumnFlexGrow(1));
        Assertions.assertEquals("repeat(3, minmax(0, 1fr))", getStyle(COLUMNS));
    }

    @Test
    void setColumnWidthAndFlexGrow_widthWins() {
        layout.setColumns(2);
        layout.setColumnFlexGrow(0, 3);
        layout.setColumnWidth(0, "200px");
        Assertions.assertEquals("200px minmax(0, 1fr)", getStyle(COLUMNS));
    }

    @Test
    void columnSizes_columnsNotSet_appliedToSingleColumn() {
        layout.setColumnWidth(0, "300px");
        layout.setColumnWidth(1, "100px");
        Assertions.assertEquals("300px", getStyle(COLUMNS));
    }

    @Test
    void columnSizes_setBeforeColumns_appliedWhenColumnExists() {
        layout.setColumnWidth(1, "100px");
        Assertions.assertNull(getStyle(COLUMNS));

        layout.setColumns(2);
        Assertions.assertEquals("minmax(0, 1fr) 100px", getStyle(COLUMNS));

        layout.setColumns(1);
        Assertions.assertEquals("repeat(1, minmax(0, 1fr))", getStyle(COLUMNS));
        Assertions.assertEquals("100px", layout.getColumnWidth(1));
    }

    @Test
    void setRowHeight_getRowHeight() {
        Assertions.assertNull(layout.getRowHeight(0));
        Assertions.assertNull(getStyle(ROWS));

        layout.setRowHeight(0, "64px");
        Assertions.assertEquals("64px", layout.getRowHeight(0));
        Assertions.assertEquals("64px", getStyle(ROWS));

        layout.setRowHeight(2, 4, Unit.REM);
        Assertions.assertEquals("4.0rem", layout.getRowHeight(2));
        Assertions.assertEquals("64px auto 4.0rem", getStyle(ROWS));

        layout.setRowHeight(2, null);
        Assertions.assertEquals("64px", getStyle(ROWS));

        layout.setRowHeight(0, null);
        Assertions.assertNull(layout.getRowHeight(0));
        Assertions.assertNull(getStyle(ROWS));
    }

    @Test
    void setRowFlexGrow_getRowFlexGrow() {
        Assertions.assertEquals(0, layout.getRowFlexGrow(1));

        layout.setRowFlexGrow(1, 1);
        Assertions.assertEquals(1, layout.getRowFlexGrow(1));
        Assertions.assertEquals(0, layout.getRowFlexGrow(0));
        Assertions.assertEquals("auto minmax(0, 1fr)", getStyle(ROWS));

        layout.setRowFlexGrow(0, 2.5);
        Assertions.assertEquals("minmax(0, 2.5fr) minmax(0, 1fr)",
                getStyle(ROWS));

        layout.setRowFlexGrow(0, 0);
        layout.setRowFlexGrow(1, 0);
        Assertions.assertEquals(0, layout.getRowFlexGrow(1));
        Assertions.assertNull(getStyle(ROWS));
    }

    @Test
    void setRowHeightAndFlexGrow_heightWins() {
        layout.setRowFlexGrow(0, 1);
        layout.setRowHeight(0, "64px");
        Assertions.assertEquals("64px", getStyle(ROWS));
    }

    @Test
    void setMinimumRowHeight_getMinimumRowHeight() {
        Assertions.assertNull(layout.getMinimumRowHeight());
        Assertions.assertNull(getStyle("grid-auto-rows"));

        layout.setMinimumRowHeight("100px");
        Assertions.assertEquals("100px", layout.getMinimumRowHeight());
        Assertions.assertEquals("minmax(100px, auto)",
                getStyle("grid-auto-rows"));
        Assertions.assertNull(getStyle(ROWS));

        layout.setMinimumRowHeight(6, Unit.REM);
        Assertions.assertEquals("6.0rem", layout.getMinimumRowHeight());
        Assertions.assertEquals("minmax(6.0rem, auto)",
                getStyle("grid-auto-rows"));

        layout.setMinimumRowHeight(null);
        Assertions.assertNull(layout.getMinimumRowHeight());
        Assertions.assertNull(getStyle("grid-auto-rows"));
    }

    @Test
    void setMinimumRowHeight_appliedToRowsWithoutOwnSize() {
        layout.setRowHeight(0, "64px");
        layout.setRowFlexGrow(2, 1);
        layout.setMinimumRowHeight("100px");
        Assertions.assertEquals("64px minmax(100px, auto) minmax(0, 1fr)",
                getStyle(ROWS));

        layout.setMinimumRowHeight(null);
        Assertions.assertEquals("64px auto minmax(0, 1fr)", getStyle(ROWS));
    }

    @Test
    void columnOrRowSettings_invalidArguments_throws() {
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> layout.setColumnWidth(-1, "1px"));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> layout.getColumnWidth(-1));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> layout.setColumnFlexGrow(-1, 1));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> layout.setColumnFlexGrow(0, -1));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> layout.setColumnFlexGrow(0, Double.NaN));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> layout.setRowHeight(-1, "1px"));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> layout.setRowFlexGrow(-1, 1));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> layout.setRowFlexGrow(0, -1));
        Assertions.assertThrows(NullPointerException.class,
                () -> layout.setColumnWidth(0, 1, null));
        Assertions.assertThrows(NullPointerException.class,
                () -> layout.setMinimumColumnWidth(1, null));
        Assertions.assertNull(getStyle(COLUMNS));
        Assertions.assertNull(getStyle(ROWS));
    }

    @Test
    void setDenseLayout_isDenseLayout() {
        Assertions.assertFalse(layout.isDenseLayout());
        Assertions.assertNull(getStyle("grid-auto-flow"));

        layout.setDenseLayout(true);
        Assertions.assertTrue(layout.isDenseLayout());
        Assertions.assertEquals("dense", getStyle("grid-auto-flow"));

        layout.setDenseLayout(false);
        Assertions.assertFalse(layout.isDenseLayout());
        Assertions.assertNull(getStyle("grid-auto-flow"));
    }

    @Test
    void setSpacing_getSpacing() {
        Assertions.assertEquals(DEFAULT_SPACING, layout.getSpacing());

        layout.setSpacing("1rem");
        Assertions.assertEquals("1rem", layout.getSpacing());
        Assertions.assertEquals("1rem", getStyle("column-gap"));
        Assertions.assertEquals("1rem", getStyle("row-gap"));

        layout.setSpacing(0, Unit.PIXELS);
        Assertions.assertEquals("0.0px", layout.getSpacing());
        Assertions.assertEquals("0.0px", getStyle("column-gap"));
        Assertions.assertEquals("0.0px", getStyle("row-gap"));

        layout.setSpacing(null);
        Assertions.assertEquals(DEFAULT_SPACING, layout.getSpacing());
        Assertions.assertEquals(DEFAULT_SPACING, getStyle("column-gap"));
        Assertions.assertEquals(DEFAULT_SPACING, getStyle("row-gap"));
    }

    @Test
    void setColumnSpacing_getColumnSpacing() {
        Assertions.assertNull(layout.getColumnSpacing());

        layout.setColumnSpacing("2rem");
        Assertions.assertEquals("2rem", layout.getColumnSpacing());
        Assertions.assertEquals("2rem", getStyle("column-gap"));
        Assertions.assertEquals(DEFAULT_SPACING, getStyle("row-gap"));

        layout.setSpacing("4px");
        Assertions.assertEquals("2rem", getStyle("column-gap"));
        Assertions.assertEquals("4px", getStyle("row-gap"));

        layout.setColumnSpacing(10, Unit.PIXELS);
        Assertions.assertEquals("10.0px", layout.getColumnSpacing());
        Assertions.assertEquals("10.0px", getStyle("column-gap"));

        layout.setColumnSpacing(null);
        Assertions.assertNull(layout.getColumnSpacing());
        Assertions.assertEquals("4px", getStyle("column-gap"));
    }

    @Test
    void setRowSpacing_getRowSpacing() {
        Assertions.assertNull(layout.getRowSpacing());

        layout.setRowSpacing("2rem");
        Assertions.assertEquals("2rem", layout.getRowSpacing());
        Assertions.assertEquals("2rem", getStyle("row-gap"));
        Assertions.assertEquals(DEFAULT_SPACING, getStyle("column-gap"));

        layout.setSpacing("4px");
        Assertions.assertEquals("2rem", getStyle("row-gap"));
        Assertions.assertEquals("4px", getStyle("column-gap"));

        layout.setRowSpacing(10, Unit.PIXELS);
        Assertions.assertEquals("10.0px", layout.getRowSpacing());
        Assertions.assertEquals("10.0px", getStyle("row-gap"));

        layout.setRowSpacing(null);
        Assertions.assertNull(layout.getRowSpacing());
        Assertions.assertEquals("4px", getStyle("row-gap"));
    }

    @Test
    void setSpacing_nullUnit_throws() {
        Assertions.assertThrows(NullPointerException.class,
                () -> layout.setSpacing(1, null));
        Assertions.assertThrows(NullPointerException.class,
                () -> layout.setColumnSpacing(1, null));
        Assertions.assertThrows(NullPointerException.class,
                () -> layout.setRowSpacing(1, null));
    }

    @Test
    void setDefaultHorizontalComponentAlignment_getDefaultHorizontalComponentAlignment() {
        Assertions.assertEquals(Alignment.STRETCH,
                layout.getDefaultHorizontalComponentAlignment());
        Assertions.assertNull(getStyle("justify-items"));

        layout.setDefaultHorizontalComponentAlignment(Alignment.END);
        Assertions.assertEquals(Alignment.END,
                layout.getDefaultHorizontalComponentAlignment());
        Assertions.assertEquals("flex-end", getStyle("justify-items"));
        Assertions.assertNull(getStyle("align-items"));

        layout.setDefaultHorizontalComponentAlignment(null);
        Assertions.assertEquals(Alignment.STRETCH,
                layout.getDefaultHorizontalComponentAlignment());
        Assertions.assertNull(getStyle("justify-items"));
    }

    @Test
    void setDefaultVerticalComponentAlignment_getDefaultVerticalComponentAlignment() {
        Assertions.assertEquals(Alignment.STRETCH,
                layout.getDefaultVerticalComponentAlignment());
        Assertions.assertNull(getStyle("align-items"));

        layout.setDefaultVerticalComponentAlignment(Alignment.CENTER);
        Assertions.assertEquals(Alignment.CENTER,
                layout.getDefaultVerticalComponentAlignment());
        Assertions.assertEquals("center", getStyle("align-items"));
        Assertions.assertNull(getStyle("justify-items"));

        layout.setDefaultVerticalComponentAlignment(null);
        Assertions.assertEquals(Alignment.STRETCH,
                layout.getDefaultVerticalComponentAlignment());
        Assertions.assertNull(getStyle("align-items"));
    }

    @Test
    void setHorizontalComponentAlignment_getHorizontalComponentAlignment() {
        Assertions.assertEquals(Alignment.AUTO,
                layout.getHorizontalComponentAlignment(item));
        Assertions.assertNull(item.getStyle().get("justify-self"));

        layout.setHorizontalComponentAlignment(Alignment.CENTER, item,
                otherItem);
        Assertions.assertEquals(Alignment.CENTER,
                layout.getHorizontalComponentAlignment(item));
        Assertions.assertEquals("center", item.getStyle().get("justify-self"));
        Assertions.assertNull(item.getStyle().get("align-self"));
        Assertions.assertEquals(Alignment.CENTER,
                layout.getHorizontalComponentAlignment(otherItem));

        layout.setHorizontalComponentAlignment(null, item);
        Assertions.assertEquals(Alignment.AUTO,
                layout.getHorizontalComponentAlignment(item));
        Assertions.assertNull(item.getStyle().get("justify-self"));
        Assertions.assertEquals(Alignment.CENTER,
                layout.getHorizontalComponentAlignment(otherItem));
    }

    @Test
    void setVerticalComponentAlignment_getVerticalComponentAlignment() {
        Assertions.assertEquals(Alignment.AUTO,
                layout.getVerticalComponentAlignment(item));
        Assertions.assertNull(item.getStyle().get("align-self"));

        layout.setVerticalComponentAlignment(Alignment.START, item, otherItem);
        Assertions.assertEquals(Alignment.START,
                layout.getVerticalComponentAlignment(item));
        Assertions.assertEquals("flex-start",
                item.getStyle().get("align-self"));
        Assertions.assertNull(item.getStyle().get("justify-self"));
        Assertions.assertEquals(Alignment.START,
                layout.getVerticalComponentAlignment(otherItem));

        layout.setVerticalComponentAlignment(null, item);
        Assertions.assertEquals(Alignment.AUTO,
                layout.getVerticalComponentAlignment(item));
        Assertions.assertNull(item.getStyle().get("align-self"));
    }

    @Test
    void setColspan_getColspan() {
        Assertions.assertEquals(1, layout.getColspan(item));
        Assertions.assertNull(item.getStyle().get("grid-column-end"));

        layout.setColspan(item, 3);
        Assertions.assertEquals(3, layout.getColspan(item));
        Assertions.assertEquals("span 3",
                item.getStyle().get("grid-column-end"));
        Assertions.assertEquals(1, layout.getColspan(otherItem));

        layout.setColspan(item, 1);
        Assertions.assertEquals(1, layout.getColspan(item));
        Assertions.assertNull(item.getStyle().get("grid-column-end"));
    }

    @Test
    void setColspan_invalidColspan_throws() {
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> layout.setColspan(item, 0));
    }

    @Test
    void setColspanFull_isColspanFull() {
        Assertions.assertFalse(layout.isColspanFull(item));

        layout.setColspanFull(item, otherItem);
        Assertions.assertTrue(layout.isColspanFull(item));
        Assertions.assertTrue(layout.isColspanFull(otherItem));
        Assertions.assertEquals("1", item.getStyle().get("grid-column-start"));
        Assertions.assertEquals("-1", item.getStyle().get("grid-column-end"));
        Assertions.assertEquals(1, layout.getColspan(item));
        Assertions.assertEquals(0, layout.getColumn(item));
    }

    @Test
    void setColspanFull_setColspan_noLongerFull() {
        layout.setColspanFull(item);
        layout.setColspan(item, 2);

        Assertions.assertFalse(layout.isColspanFull(item));
        Assertions.assertEquals(2, layout.getColspan(item));
        Assertions.assertNull(layout.getColumn(item));
        Assertions.assertNull(item.getStyle().get("grid-column-start"));
        Assertions.assertEquals("span 2",
                item.getStyle().get("grid-column-end"));
    }

    @Test
    void setColspanFull_setColspanToOne_noLongerFull() {
        layout.setColspanFull(item);
        layout.setColspan(item, 1);

        Assertions.assertFalse(layout.isColspanFull(item));
        Assertions.assertNull(item.getStyle().get("grid-column-start"));
        Assertions.assertNull(item.getStyle().get("grid-column-end"));
    }

    @Test
    void setColspanFull_setColumn_noLongerFull() {
        layout.setColspanFull(item);
        layout.setColumn(item, 1);

        Assertions.assertFalse(layout.isColspanFull(item));
        Assertions.assertEquals(1, layout.getColumn(item));
        Assertions.assertEquals(1, layout.getColspan(item));
        Assertions.assertEquals("2", item.getStyle().get("grid-column-start"));
        Assertions.assertNull(item.getStyle().get("grid-column-end"));
    }

    @Test
    void setColumnAndColspan_setColspanFull_isFull() {
        layout.setColumn(item, 1);
        layout.setColspan(item, 2);
        layout.setColspanFull(item);

        Assertions.assertTrue(layout.isColspanFull(item));
        Assertions.assertEquals("1", item.getStyle().get("grid-column-start"));
        Assertions.assertEquals("-1", item.getStyle().get("grid-column-end"));
    }

    @Test
    void setRowspan_getRowspan() {
        Assertions.assertEquals(1, layout.getRowspan(item));
        Assertions.assertNull(item.getStyle().get("grid-row-end"));

        layout.setRowspan(item, 2);
        Assertions.assertEquals(2, layout.getRowspan(item));
        Assertions.assertEquals("span 2", item.getStyle().get("grid-row-end"));
        Assertions.assertEquals(1, layout.getRowspan(otherItem));

        layout.setRowspan(item, 1);
        Assertions.assertEquals(1, layout.getRowspan(item));
        Assertions.assertNull(item.getStyle().get("grid-row-end"));
    }

    @Test
    void setRowspan_invalidRowspan_throws() {
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> layout.setRowspan(item, 0));
    }

    @Test
    void setColumn_getColumn() {
        Assertions.assertNull(layout.getColumn(item));
        Assertions.assertNull(item.getStyle().get("grid-column-start"));

        layout.setColumn(item, 0);
        Assertions.assertEquals(0, layout.getColumn(item));
        Assertions.assertEquals("1", item.getStyle().get("grid-column-start"));

        layout.setColumn(item, 2);
        Assertions.assertEquals(2, layout.getColumn(item));
        Assertions.assertEquals("3", item.getStyle().get("grid-column-start"));
        Assertions.assertNull(layout.getColumn(otherItem));

        layout.setColumn(item, null);
        Assertions.assertNull(layout.getColumn(item));
        Assertions.assertNull(item.getStyle().get("grid-column-start"));
    }

    @Test
    void setRow_getRow() {
        Assertions.assertNull(layout.getRow(item));
        Assertions.assertNull(item.getStyle().get("grid-row-start"));

        layout.setRow(item, 0);
        Assertions.assertEquals(0, layout.getRow(item));
        Assertions.assertEquals("1", item.getStyle().get("grid-row-start"));

        layout.setRow(item, 3);
        Assertions.assertEquals(3, layout.getRow(item));
        Assertions.assertEquals("4", item.getStyle().get("grid-row-start"));

        layout.setRow(item, null);
        Assertions.assertNull(layout.getRow(item));
        Assertions.assertNull(item.getStyle().get("grid-row-start"));
    }

    @Test
    void setColumnOrRow_negative_throws() {
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> layout.setColumn(item, -1));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> layout.setRow(item, -1));
        Assertions.assertNull(layout.getColumn(item));
        Assertions.assertNull(layout.getRow(item));
    }

    @Test
    void columnAndColspan_areIndependent() {
        layout.setColumn(item, 1);
        layout.setColspan(item, 3);
        layout.setRow(item, 3);
        layout.setRowspan(item, 5);

        Style style = item.getStyle();
        Assertions.assertEquals("2", style.get("grid-column-start"));
        Assertions.assertEquals("span 3", style.get("grid-column-end"));
        Assertions.assertEquals("4", style.get("grid-row-start"));
        Assertions.assertEquals("span 5", style.get("grid-row-end"));

        layout.setColumn(item, null);
        Assertions.assertEquals(3, layout.getColspan(item));
        layout.setRowspan(item, 1);
        Assertions.assertEquals(3, layout.getRow(item));
    }

    @Test
    void placementSetThroughStyleApi_gettersFallBackToDefaults() {
        item.getStyle().set("grid-column-start", "sidebar");
        item.getStyle().set("grid-column-end", "span sidebar");
        item.getStyle().set("grid-row-start", "-1");
        item.getStyle().set("grid-row-end", "3");

        Assertions.assertNull(layout.getColumn(item));
        Assertions.assertEquals(1, layout.getColspan(item));
        Assertions.assertNull(layout.getRow(item));
        Assertions.assertEquals(1, layout.getRowspan(item));
    }

    @Test
    void componentSettings_nullComponent_throws() {
        Assertions.assertThrows(NullPointerException.class,
                () -> layout.setColspan(null, 2));
        Assertions.assertThrows(NullPointerException.class,
                () -> layout.getColspan(null));
        Assertions.assertThrows(NullPointerException.class,
                () -> layout.setColumn(null, 1));
        Assertions.assertThrows(NullPointerException.class,
                () -> layout.getVerticalComponentAlignment(null));
    }

    private String getStyle(String property) {
        return layout.getElement().getStyle().get(property);
    }
}
