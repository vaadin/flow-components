/**
 * Copyright 2000-2026 Vaadin Ltd.
 *
 * This program is available under Vaadin Commercial License and Service Terms.
 *
 * See {@literal <https://vaadin.com/commercial-license-and-service-terms>} for the full
 * license.
 */
package com.vaadin.flow.component.gridpro;

import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.tests.AbstractSignalsTest;

class GridProVariantTest extends AbstractSignalsTest {

    @Test
    void addThemeVariant_themeNamesContainsThemeVariant() {
        var gridPro = new GridPro<>();
        gridPro.addThemeVariants(GridProVariant.NO_BORDER);

        var themeNames = gridPro.getThemeNames();
        Assertions.assertTrue(
                themeNames.contains(GridProVariant.NO_BORDER.getVariantName()));
    }

    @Test
    void addThemeVariant_removeThemeVariant_themeNamesDoesNotContainThemeVariant() {
        var gridPro = new GridPro<>();
        gridPro.addThemeVariants(GridProVariant.NO_BORDER);
        gridPro.removeThemeVariants(GridProVariant.NO_BORDER);

        var themeNames = gridPro.getThemeNames();
        Assertions.assertFalse(
                themeNames.contains(GridProVariant.NO_BORDER.getVariantName()));
    }

    @Test
    void setThemeVariant_addsAndRemovesThemeVariant() {
        var gridPro = new GridPro<>();
        gridPro.setThemeVariant(GridProVariant.HIGHLIGHT_EDITABLE_CELLS, true);
        Assertions.assertEquals(Set
                .of(GridProVariant.HIGHLIGHT_EDITABLE_CELLS.getVariantName()),
                gridPro.getThemeNames());

        gridPro.setThemeVariant(GridProVariant.HIGHLIGHT_EDITABLE_CELLS, false);
        Assertions.assertTrue(gridPro.getThemeNames().isEmpty());
    }

    @Test
    void setThemeVariants_replacesExistingThemeVariants() {
        var gridPro = new GridPro<>();
        gridPro.addThemeVariants(GridVariant.NO_BORDER);
        gridPro.setThemeVariants(GridProVariant.HIGHLIGHT_EDITABLE_CELLS,
                GridProVariant.ROW_STRIPES);

        Assertions.assertEquals(
                Set.of(GridProVariant.HIGHLIGHT_EDITABLE_CELLS.getVariantName(),
                        GridProVariant.ROW_STRIPES.getVariantName()),
                gridPro.getThemeNames());
    }

    @Test
    void setThemeVariantsWithFlag_addsAndRemovesThemeVariants() {
        var gridPro = new GridPro<>();
        gridPro.addThemeVariants(GridProVariant.NO_BORDER);
        gridPro.setThemeVariants(true, GridProVariant.HIGHLIGHT_EDITABLE_CELLS,
                GridProVariant.ROW_STRIPES);
        Assertions.assertEquals(
                Set.of(GridProVariant.NO_BORDER.getVariantName(),
                        GridProVariant.HIGHLIGHT_EDITABLE_CELLS
                                .getVariantName(),
                        GridProVariant.ROW_STRIPES.getVariantName()),
                gridPro.getThemeNames());

        gridPro.setThemeVariants(false, GridProVariant.HIGHLIGHT_EDITABLE_CELLS,
                GridProVariant.ROW_STRIPES);
        Assertions.assertEquals(
                Set.of(GridProVariant.NO_BORDER.getVariantName()),
                gridPro.getThemeNames());
    }

    @TestFactory
    Stream<DynamicTest> bindThemeVariant() {
        var variant = GridProVariant.HIGHLIGHT_READ_ONLY_CELLS;
        return generateOneWayBindingTests(GridPro::new,
                (c, s) -> c.bindThemeVariant(variant, s),
                c -> c.getThemeNames().contains(variant.getVariantName()),
                (c, v) -> c.setThemeVariant(variant, v), true, false);
    }
}
