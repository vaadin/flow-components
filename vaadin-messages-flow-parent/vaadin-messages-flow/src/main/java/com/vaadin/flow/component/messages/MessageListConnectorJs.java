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
package com.vaadin.flow.component.messages;

import com.vaadin.flow.dom.Element;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsDefinitionImport;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsModuleInvokers;

import tools.jackson.databind.node.ArrayNode;

/**
 * The functions of the message list connector module that {@link MessageList}
 * calls, for
 * {@link com.vaadin.flow.component.page.Page#executeModuleJs(Class)}. The
 * module is loaded with the views that use the message list. Each method skips
 * the call if the message list element does not exist on the client.
 * <p>
 * For internal use only. May be renamed or removed in a future release.
 */
@JsDefinition
@JsDefinitionImport(from = "./messageListConnector.js")
interface MessageListConnectorJs extends JsModuleInvokers {

    /**
     * Replaces all items of the message list.
     *
     * @param list
     *            the message list element
     * @param items
     *            the items
     * @param locale
     *            the language tag of the locale used to format the item times
     */
    @JsExpression("if ($0) this.setItems($0, $1, $2)")
    void setItems(Element list, ArrayNode items, String locale);

    /**
     * Adds items to the end of the message list.
     *
     * @param list
     *            the message list element
     * @param items
     *            the items to add
     * @param locale
     *            the language tag of the locale used to format the item times
     */
    @JsExpression("if ($0) this.addItems($0, $1, $2)")
    void addItems(Element list, ArrayNode items, String locale);

    /**
     * Replaces the text of an item.
     *
     * @param list
     *            the message list element
     * @param text
     *            the new text, or {@code null}
     * @param index
     *            the index of the item
     */
    @JsExpression("if ($0) this.setItemText($0, $1, $2)")
    void setItemText(Element list, String text, int index);

    /**
     * Appends text to the text of an item.
     *
     * @param list
     *            the message list element
     * @param text
     *            the text to append
     * @param index
     *            the index of the item
     */
    @JsExpression("if ($0) this.appendItemText($0, $1, $2)")
    void appendItemText(Element list, String text, int index);
}
