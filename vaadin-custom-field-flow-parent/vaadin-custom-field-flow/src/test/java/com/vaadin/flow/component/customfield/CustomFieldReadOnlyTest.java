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
package com.vaadin.flow.component.customfield;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.vaadin.flow.signals.local.ValueSignal;
import com.vaadin.tests.AbstractSignalsTest;

class CustomFieldReadOnlyTest extends AbstractSignalsTest {

    private CustomField<Object> field;

    @BeforeEach
    void setup() {
        field = new CustomField<>() {
            @Override
            protected Object generateModelValue() {
                return null;
            }

            @Override
            protected void setPresentationValue(Object newPresentationValue) {
                // No presentation state in this test field.
            }
        };
    }

    @Test
    void setReadOnly_togglesReadonlyAttributeNotProperty() {
        Assertions.assertFalse(field.isReadOnly());
        Assertions.assertFalse(field.getElement().hasAttribute("readonly"));

        field.setReadOnly(true);
        Assertions.assertTrue(field.isReadOnly());
        Assertions.assertTrue(field.getElement().hasAttribute("readonly"));
        Assertions.assertFalse(field.getElement().hasProperty("readonly"));

        field.setReadOnly(false);
        Assertions.assertFalse(field.isReadOnly());
        Assertions.assertFalse(field.getElement().hasAttribute("readonly"));
    }

    @Test
    void bindReadOnly_updatesReadonlyAttribute() {
        var signal = new ValueSignal<>(false);
        field.bindReadOnly(signal);
        ui.add(field);

        Assertions.assertFalse(field.isReadOnly());
        Assertions.assertFalse(field.getElement().hasAttribute("readonly"));

        signal.set(true);
        Assertions.assertTrue(field.isReadOnly());
        Assertions.assertTrue(field.getElement().hasAttribute("readonly"));

        signal.set(false);
        Assertions.assertFalse(field.isReadOnly());
        Assertions.assertFalse(field.getElement().hasAttribute("readonly"));
    }
}
