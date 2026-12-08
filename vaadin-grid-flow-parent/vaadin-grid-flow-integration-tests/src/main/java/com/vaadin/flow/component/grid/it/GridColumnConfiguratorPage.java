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
import com.vaadin.flow.component.grid.GridColumnConfigurator.ListOrder;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.data.bean.Gender;
import com.vaadin.flow.data.bean.Person;
import com.vaadin.flow.router.Route;

@Route("vaadin-grid/column-configurator")
public class GridColumnConfiguratorPage extends Div {

    private boolean keepEmailVisible;

    public GridColumnConfiguratorPage() {
        var grid = new Grid<Person>();
        grid.setAllRowsVisible(true);
        grid.setItems(
                new Person("Jorma", "Testaaja", "jorma@testaaja.com", 2018,
                        Gender.MALE, null),
                new Person("Maija", "Mallikas", "maija@mallikas.com", 1990,
                        Gender.FEMALE, null));

        var firstNameColumn = grid.addColumn(Person::getFirstName)
                .setKey("firstName").setHeader("First name").setHideable(false);
        var lastNameColumn = grid.addColumn(Person::getLastName)
                .setKey("lastName").setHeader("Last name");
        var emailColumn = grid.addColumn(Person::getEmail).setKey("email")
                .setHeader("Email");
        var ageColumn = grid.addColumn(Person::getAge).setKey("age")
                .setHeader(new Span("Yrs")).setLabel("Age");
        ageColumn.setVisible(false);
        grid.addColumn(Person::getGender).setKey("gender").setHeader("Gender");
        grid.prependHeaderRow().join(firstNameColumn, lastNameColumn)
                .setText("Name");

        var configurator = new GridColumnConfigurator(grid);
        configurator.setSearchFieldVisible(true);
        configurator.setSortButtonVisible(true);
        configurator.setAllColumnsCheckboxVisible(true);
        configurator.setWidth("300px");

        var eventLog = new Div();
        eventLog.setId("event-log");
        grid.addColumnVisibilityChangeListener(event -> {
            if (keepEmailVisible) {
                emailColumn.setVisible(true);
            }
            eventLog.setText((event.isFromClient() ? "client" : "server") + ": "
                    + event.getColumns().stream()
                            .map(column -> column.getKey() + "="
                                    + column.isVisible())
                            .collect(Collectors.joining(", ")));
        });

        var hideLastName = new NativeButton("Hide last name",
                event -> lastNameColumn.setVisible(false));
        hideLastName.setId("hide-last-name");

        var keepEmail = new NativeButton("Keep email visible",
                event -> keepEmailVisible = true);
        keepEmail.setId("keep-email-visible");

        var addColumn = new NativeButton("Add column",
                event -> grid.addColumn(Person::getId).setHeader("Id"));
        addColumn.setId("add-column");

        var listOrderLog = new Div();
        listOrderLog.setId("list-order-log");
        var logListOrder = new NativeButton("Log list order",
                event -> listOrderLog
                        .setText(configurator.getListOrder().name()));
        logListOrder.setId("log-list-order");

        var sortList = new NativeButton("Sort list alphabetically",
                event -> configurator.setListOrder(ListOrder.ALPHABETIC));
        sortList.setId("sort-list-alphabetically");

        add(configurator, grid, eventLog, hideLastName, keepEmail, addColumn,
                listOrderLog, logListOrder, sortList);
    }
}
