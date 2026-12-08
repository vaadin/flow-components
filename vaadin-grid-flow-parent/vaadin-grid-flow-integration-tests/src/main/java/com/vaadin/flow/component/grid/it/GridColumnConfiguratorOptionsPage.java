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

import java.util.stream.Collectors;

import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridColumnConfigurator;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.data.bean.Gender;
import com.vaadin.flow.data.bean.Person;
import com.vaadin.flow.router.Route;

@Route("vaadin-grid/column-configurator-options")
public class GridColumnConfiguratorOptionsPage extends Div {

    public GridColumnConfiguratorOptionsPage() {
        var grid = new Grid<Person>();
        grid.setAllRowsVisible(true);
        grid.setColumnReorderingAllowed(true);
        grid.setItems(
                new Person("Jorma", "Testaaja", "jorma@testaaja.com", 2018,
                        Gender.MALE, null),
                new Person("Maija", "Mallikas", "maija@mallikas.com", 1990,
                        Gender.FEMALE, null));

        var firstNameColumn = grid.addColumn(Person::getFirstName)
                .setKey("firstName").setHeader("First name").setWidth("150px")
                .setFlexGrow(0).setResizable(true);
        var lastNameColumn = grid.addColumn(Person::getLastName)
                .setKey("lastName").setHeader("Last name").setResizable(true);
        grid.addColumn(Person::getEmail).setKey("email").setHeader("Email")
                .setFreezable(true);
        grid.addColumn(Person::getAge).setKey("age").setHeader("Age");
        grid.prependHeaderRow().join(firstNameColumn, lastNameColumn)
                .setText("Name");

        var configurator = new GridColumnConfigurator(grid);
        configurator.setColumnOptionsVisible(true);
        configurator.setResizeStep(30);
        configurator.setWidth("300px");
        var footer = new Span("Changes apply at once");
        footer.setId("footer");
        configurator.addToFooter(footer);

        var focusConfigurator = new NativeButton("Focus configurator",
                event -> configurator.focus());
        focusConfigurator.setId("focus-configurator");

        var reorderLog = new Div();
        reorderLog.setId("reorder-log");
        grid.addColumnReorderListener(event -> reorderLog
                .setText(event.getColumns().stream().map(Grid.Column::getKey)
                        .collect(Collectors.joining(", "))));

        var resizeLog = new Div();
        resizeLog.setId("resize-log");
        grid.addColumnResizeListener(event -> {
            var column = event.getResizedColumn();
            resizeLog.setText(column.getKey() + "=" + column.getWidth());
        });

        var freezeLog = new Div();
        freezeLog.setId("freeze-log");
        grid.addColumnFreezeListener(event -> freezeLog.setText(event
                .getColumns().stream()
                .map(column -> column.getKey() + ": frozen=" + column.isFrozen()
                        + ", frozenToEnd=" + column.isFrozenToEnd())
                .collect(Collectors.joining("; "))));

        var columnOrderLog = new Div();
        columnOrderLog.setId("column-order-log");
        var logColumnOrder = new NativeButton("Log column order",
                event -> columnOrderLog.setText(
                        grid.getColumns().stream().map(Grid.Column::getKey)
                                .collect(Collectors.joining(", "))));
        logColumnOrder.setId("log-column-order");

        var toggleGrid = new NativeButton("Detach or attach grid", event -> {
            if (grid.isAttached()) {
                remove(grid);
            } else {
                addComponentAtIndex(1, grid);
            }
        });
        toggleGrid.setId("toggle-grid");

        add(configurator, grid, reorderLog, resizeLog, freezeLog,
                columnOrderLog, focusConfigurator, logColumnOrder, toggleGrid);
    }
}
