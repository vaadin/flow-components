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

import com.vaadin.flow.component.HasElement;
import com.vaadin.flow.component.Synchronize;
import com.vaadin.flow.dom.Element;

/**
 * Mixin interface for {@link Grid} columns.
 *
 * @param <T>
 *            the subclass type
 *
 * @author Vaadin Ltd.
 */
interface ColumnBase<T extends ColumnBase<T>> extends HasElement {

    /**
     * When set to {@code true}, the column is user-resizable. By default this
     * is set to {@code false}.
     *
     * @param resizable
     *            whether to allow user resizing of this column
     * @return this column, for method chaining
     */
    @SuppressWarnings("unchecked")
    default T setResizable(boolean resizable) {
        getElement().setProperty("resizable", resizable);
        return (T) this;
    }

    /**
     * Gets whether this column is user-resizable.
     *
     * @return whether this column is user-resizable
     */
    @Synchronize("resizable-changed")
    default boolean isResizable() {
        return getElement().getProperty("resizable", false);
    }

    /**
     * Sets this column's frozen state.
     * <p>
     * <strong>Note:</strong> Columns are frozen in-place, freeze columns from
     * left to right for a consistent outcome.
     *
     * @param frozen
     *            whether to freeze or unfreeze this column
     * @return this column, for method chaining
     */
    @SuppressWarnings("unchecked")
    default T setFrozen(boolean frozen) {
        getElement().setProperty("frozen", frozen);
        return (T) this;
    }

    /**
     * Gets the this column's frozen state.
     *
     * @return whether this column is frozen
     */
    @Synchronize("frozen-changed")
    default boolean isFrozen() {
        return getElement().getProperty("frozen", false);
    }

    /**
     * Sets this column's frozen state.
     * <p>
     * <strong>Note:</strong> Columns are frozen in-place, freeze columns from
     * right to left for a consistent outcome.
     *
     * @param frozenToEnd
     *            whether to freeze or unfreeze this column
     * @return this column, for method chaining
     * @since 23.1
     */
    @SuppressWarnings("unchecked")
    default T setFrozenToEnd(boolean frozenToEnd) {
        getElement().setProperty("frozenToEnd", frozenToEnd);
        return (T) this;
    }

    /**
     * Gets the this column's frozen state.
     *
     * @return whether this column is frozen to end
     * @since 23.1
     */
    @Synchronize("frozen-to-end-changed")
    default boolean isFrozenToEnd() {
        return getElement().getProperty("frozenToEnd", false);
    }

    /**
     * Sets the column text align.
     *
     * @param textAlign
     *            the text alignment of the column. Setting it to
     *            <code>null</code> resets the alignment to the default value
     *            {@link ColumnTextAlign#START}.
     * @return this column, for method chaining
     */
    @SuppressWarnings("unchecked")
    default T setTextAlign(ColumnTextAlign textAlign) {
        getElement().setProperty("textAlign",
                textAlign == null ? null : textAlign.getPropertyValue());

        // Propagate text align to parent columns
        if (getElement().getParent() != null) {
            getElement().getParent().getComponent()
                    .filter(parent -> parent instanceof AbstractColumn<?>
                            && parent.getChildren().count() == 1)
                    .map(AbstractColumn.class::cast)
                    .ifPresent(parent -> parent.setTextAlign(textAlign));
        }

        return (T) this;
    }

    /**
     * Gets the column text align. The default is {@link ColumnTextAlign#START}.
     *
     * @return the column text align, not <code>null</code>
     */
    @Synchronize("text-align-changed")
    default ColumnTextAlign getTextAlign() {
        return ColumnTextAlign
                .fromPropertyValue(getElement().getProperty("textAlign"));
    }

    /**
     * Sets a custom part name for the header cell.
     *
     * @param headerPartName
     *            the part name to set
     * @return this column, for method chaining
     */
    @SuppressWarnings("unchecked")
    default T setHeaderPartName(String headerPartName) {
        getElement().setProperty("headerPartName", headerPartName);
        return (T) this;
    }

    /**
     * Gets the custom part name of the header cell.
     *
     * @return the part name
     */
    default String getHeaderPartName() {
        return getElement().getProperty("headerPartName");
    }

    /**
     * Sets a custom part name for the footer cell.
     *
     * @param footerPartName
     *            the part name to set
     * @return this column, for method chaining
     */
    @SuppressWarnings("unchecked")
    default T setFooterPartName(String footerPartName) {
        getElement().setProperty("footerPartName", footerPartName);
        return (T) this;
    }

    /**
     * Gets the custom part name of the footer cell.
     *
     * @return the part name
     */
    default String getFooterPartName() {
        return getElement().getProperty("footerPartName");
    }

    /**
     * Gets the human-friendly name of this column.
     *
     * @return the label, or {@code null} if no label is set
     * @see #setLabel(String)
     * @since 25.5
     */
    default String getLabel() {
        return getElement().getProperty("label");
    }

    /**
     * Sets the human-friendly name of this column, which is used where the
     * columns of the grid are listed by name, for example in a column
     * configurator that lets the user show and hide columns. The grid itself
     * does not display the label.
     * <p>
     * When no label is set, the header text is used as the name instead. Text
     * inside a header component is not used, so set a label for a column whose
     * header is a component, or whose header text alone does not describe the
     * column well enough.
     * <p>
     * By default, no label is set.
     *
     * @param label
     *            the label, or {@code null} to remove it
     * @return this column, for method chaining
     * @since 25.5
     */
    @SuppressWarnings("unchecked")
    default T setLabel(String label) {
        if (label == null) {
            getElement().removeProperty("label");
        } else {
            getElement().setProperty("label", label);
        }
        return (T) this;
    }

    /**
     * Gets the underlying column element.
     * <p>
     * <strong>It is highly discouraged to directly use the API exposed by the
     * returned element.</strong>
     *
     * @return the root element of this component
     */
    @Override
    Element getElement();
}
