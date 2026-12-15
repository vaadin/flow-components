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

    private static final String DEFAULT_GAP = "var(--vaadin-gap-s, 8px)";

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
    void defaultConstructor_isGridWithDefaultGap() {
        layout = new GridLayout();
        Assertions.assertEquals("div", layout.getElement().getTag());
        Assertions.assertEquals("grid", layout.getStyle().get("display"));
        Assertions.assertEquals(DEFAULT_GAP, layout.getStyle().get("gap"));
        Assertions.assertEquals(0, layout.getChildren().count());
    }

    @Test
    void columnsConstructor_setsColumns() {
        layout = new GridLayout(3);
        Assertions.assertEquals("repeat(3, minmax(0, 1fr))",
                layout.getColumns());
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
        Assertions.assertNull(getStyle("grid-template-columns"));

        layout.setColumns(4);
        Assertions.assertEquals("repeat(4, minmax(0, 1fr))",
                layout.getColumns());
        Assertions.assertEquals("repeat(4, minmax(0, 1fr))",
                getStyle("grid-template-columns"));

        layout.setColumns("200px", "1fr", "auto");
        Assertions.assertEquals("200px 1fr auto", layout.getColumns());
        Assertions.assertEquals("200px 1fr auto",
                getStyle("grid-template-columns"));

        layout.setColumns("repeat(2, 1fr)");
        Assertions.assertEquals("repeat(2, 1fr)", layout.getColumns());

        layout.setColumns();
        Assertions.assertNull(layout.getColumns());
        Assertions.assertNull(getStyle("grid-template-columns"));

        layout.setColumns(2);
        layout.setColumns((String[]) null);
        Assertions.assertNull(layout.getColumns());
        Assertions.assertNull(getStyle("grid-template-columns"));
    }

    @Test
    void setColumns_invalidCount_throws() {
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> layout.setColumns(0));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> new GridLayout(-1));
    }

    @Test
    void setColumns_nullSize_throws() {
        Assertions.assertThrows(NullPointerException.class,
                () -> layout.setColumns("1fr", null));
        Assertions.assertNull(layout.getColumns());
    }

    @Test
    void setResponsiveColumns_setsColumns() {
        layout.setResponsiveColumns("200px");
        Assertions.assertEquals(
                "repeat(auto-fill, minmax(min(200px, 100%), 1fr))",
                layout.getColumns());
        Assertions.assertEquals(layout.getColumns(),
                getStyle("grid-template-columns"));

        layout.setResponsiveColumns(15, Unit.REM);
        Assertions.assertEquals(
                "repeat(auto-fill, minmax(min(15.0rem, 100%), 1fr))",
                layout.getColumns());
    }

    @Test
    void setResponsiveColumns_withMaxColumns_setsColumns() {
        layout.setResponsiveColumns("200px", 3);
        Assertions.assertEquals(
                "repeat(auto-fill, minmax(max(min(200px, 100%), 100% / 4 + 0.1%), 1fr))",
                layout.getColumns());

        layout.setResponsiveColumns(15, Unit.REM, 1);
        Assertions.assertEquals(
                "repeat(auto-fill, minmax(max(min(15.0rem, 100%), 100% / 2 + 0.1%), 1fr))",
                layout.getColumns());
    }

    @Test
    void setResponsiveColumns_setColumns_columnsReplaced() {
        layout.setResponsiveColumns("200px", 3);
        layout.setColumns(2);
        Assertions.assertEquals("repeat(2, minmax(0, 1fr))",
                layout.getColumns());
    }

    @Test
    void setResponsiveColumns_invalidArguments_throws() {
        Assertions.assertThrows(NullPointerException.class,
                () -> layout.setResponsiveColumns(null));
        Assertions.assertThrows(NullPointerException.class,
                () -> layout.setResponsiveColumns(null, 2));
        Assertions.assertThrows(NullPointerException.class,
                () -> layout.setResponsiveColumns(1, null));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> layout.setResponsiveColumns("200px", 0));
        Assertions.assertNull(layout.getColumns());
    }

    @Test
    void setRows_getRows() {
        Assertions.assertNull(layout.getRows());
        Assertions.assertNull(getStyle("grid-template-rows"));

        layout.setRows(2);
        Assertions.assertEquals("repeat(2, minmax(0, 1fr))", layout.getRows());
        Assertions.assertEquals("repeat(2, minmax(0, 1fr))",
                getStyle("grid-template-rows"));

        layout.setRows("auto", "1fr", "auto");
        Assertions.assertEquals("auto 1fr auto", layout.getRows());
        Assertions.assertEquals("auto 1fr auto",
                getStyle("grid-template-rows"));

        layout.setRows();
        Assertions.assertNull(layout.getRows());
        Assertions.assertNull(getStyle("grid-template-rows"));
    }

    @Test
    void setRows_invalidCount_throws() {
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> layout.setRows(0));
    }

    @Test
    void setAutoRows_getAutoRows() {
        Assertions.assertNull(layout.getAutoRows());
        Assertions.assertNull(getStyle("grid-auto-rows"));

        layout.setAutoRows("minmax(100px, auto)");
        Assertions.assertEquals("minmax(100px, auto)", layout.getAutoRows());
        Assertions.assertEquals("minmax(100px, auto)",
                getStyle("grid-auto-rows"));

        layout.setAutoRows(null);
        Assertions.assertNull(layout.getAutoRows());
        Assertions.assertNull(getStyle("grid-auto-rows"));
    }

    @Test
    void setDensePacking_isDensePacking() {
        Assertions.assertFalse(layout.isDensePacking());
        Assertions.assertNull(getStyle("grid-auto-flow"));

        layout.setDensePacking(true);
        Assertions.assertTrue(layout.isDensePacking());
        Assertions.assertEquals("dense", getStyle("grid-auto-flow"));

        layout.setDensePacking(false);
        Assertions.assertFalse(layout.isDensePacking());
        Assertions.assertNull(getStyle("grid-auto-flow"));
    }

    @Test
    void setGap_getGap() {
        Assertions.assertEquals(DEFAULT_GAP, layout.getGap());
        Assertions.assertEquals(DEFAULT_GAP, getStyle("gap"));

        layout.setGap("1rem 2rem");
        Assertions.assertEquals("1rem 2rem", layout.getGap());
        Assertions.assertEquals("1rem 2rem", getStyle("gap"));

        layout.setGap(10, Unit.PIXELS);
        Assertions.assertEquals("10.0px", layout.getGap());
        Assertions.assertEquals("10.0px", getStyle("gap"));

        layout.setGap("0");
        Assertions.assertEquals("0", layout.getGap());
        Assertions.assertEquals("0", getStyle("gap"));

        layout.setGap(null);
        Assertions.assertEquals(DEFAULT_GAP, layout.getGap());
        Assertions.assertEquals(DEFAULT_GAP, getStyle("gap"));
    }

    @Test
    void setGap_nullUnit_throws() {
        Assertions.assertThrows(NullPointerException.class,
                () -> layout.setGap(1, null));
    }

    @Test
    void setAlignItems_getAlignItems() {
        Assertions.assertEquals(Alignment.STRETCH, layout.getAlignItems());
        Assertions.assertNull(getStyle("align-items"));

        layout.setAlignItems(Alignment.CENTER);
        Assertions.assertEquals(Alignment.CENTER, layout.getAlignItems());
        Assertions.assertEquals("center", getStyle("align-items"));

        layout.setAlignItems(null);
        Assertions.assertEquals(Alignment.STRETCH, layout.getAlignItems());
        Assertions.assertNull(getStyle("align-items"));
    }

    @Test
    void setJustifyItems_getJustifyItems() {
        Assertions.assertEquals(Alignment.STRETCH, layout.getJustifyItems());
        Assertions.assertNull(getStyle("justify-items"));

        layout.setJustifyItems(Alignment.END);
        Assertions.assertEquals(Alignment.END, layout.getJustifyItems());
        Assertions.assertEquals("flex-end", getStyle("justify-items"));

        layout.setJustifyItems(null);
        Assertions.assertEquals(Alignment.STRETCH, layout.getJustifyItems());
        Assertions.assertNull(getStyle("justify-items"));
    }

    @Test
    void setAlignSelf_getAlignSelf() {
        Assertions.assertEquals(Alignment.AUTO, layout.getAlignSelf(item));
        Assertions.assertNull(item.getStyle().get("align-self"));

        layout.setAlignSelf(Alignment.START, item, otherItem);
        Assertions.assertEquals(Alignment.START, layout.getAlignSelf(item));
        Assertions.assertEquals("flex-start",
                item.getStyle().get("align-self"));
        Assertions.assertEquals(Alignment.START,
                layout.getAlignSelf(otherItem));

        layout.setAlignSelf(null, item);
        Assertions.assertEquals(Alignment.AUTO, layout.getAlignSelf(item));
        Assertions.assertNull(item.getStyle().get("align-self"));
        Assertions.assertEquals(Alignment.START,
                layout.getAlignSelf(otherItem));
    }

    @Test
    void setJustifySelf_getJustifySelf() {
        Assertions.assertEquals(Alignment.AUTO, layout.getJustifySelf(item));
        Assertions.assertNull(item.getStyle().get("justify-self"));

        layout.setJustifySelf(Alignment.CENTER, item, otherItem);
        Assertions.assertEquals(Alignment.CENTER, layout.getJustifySelf(item));
        Assertions.assertEquals("center", item.getStyle().get("justify-self"));
        Assertions.assertEquals(Alignment.CENTER,
                layout.getJustifySelf(otherItem));

        layout.setJustifySelf(null, item);
        Assertions.assertEquals(Alignment.AUTO, layout.getJustifySelf(item));
        Assertions.assertNull(item.getStyle().get("justify-self"));
    }

    @Test
    void setColspan_getColspan() {
        Assertions.assertEquals(1, layout.getColspan(item));
        Assertions.assertNull(item.getStyle().get("grid-column-end"));

        layout.setColspan(3, item, otherItem);
        Assertions.assertEquals(3, layout.getColspan(item));
        Assertions.assertEquals("span 3",
                item.getStyle().get("grid-column-end"));
        Assertions.assertEquals(3, layout.getColspan(otherItem));

        layout.setColspan(1, item);
        Assertions.assertEquals(1, layout.getColspan(item));
        Assertions.assertNull(item.getStyle().get("grid-column-end"));
        Assertions.assertEquals(3, layout.getColspan(otherItem));
    }

    @Test
    void setColspan_invalidColspan_throws() {
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> layout.setColspan(0, item));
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
        Assertions.assertEquals(1, layout.getColumn(item));
    }

    @Test
    void setColspanFull_setColspan_noLongerFull() {
        layout.setColspanFull(item);
        layout.setColspan(2, item);

        Assertions.assertFalse(layout.isColspanFull(item));
        Assertions.assertEquals(2, layout.getColspan(item));
        Assertions.assertEquals(0, layout.getColumn(item));
        Assertions.assertNull(item.getStyle().get("grid-column-start"));
        Assertions.assertEquals("span 2",
                item.getStyle().get("grid-column-end"));
    }

    @Test
    void setColspanFull_setColspanToOne_noLongerFull() {
        layout.setColspanFull(item);
        layout.setColspan(1, item);

        Assertions.assertFalse(layout.isColspanFull(item));
        Assertions.assertNull(item.getStyle().get("grid-column-start"));
        Assertions.assertNull(item.getStyle().get("grid-column-end"));
    }

    @Test
    void setColspanFull_setColumn_noLongerFull() {
        layout.setColspanFull(item);
        layout.setColumn(2, item);

        Assertions.assertFalse(layout.isColspanFull(item));
        Assertions.assertEquals(2, layout.getColumn(item));
        Assertions.assertEquals(1, layout.getColspan(item));
        Assertions.assertEquals("2", item.getStyle().get("grid-column-start"));
        Assertions.assertNull(item.getStyle().get("grid-column-end"));
    }

    @Test
    void setColumnAndColspan_setColspanFull_isFull() {
        layout.setColumn(2, item);
        layout.setColspan(2, item);
        layout.setColspanFull(item);

        Assertions.assertTrue(layout.isColspanFull(item));
        Assertions.assertEquals("1", item.getStyle().get("grid-column-start"));
        Assertions.assertEquals("-1", item.getStyle().get("grid-column-end"));
    }

    @Test
    void setRowspan_getRowspan() {
        Assertions.assertEquals(1, layout.getRowspan(item));
        Assertions.assertNull(item.getStyle().get("grid-row-end"));

        layout.setRowspan(2, item, otherItem);
        Assertions.assertEquals(2, layout.getRowspan(item));
        Assertions.assertEquals("span 2", item.getStyle().get("grid-row-end"));
        Assertions.assertEquals(2, layout.getRowspan(otherItem));

        layout.setRowspan(1, item);
        Assertions.assertEquals(1, layout.getRowspan(item));
        Assertions.assertNull(item.getStyle().get("grid-row-end"));
    }

    @Test
    void setRowspan_invalidRowspan_throws() {
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> layout.setRowspan(0, item));
    }

    @Test
    void setColumn_getColumn() {
        Assertions.assertEquals(0, layout.getColumn(item));
        Assertions.assertNull(item.getStyle().get("grid-column-start"));

        layout.setColumn(2, item, otherItem);
        Assertions.assertEquals(2, layout.getColumn(item));
        Assertions.assertEquals("2", item.getStyle().get("grid-column-start"));
        Assertions.assertEquals(2, layout.getColumn(otherItem));

        layout.setColumn(0, item);
        Assertions.assertEquals(0, layout.getColumn(item));
        Assertions.assertNull(item.getStyle().get("grid-column-start"));
    }

    @Test
    void setRow_getRow() {
        Assertions.assertEquals(0, layout.getRow(item));
        Assertions.assertNull(item.getStyle().get("grid-row-start"));

        layout.setRow(3, item, otherItem);
        Assertions.assertEquals(3, layout.getRow(item));
        Assertions.assertEquals("3", item.getStyle().get("grid-row-start"));
        Assertions.assertEquals(3, layout.getRow(otherItem));

        layout.setRow(0, item);
        Assertions.assertEquals(0, layout.getRow(item));
        Assertions.assertNull(item.getStyle().get("grid-row-start"));
    }

    @Test
    void setColumnOrRow_negative_throws() {
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> layout.setColumn(-1, item));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> layout.setRow(-1, item));
    }

    @Test
    void columnAndColspan_areIndependent() {
        layout.setColumn(2, item);
        layout.setColspan(3, item);
        layout.setRow(4, item);
        layout.setRowspan(5, item);

        Style style = item.getStyle();
        Assertions.assertEquals("2", style.get("grid-column-start"));
        Assertions.assertEquals("span 3", style.get("grid-column-end"));
        Assertions.assertEquals("4", style.get("grid-row-start"));
        Assertions.assertEquals("span 5", style.get("grid-row-end"));

        layout.setColumn(0, item);
        Assertions.assertEquals(3, layout.getColspan(item));
        layout.setRowspan(1, item);
        Assertions.assertEquals(4, layout.getRow(item));
    }

    @Test
    void placementSetThroughStyleApi_gettersFallBackToDefaults() {
        item.getStyle().set("grid-column-start", "sidebar");
        item.getStyle().set("grid-column-end", "span sidebar");
        item.getStyle().set("grid-row-end", "3");

        Assertions.assertEquals(0, layout.getColumn(item));
        Assertions.assertEquals(1, layout.getColspan(item));
        Assertions.assertEquals(1, layout.getRowspan(item));
    }

    @Test
    void itemSettings_nullComponent_throws() {
        Assertions.assertThrows(NullPointerException.class,
                () -> layout.setColspan(2, (Div) null));
        Assertions.assertThrows(NullPointerException.class,
                () -> layout.getColspan(null));
        Assertions.assertThrows(NullPointerException.class,
                () -> layout.getAlignSelf(null));
    }

    private String getStyle(String property) {
        return layout.getElement().getStyle().get(property);
    }
}
