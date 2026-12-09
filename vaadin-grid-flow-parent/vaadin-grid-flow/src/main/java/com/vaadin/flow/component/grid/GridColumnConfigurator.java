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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.HasSize;
import com.vaadin.flow.component.HasStyle;
import com.vaadin.flow.component.Synchronize;
import com.vaadin.flow.component.Tag;
import com.vaadin.flow.component.dependency.JsModule;
import com.vaadin.flow.component.dependency.NpmPackage;
import com.vaadin.flow.component.grid.Grid.Column;
import com.vaadin.flow.component.shared.SlotUtils;
import com.vaadin.flow.component.shared.internal.BeforeClientResponseAction;
import com.vaadin.flow.dom.DomEvent;
import com.vaadin.flow.dom.Element;
import com.vaadin.flow.internal.JacksonUtils;
import com.vaadin.flow.shared.Registration;

import tools.jackson.databind.node.ObjectNode;

/**
 * Grid Column Configurator lists the columns of a {@link Grid} and lets the
 * user show and hide them.
 * <p>
 * The configurator is a regular component that you place where it suits the
 * view, typically in a popover or a dialog that opens from a button:
 *
 * <pre>
 * var configurator = new GridColumnConfigurator(grid);
 * var popover = new Popover(configurator);
 * popover.setTarget(button);
 * </pre>
 * <p>
 * A column is listed by its {@link Column#setLabel(String) label}, or by the
 * text of its header when it has no label. A column that has neither is not
 * listed. Columns under a joined header cell are listed as a group under the
 * text of that cell.
 * <p>
 * The configurator always shows the current visibility of the columns of the
 * grid, also when it changes on the server side. The user cannot change a
 * column that is not {@link Column#setHideable(boolean) hideable}. To react
 * when the user shows or hides columns, for example to store the choice, use
 * {@link Grid#addColumnVisibilityChangeListener(com.vaadin.flow.component.ComponentEventListener)}.
 *
 * @author Vaadin Ltd.
 * @since 25.5
 */
