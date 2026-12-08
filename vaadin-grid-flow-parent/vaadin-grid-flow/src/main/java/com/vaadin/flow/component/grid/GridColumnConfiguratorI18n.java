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
    private String matchingColumns;
    private String searchResultNone;
    private String searchResultOne;
    private String searchResultMany;
    private String columnOptions;
    private String moveTowardsStart;
    private String moveTowardsEnd;
    private String grow;
    private String shrink;
    private String autoWidth;
    private String freezeToStart;
    private String freezeToEnd;
    private String unfreeze;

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
     * while the list of columns is searched.
     *
     * @return the label of the checkbox for all matching columns
     */
    public String getMatchingColumns() {
        return matchingColumns;
    }

    /**
     * Sets the label of the checkbox that shows or hides all columns, used
     * while the list of columns is searched. The checkbox then only affects the
     * columns that match the search.
     *
     * @param matchingColumns
     *            the label of the checkbox for all matching columns
     * @return this instance for method chaining
     */
    public GridColumnConfiguratorI18n setMatchingColumns(
            String matchingColumns) {
        this.matchingColumns = matchingColumns;
        return this;
    }

    /**
     * Gets the text announced to screen readers when no column matches the
     * search.
     *
     * @return the announcement for no matching columns
     */
    public String getSearchResultNone() {
        return searchResultNone;
    }

    /**
     * Sets the text announced to screen readers when no column matches the
     * search.
     *
     * @param searchResultNone
     *            the announcement for no matching columns
     * @return this instance for method chaining
     */
    public GridColumnConfiguratorI18n setSearchResultNone(
            String searchResultNone) {
        this.searchResultNone = searchResultNone;
        return this;
    }

    /**
     * Gets the text announced to screen readers when one column matches the
     * search.
     *
     * @return the announcement for one matching column
     */
    public String getSearchResultOne() {
        return searchResultOne;
    }

    /**
     * Sets the text announced to screen readers when one column matches the
     * search.
     *
     * @param searchResultOne
     *            the announcement for one matching column
     * @return this instance for method chaining
     */
    public GridColumnConfiguratorI18n setSearchResultOne(
            String searchResultOne) {
        this.searchResultOne = searchResultOne;
        return this;
    }

    /**
     * Gets the text announced to screen readers when several columns match the
     * search.
     *
     * @return the announcement for several matching columns
     */
    public String getSearchResultMany() {
        return searchResultMany;
    }

    /**
     * Sets the text announced to screen readers when several columns match the
     * search. The text {@code {count}} is replaced with the number of matching
     * columns.
     *
     * @param searchResultMany
     *            the announcement for several matching columns
     * @return this instance for method chaining
     */
    public GridColumnConfiguratorI18n setSearchResultMany(
            String searchResultMany) {
        this.searchResultMany = searchResultMany;
        return this;
    }

    /**
     * Gets the accessible name of the button that opens the options of a
     * column.
     *
     * @return the accessible name of the column options button
     */
    public String getColumnOptions() {
        return columnOptions;
    }

    /**
     * Sets the accessible name of the button that opens the options of a
     * column. The text {@code {column}} is replaced with the name of the
     * column.
     *
     * @param columnOptions
     *            the accessible name of the column options button
     * @return this instance for method chaining
     */
    public GridColumnConfiguratorI18n setColumnOptions(String columnOptions) {
        this.columnOptions = columnOptions;
        return this;
    }

    /**
     * Gets the text of the option that moves a column towards the start of the
     * grid.
     *
     * @return the text of the option that moves a column towards the start
     */
    public String getMoveTowardsStart() {
        return moveTowardsStart;
    }

    /**
     * Sets the text of the option that moves a column towards the start of the
     * grid, which is to the left in left-to-right languages.
     *
     * @param moveTowardsStart
     *            the text of the option that moves a column towards the start
     * @return this instance for method chaining
     */
    public GridColumnConfiguratorI18n setMoveTowardsStart(
            String moveTowardsStart) {
        this.moveTowardsStart = moveTowardsStart;
        return this;
    }

    /**
     * Gets the text of the option that moves a column towards the end of the
     * grid.
     *
     * @return the text of the option that moves a column towards the end
     */
    public String getMoveTowardsEnd() {
        return moveTowardsEnd;
    }

    /**
     * Sets the text of the option that moves a column towards the end of the
     * grid, which is to the right in left-to-right languages.
     *
     * @param moveTowardsEnd
     *            the text of the option that moves a column towards the end
     * @return this instance for method chaining
     */
    public GridColumnConfiguratorI18n setMoveTowardsEnd(String moveTowardsEnd) {
        this.moveTowardsEnd = moveTowardsEnd;
        return this;
    }

    /**
     * Gets the text of the option that makes a column wider.
     *
     * @return the text of the option that makes a column wider
     */
    public String getGrow() {
        return grow;
    }

    /**
     * Sets the text of the option that makes a column wider.
     *
     * @param grow
     *            the text of the option that makes a column wider
     * @return this instance for method chaining
     */
    public GridColumnConfiguratorI18n setGrow(String grow) {
        this.grow = grow;
        return this;
    }

    /**
     * Gets the text of the option that makes a column narrower.
     *
     * @return the text of the option that makes a column narrower
     */
    public String getShrink() {
        return shrink;
    }

    /**
     * Sets the text of the option that makes a column narrower.
     *
     * @param shrink
     *            the text of the option that makes a column narrower
     * @return this instance for method chaining
     */
    public GridColumnConfiguratorI18n setShrink(String shrink) {
        this.shrink = shrink;
        return this;
    }

    /**
     * Gets the text of the option that sets the width of a column to fit its
     * content.
     *
     * @return the text of the option that fits a column to its content
     */
    public String getAutoWidth() {
        return autoWidth;
    }

    /**
     * Sets the text of the option that sets the width of a column to fit its
     * content.
     *
     * @param autoWidth
     *            the text of the option that fits a column to its content
     * @return this instance for method chaining
     */
    public GridColumnConfiguratorI18n setAutoWidth(String autoWidth) {
        this.autoWidth = autoWidth;
        return this;
    }

    /**
     * Gets the text of the option that freezes a column to the start of the
     * grid.
     *
     * @return the text of the option that freezes a column to the start
     */
    public String getFreezeToStart() {
        return freezeToStart;
    }

    /**
     * Sets the text of the option that freezes a column to the start of the
     * grid, which is the left side in left-to-right languages.
     *
     * @param freezeToStart
     *            the text of the option that freezes a column to the start
     * @return this instance for method chaining
     */
    public GridColumnConfiguratorI18n setFreezeToStart(String freezeToStart) {
        this.freezeToStart = freezeToStart;
        return this;
    }

    /**
     * Gets the text of the option that freezes a column to the end of the grid.
     *
     * @return the text of the option that freezes a column to the end
     */
    public String getFreezeToEnd() {
        return freezeToEnd;
    }

    /**
     * Sets the text of the option that freezes a column to the end of the grid,
     * which is the right side in left-to-right languages.
     *
     * @param freezeToEnd
     *            the text of the option that freezes a column to the end
     * @return this instance for method chaining
     */
    public GridColumnConfiguratorI18n setFreezeToEnd(String freezeToEnd) {
        this.freezeToEnd = freezeToEnd;
        return this;
    }

    /**
     * Gets the text of the option that unfreezes a column.
     *
     * @return the text of the option that unfreezes a column
     */
    public String getUnfreeze() {
        return unfreeze;
    }

    /**
     * Sets the text of the option that unfreezes a column.
     *
     * @param unfreeze
     *            the text of the option that unfreezes a column
     * @return this instance for method chaining
     */
    public GridColumnConfiguratorI18n setUnfreeze(String unfreeze) {
        this.unfreeze = unfreeze;
        return this;
    }
}
