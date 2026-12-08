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

import java.io.Serializable;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * The internationalization properties for {@link GridColumnConfigurator}. Use
 * it to translate the texts and accessible names of the configurator.
 *
 * @see GridColumnConfigurator#setI18n(GridColumnConfiguratorI18n)
 *
 * @author Vaadin Ltd.
 * @since 25.5
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class GridColumnConfiguratorI18n implements Serializable {
    private String title;
    private String searchFieldLabel;
    private String sortAlphabetically;
    private String allColumns;
    private String filteredColumns;
    private String filterResultNone;
    private String filterResultOne;
    private String filterResultMany;

    /**
     * Gets the title of the configurator.
     *
     * @return the title
     */
    public String getTitle() {
        return title;
    }

    /**
     * Sets the title of the configurator.
     *
     * @param title
     *            the title
     * @return this instance for method chaining
     */
    public GridColumnConfiguratorI18n setTitle(String title) {
        this.title = title;
        return this;
    }

    /**
     * Gets the label of the field that searches the list of columns.
     *
     * @return the label of the search field
     */
    public String getSearchFieldLabel() {
        return searchFieldLabel;
    }

    /**
     * Sets the label of the field that searches the list of columns. It is used
     * as the placeholder and the accessible name of the field.
     *
     * @param searchFieldLabel
     *            the label of the search field
     * @return this instance for method chaining
     */
    public GridColumnConfiguratorI18n setSearchFieldLabel(
            String searchFieldLabel) {
        this.searchFieldLabel = searchFieldLabel;
        return this;
    }

    /**
     * Gets the accessible name of the button that sorts the list of columns
     * alphabetically.
     *
     * @return the accessible name of the sort button
     */
    public String getSortAlphabetically() {
        return sortAlphabetically;
    }

    /**
     * Sets the accessible name of the button that sorts the list of columns
     * alphabetically. It is also shown as the tooltip of the button.
     *
     * @param sortAlphabetically
     *            the accessible name of the sort button
     * @return this instance for method chaining
     */
    public GridColumnConfiguratorI18n setSortAlphabetically(
            String sortAlphabetically) {
        this.sortAlphabetically = sortAlphabetically;
        return this;
    }

    /**
     * Gets the label of the checkbox that shows or hides all columns.
     *
     * @return the label of the checkbox for all columns
     */
    public String getAllColumns() {
        return allColumns;
    }

    /**
     * Sets the label of the checkbox that shows or hides all columns.
     *
     * @param allColumns
     *            the label of the checkbox for all columns
     * @return this instance for method chaining
     */
    public GridColumnConfiguratorI18n setAllColumns(String allColumns) {
        this.allColumns = allColumns;
        return this;
    }

    /**
     * Gets the label of the checkbox that shows or hides all columns, used
     * while the list of columns is filtered with the search field.
     *
     * @return the label of the checkbox for all filtered columns
     */
    public String getFilteredColumns() {
        return filteredColumns;
    }

    /**
     * Sets the label of the checkbox that shows or hides all columns, used
     * while the list of columns is filtered with the search field. The checkbox
     * then only affects the columns that match the search.
     *
     * @param filteredColumns
     *            the label of the checkbox for all filtered columns
     * @return this instance for method chaining
     */
    public GridColumnConfiguratorI18n setFilteredColumns(
            String filteredColumns) {
        this.filteredColumns = filteredColumns;
        return this;
    }

    /**
     * Gets the text announced to screen readers when no column matches the
     * search.
     *
     * @return the announcement for no matching columns
     */
    public String getFilterResultNone() {
        return filterResultNone;
    }

    /**
     * Sets the text announced to screen readers when no column matches the
     * search.
     *
     * @param filterResultNone
     *            the announcement for no matching columns
     * @return this instance for method chaining
     */
    public GridColumnConfiguratorI18n setFilterResultNone(
            String filterResultNone) {
        this.filterResultNone = filterResultNone;
        return this;
    }

    /**
     * Gets the text announced to screen readers when one column matches the
     * search.
     *
     * @return the announcement for one matching column
     */
    public String getFilterResultOne() {
        return filterResultOne;
    }

    /**
     * Sets the text announced to screen readers when one column matches the
     * search.
     *
     * @param filterResultOne
     *            the announcement for one matching column
     * @return this instance for method chaining
     */
    public GridColumnConfiguratorI18n setFilterResultOne(
            String filterResultOne) {
        this.filterResultOne = filterResultOne;
        return this;
    }

    /**
     * Gets the text announced to screen readers when several columns match the
     * search.
     *
     * @return the announcement for several matching columns
     */
    public String getFilterResultMany() {
        return filterResultMany;
    }

    /**
     * Sets the text announced to screen readers when several columns match the
     * search. The text {@code {count}} is replaced with the number of matching
     * columns.
     *
     * @param filterResultMany
     *            the announcement for several matching columns
     * @return this instance for method chaining
     */
    public GridColumnConfiguratorI18n setFilterResultMany(
            String filterResultMany) {
        this.filterResultMany = filterResultMany;
        return this;
    }
}