@Tag("vaadin-grid-column-configurator")
@NpmPackage(value = "@vaadin/grid", version = "25.4.0-rc1")
@JsModule("@vaadin/grid/src/vaadin-grid-column-configurator.js")
public class GridColumnConfigurator extends Component
        implements HasSize, HasStyle {

    private static final String ITEMS_PROPERTY = "_items";
    private static final String HEADING_LEVEL_PROPERTY = "headingLevel";
    private static final String LIST_ORDER_PROPERTY = "listOrder";
    private static final String RESIZE_STEP_PROPERTY = "resizeStep";
    private static final String FOOTER_SLOT = "footer";
    private static final String EVENT_KEYS = "event.detail.keys";
    private static final String EVENT_HIDDEN = "event.detail.hidden";

    /**
     * The order of the list of columns in a {@link GridColumnConfigurator}.
     *
     * @since 25.5
     */
    public enum ListOrder {
        /**
         * The columns are listed in the order they have in the grid.
         */
        ACTUAL("actual"),

        /**
         * The columns are listed alphabetically by name.
         */
        ALPHABETIC("alphabetic");

        private final String propertyValue;

        ListOrder(String propertyValue) {
            this.propertyValue = propertyValue;
        }
    }

    private final BeforeClientResponseAction itemsUpdate = new BeforeClientResponseAction(
            this, this::updateItems);
    private final BeforeClientResponseAction targetUpdate = new BeforeClientResponseAction(
            this, this::updateTarget);

    private Grid<?> grid;
    private Registration gridRegistration;
    private GridColumnConfiguratorI18n i18n;

    /**
     * Creates a configurator that is not connected to a grid yet.
     *
     * @see #setGrid(Grid)
     */
    public GridColumnConfigurator() {
        // Syncing the client's copy of the items lets the next update correct
        // it, for example when a listener shows a hidden column again.
        getElement()
                .addEventListener("items-visibility-change",
                        this::onItemsVisibilityChange)
                .addEventDataPath(EVENT_KEYS).addEventDataPath(EVENT_HIDDEN)
                .synchronizeProperty(ITEMS_PROPERTY);
        // The grid is only listened to while attached, so that it does not
        // keep a configurator that is no longer used
        addAttachListener(event -> {
            listenToGrid();
            itemsUpdate.schedule();
            // Flow creates a new element for the configurator on each attach
            targetUpdate.schedule();
        });
        addDetachListener(event -> stopListeningToGrid());
    }

    /**
     * Creates a configurator for the columns of the given grid.
     *
     * @param grid
     *            the grid whose columns to list, or {@code null} for none
     */
    public GridColumnConfigurator(Grid<?> grid) {
        this();
        setGrid(grid);
    }

    /**
     * Gets the grid whose columns the configurator lists.
     *
     * @return the grid, or {@code null} if no grid is set
     */
    public Grid<?> getGrid() {
        return grid;
    }

    /**
     * Sets the grid whose columns the configurator lists.
     * <p>
     * By default, no grid is set and the list is empty.
     *
     * @param grid
     *            the grid, or {@code null} to list no columns
     */
    public void setGrid(Grid<?> grid) {
        stopListeningToGrid();
        this.grid = grid;
        if (isAttached()) {
            listenToGrid();
        }
        itemsUpdate.schedule();
        targetUpdate.schedule();
    }

    private void listenToGrid() {
        if (grid != null && gridRegistration == null) {
            gridRegistration = Registration.combine(
                    grid.addColumnsChangeListener(itemsUpdate::schedule),
                    grid.addColumnReorderListener(
                            event -> itemsUpdate.schedule()),
                    grid.addAttachListener(event -> targetUpdate.schedule()),
                    grid.addDetachListener(event -> targetUpdate.schedule()));
        }
    }

    private void stopListeningToGrid() {
        if (gridRegistration != null) {
            gridRegistration.remove();
            gridRegistration = null;
        }
    }

    /**
     * Gets whether the title is shown.
     *
     * @return {@code true} if the title is shown, {@code false} otherwise
     */
    public boolean isTitleVisible() {
        return getElement().getProperty("titleVisible", false);
    }

    /**
     * Sets whether to show a title above the list of columns. The text of the
     * title is set with {@link GridColumnConfiguratorI18n#setTitle(String)}.
     * <p>
     * By default, the title is not shown.
     *
     * @param titleVisible
     *            {@code true} to show the title, {@code false} to hide it
     */
    public void setTitleVisible(boolean titleVisible) {
        getElement().setProperty("titleVisible", titleVisible);
    }

    /**
     * Gets the heading level of the title.
     *
     * @return the heading level, or {@code null} if none is set
     */
    public Integer getHeadingLevel() {
        if (getElement().getPropertyRaw(HEADING_LEVEL_PROPERTY) == null) {
            return null;
        }
        return getElement().getProperty(HEADING_LEVEL_PROPERTY, 0);
    }

    /**
     * Sets the heading level of the title. This sets the {@code aria-level}
     * attribute on the title. The default is 3. Setting {@code null} restores
     * the default.
     *
     * @param headingLevel
     *            the heading level, or {@code null} to remove it
     * @see #setTitleVisible(boolean)
     */
    public void setHeadingLevel(Integer headingLevel) {
        if (headingLevel == null) {
            getElement().removeProperty(HEADING_LEVEL_PROPERTY);
        } else {
            getElement().setProperty(HEADING_LEVEL_PROPERTY, headingLevel);
        }
    }

    /**
     * Gets whether the field to search the list of columns is shown.
     *
     * @return {@code true} if the search field is shown, {@code false}
     *         otherwise
     */
    public boolean isSearchFieldVisible() {
        return getElement().getProperty("searchFieldVisible", false);
    }

    /**
     * Sets whether to show a field that lets the user search the list of
     * columns. Searching does not change the columns of the grid.
     * <p>
     * By default, the search field is not shown.
     *
     * @param searchFieldVisible
     *            {@code true} to show the search field, {@code false} to hide
     *            it
     */
    public void setSearchFieldVisible(boolean searchFieldVisible) {
        getElement().setProperty("searchFieldVisible", searchFieldVisible);
    }

    /**
     * Gets whether the button to sort the list of columns alphabetically is
     * shown.
     *
     * @return {@code true} if the sort button is shown, {@code false} otherwise
     */
    public boolean isSortButtonVisible() {
        return getElement().getProperty("sortButtonVisible", false);
    }

    /**
     * Sets whether to show a button that lets the user sort the list of columns
     * alphabetically. Sorting the list does not change the order of the columns
     * in the grid.
     * <p>
     * By default, the sort button is not shown.
     *
     * @param sortButtonVisible
     *            {@code true} to show the sort button, {@code false} to hide it
     */
    public void setSortButtonVisible(boolean sortButtonVisible) {
        getElement().setProperty("sortButtonVisible", sortButtonVisible);
    }

    /**
     * Gets the order of the list of columns. The value follows the order that
     * the user chooses with the sort button.
     *
     * @return the list order, not {@code null}
     */
    @Synchronize(property = LIST_ORDER_PROPERTY, value = "list-order-changed")
    public ListOrder getListOrder() {
        var value = getElement().getProperty(LIST_ORDER_PROPERTY);
        return ListOrder.ALPHABETIC.propertyValue.equals(value)
                ? ListOrder.ALPHABETIC
                : ListOrder.ACTUAL;
    }

    /**
     * Sets the order of the list of columns. The order of the columns in the
     * grid does not change.
     * <p>
     * The user can change the order when the sort button is
     * {@link #setSortButtonVisible(boolean) shown}.
     * <p>
     * By default, the columns are listed in the order they have in the grid.
     *
     * @param listOrder
     *            the list order, not {@code null}
     */
    public void setListOrder(ListOrder listOrder) {
        Objects.requireNonNull(listOrder, "The list order should not be null");
        getElement().setProperty(LIST_ORDER_PROPERTY, listOrder.propertyValue);
    }

    /**
     * Gets whether the checkbox to show or hide all columns at once is shown.
     *
     * @return {@code true} if the checkbox for all columns is shown,
     *         {@code false} otherwise
     */
    public boolean isAllColumnsCheckboxVisible() {
        return getElement().getProperty("allColumnsCheckboxVisible", false);
    }

    /**
     * Sets whether to show a checkbox that lets the user show or hide all
     * columns at once. While the user searches the list, the checkbox only
     * affects the columns that match the search.
     * <p>
     * By default, the checkbox for all columns is not shown.
     *
     * @param allColumnsCheckboxVisible
     *            {@code true} to show the checkbox for all columns,
     *            {@code false} to hide it
     */
    public void setAllColumnsCheckboxVisible(
            boolean allColumnsCheckboxVisible) {
        getElement().setProperty("allColumnsCheckboxVisible",
                allColumnsCheckboxVisible);
    }

    /**
     * Gets whether the menu buttons for the options of the columns are shown.
     *
     * @return {@code true} if the column options are shown, {@code false}
     *         otherwise
     */
    public boolean isColumnOptionsVisible() {
        return getElement().getProperty("columnOptionsVisible", false);
    }

    /**
     * Sets whether to show a menu button for each listed column. The menu has
     * the options that the grid lets the user use for the column:
     * <ul>
     * <li>moving the column, when the grid
     * {@link Grid#setColumnReorderingAllowed(boolean) allows column
     * reordering}</li>
     * <li>resizing the column, when the column is
     * {@link Column#setResizable(boolean) resizable}</li>
     * <li>freezing and unfreezing the column, when the column is
     * {@link Column#setFreezable(boolean) freezable}</li>
     * </ul>
     * A column that has none of these options gets no menu button.
     * <p>
     * To react when the user uses an option, use
     * {@link Grid#addColumnReorderListener(com.vaadin.flow.component.ComponentEventListener)},
     * {@link Grid#addColumnResizeListener(com.vaadin.flow.component.ComponentEventListener)}
     * and
     * {@link Grid#addColumnFreezeListener(com.vaadin.flow.component.ComponentEventListener)}.
     * <p>
     * By default, the column options are not shown.
     *
     * @param columnOptionsVisible
     *            {@code true} to show the column options, {@code false} to hide
     *            them
     */
    public void setColumnOptionsVisible(boolean columnOptionsVisible) {
        getElement().setProperty("columnOptionsVisible", columnOptionsVisible);
    }

    /**
     * Gets the number of pixels that the grow and shrink options change the
     * width of a column by.
     *
     * @return the resize step in pixels
     */
    public int getResizeStep() {
        return getElement().getProperty(RESIZE_STEP_PROPERTY, 50);
    }

    /**
     * Sets the number of pixels that the grow and shrink options of the
     * {@link #setColumnOptionsVisible(boolean) column options} change the width
     * of a column by. The default is 50.
     *
     * @param resizeStep
     *            the resize step in pixels, greater than 0
     * @throws IllegalArgumentException
     *             if the resize step is not greater than 0
     */
    public void setResizeStep(int resizeStep) {
        if (resizeStep <= 0) {
            throw new IllegalArgumentException(
                    "The resize step should be greater than 0");
        }
        getElement().setProperty(RESIZE_STEP_PROPERTY, resizeStep);
    }

    /**
     * Adds components to the footer of the configurator, which is shown below
     * the list of columns.
     *
     * @param components
     *            the components to add to the footer, not {@code null}
     */
    public void addToFooter(Component... components) {
        Objects.requireNonNull(components, "Components should not be null");
        var componentsToAdd = Arrays.stream(components).map(component -> Objects
                .requireNonNull(component, "Component to add cannot be null"))
                .toList();
        componentsToAdd.forEach(
                component -> SlotUtils.addToSlot(this, FOOTER_SLOT, component));
    }

    /**
     * Gets the components in the footer of the configurator.
     *
     * @return the components in the footer, not {@code null}
     */
    public Component[] getFooterComponents() {
        return SlotUtils.getElementsInSlot(this, FOOTER_SLOT)
                .map(Element::getComponent).map(Optional::orElseThrow)
                .toArray(Component[]::new);
    }

    /**
     * Moves the keyboard focus to the checkbox of the first listed column that
     * the user can show and hide. Use it, for example, when the popover or the
     * dialog that holds the configurator opens.
     */
    public void focus() {
        getElement().callJsFunction("focus");
    }

    /**
     * Gets the internationalization object previously set for this component.
     * <p>
     * NOTE: Updating the instance that is returned from this method will not
     * update the component if not set again using
     * {@link #setI18n(GridColumnConfiguratorI18n)}
     *
     * @return the i18n object or {@code null} if no i18n object has been set
     */
    public GridColumnConfiguratorI18n getI18n() {
        return i18n;
    }

    /**
     * Sets the internationalization object for this component.
     *
     * @param i18n
     *            the i18n object, not {@code null}
     */
    public void setI18n(GridColumnConfiguratorI18n i18n) {
        this.i18n = Objects.requireNonNull(i18n,
                "The i18n object should not be null");
        getElement().setPropertyJson("i18n", JacksonUtils.beanToJson(i18n));
    }

    private void onItemsVisibilityChange(DomEvent event) {
        var keys = event.getEventData().get(EVENT_KEYS);
        var hidden = event.getEventData().get(EVENT_HIDDEN);
        if (grid != null && keys != null && keys.isArray() && hidden != null
                && hidden.isBoolean()) {
            var columnIds = new ArrayList<String>();
            keys.forEach(key -> {
                if (key.isString()) {
                    columnIds.add(key.asString());
                }
            });
            grid.setColumnsVisibleFromClient(columnIds, !hidden.booleanValue());
        }
        itemsUpdate.schedule();
    }

    private void updateTarget() {
        var target = grid != null && grid.isAttached() ? grid.getElement()
                : null;
        getElement().executeJs(GridColumnConfiguratorJs.class)
                .setTarget(target);
    }

    private void updateItems() {
        var items = JacksonUtils.createArrayNode();
        if (grid != null) {
            items.addAll(createItems(
                    grid.getChildren().filter(AbstractColumn.class::isInstance)
                            .<AbstractColumn<?>> map(AbstractColumn.class::cast)
                            .toList(),
                    0, grid.getColumns()));
        }
        getElement().setPropertyJson(ITEMS_PROPERTY, items);
    }

    private List<ObjectNode> createItems(List<AbstractColumn<?>> columns,
            int level, List<?> columnOrder) {
        return columns.stream()
                .sorted(Comparator.comparingInt(
                        column -> getOrderIndex(column, columnOrder)))
                .flatMap(column -> createItems(column, level, columnOrder)
                        .stream())
                .toList();
    }

    private List<ObjectNode> createItems(AbstractColumn<?> column, int level,
            List<?> columnOrder) {
        if (column instanceof Column<?> leafColumn) {
            var name = getName(leafColumn);
            if (name.isEmpty()) {
                return List.of();
            }
            var item = JacksonUtils.createObjectNode();
            item.put("key", leafColumn.getInternalId());
            item.put("name", name);
            item.put("hidden", !leafColumn.isVisible());
            item.put("hidingDisabled", !leafColumn.isUserHideable());
            return List.of(item);
        }

        var group = (ColumnGroup) column;
        var children = createItems(group.getChildColumns(), level + 1,
                columnOrder);
        var leafColumns = group.getBottomChildColumns();
        // A group around a single column only holds a header cell of that
        // column
        var name = leafColumns.size() > 1 ? getHeaderName(group) : "";
        if (name.isEmpty() || children.isEmpty()) {
            return children;
        }
        var item = JacksonUtils.createObjectNode();
        item.put("key",
                "group-" + level + "-" + leafColumns.get(0).getInternalId());
        item.put("name", name);
        item.set("children", JacksonUtils.createArrayNode().addAll(children));
        return List.of(item);
    }

    private String getName(Column<?> column) {
        if (column.getLabel() != null && !column.getLabel().isBlank()) {
            return column.getLabel();
        }

        // The column itself, and the groups that hold its other header cells
        var headerColumns = new ArrayList<AbstractColumn<?>>();
        AbstractColumn<?> current = column;
        while (current != null) {
            headerColumns.add(current);
            current = current.getParent()
                    .filter(parent -> parent instanceof ColumnGroup group
                            && group.getBottomChildColumns().size() == 1)
                    .map(ColumnGroup.class::cast).orElse(null);
        }

        var defaultHeaderRow = grid.getDefaultHeaderRow();
        if (defaultHeaderRow != null) {
            var defaultHeaderName = defaultHeaderRow.getCells().stream()
                    .map(cell -> cell.getColumn())
                    .filter(headerColumns::contains)
                    .map(GridColumnConfigurator::getHeaderName).findFirst()
                    .orElse("");
            if (!defaultHeaderName.isEmpty()) {
                return defaultHeaderName;
            }
        }
        return headerColumns.stream().map(GridColumnConfigurator::getHeaderName)
                .filter(name -> !name.isEmpty()).findFirst().orElse("");
    }

    private static String getHeaderName(AbstractColumn<?> column) {
        if (column.getHeaderText() != null) {
            return column.getHeaderText().trim();
        }
        if (column.getHeaderComponent() != null) {
            return column.getHeaderComponent().getElement().getTextRecursively()
                    .trim();
        }
        return "";
    }

    private static int getOrderIndex(AbstractColumn<?> column,
            List<?> columnOrder) {
        var leafColumns = column instanceof Column<?> leafColumn
                ? List.of(leafColumn)
                : column.getBottomChildColumns();
        return leafColumns.stream().mapToInt(columnOrder::indexOf)
                .filter(index -> index >= 0).min().orElse(Integer.MAX_VALUE);
    }
}
