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
package com.vaadin.flow.component.datepicker;

import com.vaadin.flow.dom.Element;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsDefinitionImport;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsModuleInvokers;

/**
 * The functions of the date picker connector module that {@link DatePicker}
 * calls, for
 * {@link com.vaadin.flow.component.page.Page#executeModuleJs(Class)}. The
 * module is loaded with the views that use the component, so a call runs before
 * the calls on the date picker element that follow it and use the connector.
 * <p>
 * For internal use only. May be renamed or removed in a future release.
 */
@JsDefinition
@JsDefinitionImport(from = "./vaadin-date-picker/datepickerConnector.ts")
interface DatePickerConnectorJs extends JsModuleInvokers {

    /**
     * Installs the date picker connector, <code>$connector</code>, on the date
     * picker element, if the element exists on the client.
     *
     * @param datePicker
     *            the date picker element
     */
    @JsExpression("if ($0) this.initLazy($0)")
    void initLazy(Element datePicker);
}
