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
package com.vaadin.flow.component.shared;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.server.VaadinService;
import com.vaadin.flow.server.VaadinSession;
import com.vaadin.tests.MockUIExtension;

class MockUIExtensionTest {

    @RegisterExtension
    final MockUIExtension ui = new MockUIExtension();

    @Test
    void setUp_setsCurrentInstances() {
        Assertions.assertSame(ui.getUI(), UI.getCurrent());
        Assertions.assertSame(ui.getSession(), VaadinSession.getCurrent());
        Assertions.assertSame(ui.getService(), VaadinService.getCurrent());
    }

    @Test
    void tearDown_clearsCurrentInstances() {
        ui.tearDown();

        Assertions.assertNull(UI.getCurrent());
        Assertions.assertNull(VaadinSession.getCurrent());
        Assertions.assertNull(VaadinService.getCurrent());
    }
}
