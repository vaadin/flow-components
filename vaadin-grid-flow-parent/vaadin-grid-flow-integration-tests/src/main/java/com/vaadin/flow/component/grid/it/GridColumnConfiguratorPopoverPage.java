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
package com.vaadin.flow.component.grid.it;

import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridColumnConfigurator;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.component.popover.Popover;
import com.vaadin.flow.component.popover.PopoverPosition;
import com.vaadin.flow.data.bean.Gender;
import com.vaadin.flow.data.bean.Person;
import com.vaadin.flow.router.Route;

@Route("vaadin-grid/column-configurator-popover")
public class GridColumnConfiguratorPopoverPage extends Div {

    public GridColumnConfiguratorPopoverPage() {
        var grid = new Grid<Person>();
        grid.setAllRowsVisible(true);
        grid.setColumnReorderingAllowed(true);
        grid.setItems(
                new Person("Jorma", "Testaaja", "jorma@testaaja.com", 2018,
                        Gender.MALE, null),
                new Person("Maija", "Mallikas", "maija@mallikas.com", 1990,
                        Gender.FEMALE, null));
        grid.addColumn(Person::getFirstName).setHeader("First name")
                .setHideable(false);
        grid.addColumn(Person::getLastName).setHeader("Last name");
        grid.addColumn(Person::getEmail).setHeader("Email");
        grid.addColumn(Person::getAge).setHeader("Age");
        grid.addColumn(Person::getGender).setHeader("Gender");

        var configurator = new GridColumnConfigurator(grid);
        configurator.setTitleVisible(true);
        configurator.setSearchFieldVisible(true);
        configurator.setSortButtonVisible(true);
        configurator.setAllColumnsCheckboxVisible(true);

        var button = new NativeButton("Columns");
        button.setId("columns-button");

        var popover = new Popover(configurator);
        popover.setTarget(button);
        popover.setPosition(PopoverPosition.BOTTOM_END);
        popover.addOpenedChangeListener(event -> {
            if (event.isOpened()) {
                configurator.focus();
            }
        });

        grid.setHeaderSuffix(button);

        add(grid);
    }
}
