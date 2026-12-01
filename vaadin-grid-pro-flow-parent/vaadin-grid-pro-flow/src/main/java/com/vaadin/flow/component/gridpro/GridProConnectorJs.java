/**
 * Copyright 2000-2026 Vaadin Ltd.
 *
 * This program is available under Vaadin Commercial License and Service Terms.
 *
 * See {@literal <https://vaadin.com/commercial-license-and-service-terms>} for the full
 * license.
 */
package com.vaadin.flow.component.gridpro;

import com.vaadin.flow.dom.Element;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsDefinitionImport;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsModuleInvokers;

/**
 * The functions of the Grid Pro connector module that {@link GridPro} and its
 * edit columns call, for
 * {@link com.vaadin.flow.component.page.Page#executeModuleJs(Class)}. The
 * module is loaded with the views that use Grid Pro.
 * <p>
 * For internal use only. May be renamed or removed in a future release.
 */
@JsDefinition
@JsDefinitionImport(from = "./gridProConnector.js")
interface GridProConnectorJs extends JsModuleInvokers {

    /**
     * Sets up the animation of the cells that are being updated, if the grid
     * element exists on the client.
     *
     * @param grid
     *            the grid element
     */
    @JsExpression("if ($0) this.initUpdatingCellAnimation($0)")
    void initUpdatingCellAnimation(Element grid);

    /**
     * Clears the cell that is shown as being updated, if the grid element
     * exists on the client.
     *
     * @param grid
     *            the grid element
     */
    @JsExpression("if ($0) this.clearUpdatingCell($0)")
    void clearUpdatingCell(Element grid);

    /**
     * Sets up the provider that tells whether a cell of the column can be
     * edited, if the column element exists on the client.
     *
     * @param column
     *            the column element
     */
    @JsExpression("if ($0) this.initCellEditableProvider($0)")
    void initCellEditableProvider(Element column);

    /**
     * Updates the value of a custom editor with the value of the edited item.
     *
     * @param editor
     *            the element of the custom editor
     * @param itemKey
     *            the key of the edited item
     * @param grid
     *            the grid element
     */
    void handleCustomEditorValueUpdate(Element editor, String itemKey,
            Element grid);

    /**
     * Patches the edit mode renderer of a column.
     *
     * @param column
     *            the column element
     */
    void patchEditModeRenderer(Element column);

    /**
     * Sets the component that a column renders in edit mode.
     *
     * @param column
     *            the column element
     * @param editor
     *            the element of the editor component
     */
    void setEditModeRenderer(Element column, Element editor);
}
