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

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.vaadin.flow.component.shared.HasThemeVariant;

class GridVariantTest {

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
    void implementsHasThemeVariant() {
        Assertions
                .assertTrue(HasThemeVariant.class.isAssignableFrom(Grid.class));
    }

    @Test
    void setThemeVariant_addsAndRemovesThemeVariant() {
        var grid = new Grid<>();
        grid.setThemeVariant(GridVariant.NO_BORDER, true);
        Assertions.assertTrue(grid.getThemeNames()
                .contains(GridVariant.NO_BORDER.getVariantName()));

        grid.setThemeVariant(GridVariant.NO_BORDER, false);
        Assertions.assertTrue(grid.getThemeNames().isEmpty());
    }
}
