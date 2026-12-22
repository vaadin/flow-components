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
package com.vaadin.flow.component.grid;

import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

import com.vaadin.tests.AbstractSignalsTest;

class GridVariantTest extends AbstractSignalsTest {

    @Test
    void addThemeVariant_themeNamesContainsThemeVariant() {
        var grid = new Grid<>();
        grid.addThemeVariants(GridVariant.NO_BORDER);

        var themeNames = grid.getThemeNames();
        Assertions.assertTrue(
                themeNames.contains(GridVariant.NO_BORDER.getVariantName()));
    }

    @Test
    void addThemeVariant_removeThemeVariant_themeNamesDoesNotContainThemeVariant() {
        var grid = new Grid<>();
        grid.addThemeVariants(GridVariant.NO_BORDER);
        grid.removeThemeVariants(GridVariant.NO_BORDER);

        var themeNames = grid.getThemeNames();
        Assertions.assertFalse(
                themeNames.contains(GridVariant.NO_BORDER.getVariantName()));
    }

    @Test
    void setThemeVariant_addsAndRemovesThemeVariant() {
        var grid = new Grid<>();
        grid.setThemeVariant(GridVariant.NO_BORDER, true);
        Assertions.assertEquals(Set.of(GridVariant.NO_BORDER.getVariantName()),
                grid.getThemeNames());

        grid.setThemeVariant(GridVariant.NO_BORDER, false);
        Assertions.assertTrue(grid.getThemeNames().isEmpty());
    }

    @Test
    void setThemeVariant_nullVariant_throws() {
        var grid = new Grid<>();
        Assertions.assertThrows(NullPointerException.class,
                () -> grid.setThemeVariant(null, true));
    }

    @Test
    void setThemeVariants_replacesExistingThemeVariants() {
        var grid = new Grid<>();
        grid.addThemeVariants(GridVariant.NO_BORDER);
        grid.setThemeVariants(GridVariant.ROW_STRIPES,
                GridVariant.COLUMN_BORDERS);

        Assertions.assertEquals(
                Set.of(GridVariant.ROW_STRIPES.getVariantName(),
                        GridVariant.COLUMN_BORDERS.getVariantName()),
                grid.getThemeNames());
    }

    @Test
    void setThemeVariantsWithFlag_addsAndRemovesThemeVariants() {
        var grid = new Grid<>();
        grid.addThemeVariants(GridVariant.NO_BORDER);
        grid.setThemeVariants(true, GridVariant.ROW_STRIPES,
                GridVariant.COLUMN_BORDERS);
        Assertions.assertEquals(
                Set.of(GridVariant.NO_BORDER.getVariantName(),
                        GridVariant.ROW_STRIPES.getVariantName(),
                        GridVariant.COLUMN_BORDERS.getVariantName()),
                grid.getThemeNames());

        grid.setThemeVariants(false, GridVariant.ROW_STRIPES,
                GridVariant.COLUMN_BORDERS);
        Assertions.assertEquals(Set.of(GridVariant.NO_BORDER.getVariantName()),
                grid.getThemeNames());
    }

    @TestFactory
    Stream<DynamicTest> bindThemeVariant() {
        var variant = GridVariant.ROW_STRIPES;
        return generateOneWayBindingTests(Grid::new,
                (c, s) -> c.bindThemeVariant(variant, s),
                c -> c.getThemeNames().contains(variant.getVariantName()),
                (c, v) -> c.setThemeVariant(variant, v), true, false);
    }

    @TestFactory
    Stream<DynamicTest> bindThemeVariants() {
        return generateOneWayBindingTests(Grid::new, Grid::bindThemeVariants,
                c -> Stream.of(GridVariant.NO_BORDER, GridVariant.ROW_STRIPES)
                        .filter(v -> c.getThemeNames()
                                .contains(v.getVariantName()))
                        .toList(),
                (c, v) -> c.setThemeVariants(v.toArray(GridVariant[]::new)),
                List.of(GridVariant.NO_BORDER),
                List.of(GridVariant.ROW_STRIPES));
    }
}
