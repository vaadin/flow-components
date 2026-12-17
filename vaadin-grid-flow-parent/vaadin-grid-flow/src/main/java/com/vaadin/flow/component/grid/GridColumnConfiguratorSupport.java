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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.slf4j.LoggerFactory;

import com.vaadin.flow.component.grid.Grid.Column;
import com.vaadin.flow.component.shared.internal.BeforeClientResponseAction;
import com.vaadin.flow.dom.DomEvent;
import com.vaadin.flow.dom.DomListenerRegistration;
import com.vaadin.flow.internal.JacksonUtils;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * The server side of the protocol between a {@link Grid} and the column
 * configurators that target it.
 * <p>
 * Column configurators announce themselves with {@link #addConfigurator()} when
 * they are attached and {@link #removeConfigurator()} when they are detached.
 * While at least one configurator targets the grid, the grid writes the list of
 * its columns to its own element property {@value #ITEMS_PROPERTY}, and accepts
 * the {@value #VISIBILITY_CHANGE_EVENT} event in which the browser reports the
 * columns that the user showed or hid. The list is written again with a new
 * revision after every change, so that the browser also gets it when the
 * resulting state is the state that it shows already, for example when a
 * listener reverts a change of the user.
 * <p>
 * Each event has an {@code id}, a number that the browser makes higher for each
 * event of the grid element. The list holds the id of the last event that it
 * includes, so that the browser keeps showing the changes of later events until
 * a list includes them. The id starts again from 0 when the grid is attached,
 * since Flow then creates a new grid element.
 * <p>
 * The list is an object with a {@code revision} number, the
 * {@code lastChangeId}, which is the id of the last event that the list
 * includes or 0 when there is none, and the {@code items} in the order in which
 * the grid shows the columns. A column item has a {@code key}, which is the
 * internal id of the column, a {@code name}, and the {@code hidden} and
 * {@code hidingDisabled} flags. A column group item has a {@code key}, which is
 * unique among the items, a {@code name}, and the {@code children} items. A
 * column group with no columns is left out, and a column group with one child
 * is merged into that child.
 * <p>
 * For internal use only. May be renamed or removed in a future release.
 */
class GridColumnConfiguratorSupport implements Serializable {

    /**
     * The grid element property that the column list is written to.
     */
    static final String ITEMS_PROPERTY = "_columnConfiguratorItems";

    /**
     * The event that the browser fires on the grid element when the user shows
     * or hides columns in a column configurator.
     */
    static final String VISIBILITY_CHANGE_EVENT = "column-configurator-visibility-change";

    /**
     * The event data with the changes, an array of {@code {key, hidden}}
     * objects.
     */
    static final String CHANGES_EVENT_DATA = "event.detail.changes";

    /**
     * The event data with the id of the event, a number that is higher for each
     * event of the grid element.
     */
    static final String ID_EVENT_DATA = "event.detail.id";

    private final Grid<?> grid;
    private final BeforeClientResponseAction itemsUpdate;
    private DomListenerRegistration visibilityChangeRegistration;
    private int revision;
    private long lastChangeId;
    private int configuratorCount;
    private boolean unnamedItemListed;

    /**
     * Creates the protocol support for the given grid.
     *
     * @param grid
     *            the grid, not {@code null}
     */
    GridColumnConfiguratorSupport(Grid<?> grid) {
        this.grid = Objects.requireNonNull(grid);
        itemsUpdate = new BeforeClientResponseAction(grid, this::updateItems);
        // Flow creates a new element for the grid on each attach, which
        // numbers its events from the start
        grid.addAttachListener(event -> {
            lastChangeId = 0;
            scheduleUpdate();
        });
    }

    /**
     * Schedules writing the column list before the next client response, if a
     * column configurator targets the grid. Call this after anything that the
     * list depends on has changed.
     */
    void scheduleUpdate() {
        if (isActive()) {
            itemsUpdate.schedule();
        }
    }

    private boolean isActive() {
        return visibilityChangeRegistration != null;
    }

    /**
     * Called when a column configurator that targets the grid is attached. The
     * first one makes the grid send its column list and accept visibility
     * changes from the browser.
     */
    void addConfigurator() {
        configuratorCount++;
        if (configuratorCount == 1) {
            visibilityChangeRegistration = grid.getElement()
                    .addEventListener(VISIBILITY_CHANGE_EVENT,
                            this::onVisibilityChange)
                    .addEventDataPath(CHANGES_EVENT_DATA)
                    .addEventDataPath(ID_EVENT_DATA);
            scheduleUpdate();
        }
    }

    /**
     * Called when a column configurator that targets the grid is detached, or
     * stops targeting the grid while it is attached. After the last one, the
     * grid stops sending its column list and ignores visibility changes from
     * the browser.
     *
     * @throws IllegalStateException
     *             if no configurator was added
     */
    void removeConfigurator() {
        if (configuratorCount == 0) {
            throw new IllegalStateException(
                    "No column configurator was added to the grid");
        }
        configuratorCount--;
        if (configuratorCount == 0) {
            visibilityChangeRegistration.remove();
            visibilityChangeRegistration = null;
            itemsUpdate.cancel();
            grid.getElement().removeProperty(ITEMS_PROPERTY);
        }
    }

    private void onVisibilityChange(DomEvent event) {
        // Send the list again even if nothing changes, so that the browser
        // drops the change that it shows
        scheduleUpdate();
        JsonNode id = event.getEventData().get(ID_EVENT_DATA);
        if (id != null && id.isNumber() && id.canConvertToExactIntegral()
                && id.canConvertToLong()) {
            lastChangeId = Math.max(lastChangeId, id.longValue());
        }
        grid.setColumnsVisibleFromClient(
                parseChanges(event.getEventData().get(CHANGES_EVENT_DATA)));
    }

    /**
     * Returns the requested visibility by column id. Entries that are not an
     * object with a string {@code key} and a boolean {@code hidden} are
     * ignored, since the data comes from the browser.
     */
    private static Map<String, Boolean> parseChanges(JsonNode changes) {
        Map<String, Boolean> visibleByColumnId = new LinkedHashMap<>();
        if (changes != null && changes.isArray()) {
            changes.forEach(change -> {
                JsonNode key = change.get("key");
                JsonNode hidden = change.get("hidden");
                if (key != null && key.isString() && hidden != null
                        && hidden.isBoolean()) {
                    visibleByColumnId.put(key.asString(),
                            !hidden.booleanValue());
                }
            });
        }
        return visibleByColumnId;
    }

    private void updateItems() {
        if (!isActive()) {
            return;
        }
        List<Item> items = createItems(getTopLevelColumns());
        warnIfUnnamed(items);
        revision++;
        ObjectNode list = JacksonUtils.createObjectNode();
        list.put("revision", revision);
        list.put("lastChangeId", lastChangeId);
        list.set("items", toJson(items));
        grid.getElement().setPropertyJson(ITEMS_PROPERTY, list);
    }

    private List<AbstractColumn<?>> getTopLevelColumns() {
        return grid.getChildren().filter(AbstractColumn.class::isInstance)
                .<AbstractColumn<?>> map(AbstractColumn.class::cast).toList();
    }

    private List<Item> createItems(List<AbstractColumn<?>> siblings) {
        List<Item> items = new ArrayList<>();
        siblings.forEach(column -> {
            Item item = createItem(column);
            if (item != null) {
                items.add(item);
            }
        });
        return items;
    }

    private Item createItem(AbstractColumn<?> column) {
        if (column instanceof Column<?> leaf) {
            return new Item(leaf.getInternalId(), List.of(leaf), leaf,
                    List.of());
        }
        List<Item> children = createItems(
                ((ColumnGroup) column).getChildColumns());
        if (children.isEmpty()) {
            return null;
        }
        if (children.size() == 1) {
            // Merge the group into its only child
            Item child = children.get(0);
            List<AbstractColumn<?>> columns = new ArrayList<>();
            columns.add(column);
            columns.addAll(child.columns());
            return new Item(child.key(), columns, child.leaf(),
                    child.children());
        }
        return new Item(createGroupKey(children), List.of(column), null,
                children);
    }

    /**
     * Creates a key for a group item that stays the same when the columns are
     * reordered. Two groups with several children either have no column in
     * common, or one holds all columns of the other and more.
     */
    private static String createGroupKey(List<Item> children) {
        List<String> columnIds = children.stream()
                .flatMap(child -> child.getLeafIds().stream()).toList();
        String firstId = columnIds.stream().sorted().findFirst().orElseThrow();
        return "group-" + firstId + "-" + columnIds.size();
    }

    private void warnIfUnnamed(List<Item> items) {
        boolean unnamed = items.stream().anyMatch(Item::hasUnnamed);
        if (unnamed && !unnamedItemListed) {
            LoggerFactory.getLogger(GridColumnConfiguratorSupport.class).warn(
                    "A column configurator lists a column or column group of a"
                            + " grid that has no name. Set the label of the"
                            + " column with Column.setLabel(String), or of the"
                            + " column group with HeaderCell.setLabel(String),"
                            + " to name it.");
        }
        unnamedItemListed = unnamed;
    }

    private static ArrayNode toJson(List<Item> items) {
        ArrayNode array = JacksonUtils.createArrayNode();
        items.forEach(item -> array.add(item.toJson()));
        return array;
    }

    /**
     * An item of the column list.
     *
     * @param key
     *            the key of the item
     * @param columns
     *            the columns and column groups that the item stands for, from
     *            the outermost to the innermost, which the name is taken from
     * @param leaf
     *            the column for a column item, {@code null} for a group item
     * @param children
     *            the child items of a group item, empty for a column item
     */
    private record Item(String key, List<AbstractColumn<?>> columns,
            Column<?> leaf, List<Item> children) implements Serializable {

        /**
         * Gets the name: the label closest to the innermost column, or else the
         * header text closest to it, or else an empty string. Text inside a
         * header component is not used.
         */
        String getName() {
            List<AbstractColumn<?>> closestFirst = columns.reversed();
            return closestFirst.stream().map(AbstractColumn::getLabel)
                    .filter(Item::isNotEmpty).findFirst()
                    .or(() -> closestFirst.stream()
                            .map(AbstractColumn::getHeaderText)
                            .filter(Item::isNotEmpty).findFirst())
                    .orElse("");
        }

        boolean hasUnnamed() {
            return getName().isEmpty()
                    || children.stream().anyMatch(Item::hasUnnamed);
        }

        List<String> getLeafIds() {
            return leaf != null ? List.of(key)
                    : children.stream()
                            .flatMap(child -> child.getLeafIds().stream())
                            .toList();
        }

        ObjectNode toJson() {
            ObjectNode json = JacksonUtils.createObjectNode();
            json.put("key", key);
            json.put("name", getName());
            if (leaf != null) {
                json.put("hidden", !leaf.isVisible());
                json.put("hidingDisabled", !leaf.isUserHideable());
            } else {
                json.set("children",
                        GridColumnConfiguratorSupport.toJson(children));
            }
            return json;
        }

        private static boolean isNotEmpty(String text) {
            return text != null && !text.isEmpty();
        }
    }
}
