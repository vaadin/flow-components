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
package com.vaadin.flow.component.select;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.shared.SelectionPreservationMode;
import com.vaadin.flow.signals.local.ValueSignal;
import com.vaadin.tests.AbstractSignalsTest;

class SelectSignalTest extends AbstractSignalsTest {

    @Test
    void preserveExistingSelectionOnDataChange_boundSignalKeepsValue() {
        Select<String> select = new Select<>();
        select.setItems(new ArrayList<>(List.of("Ada", "Grace")));
        select.setSelectionPreservationMode(
                SelectionPreservationMode.PRESERVE_EXISTING);
        ValueSignal<String> signal = new ValueSignal<>("Grace");
        select.bindValue(signal, signal::set);
        UI.getCurrent().add(select);

        select.getListDataView().addItem("Linus");

        Assertions.assertEquals("Grace", select.getValue());
        Assertions.assertEquals("Grace", signal.peek());
    }

    @Test
    void discardSelectionOnDataChange_boundSignalIsCleared() {
        Select<String> select = new Select<>();
        select.setItems(new ArrayList<>(List.of("Ada", "Grace")));
        ValueSignal<String> signal = new ValueSignal<>("Grace");
        select.bindValue(signal, signal::set);
        UI.getCurrent().add(select);

        select.getListDataView().addItem("Linus");

        Assertions.assertNull(select.getValue());
        Assertions.assertNull(signal.peek());
    }
}
