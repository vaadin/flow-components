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
package com.vaadin.flow.component.contextmenu;

import java.io.Serializable;
import java.util.stream.Stream;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.shared.internal.BeforeClientResponseAction;
import com.vaadin.flow.dom.Element;
import com.vaadin.flow.function.SerializableBiConsumer;

/**
 * A class which is utilized internally by components such as context menu and
 * menu bar. It transform the components added to the menus and their sub menus
 * to the hierarchical items array of the web component.
 *
 * @param <I>
 *            the menu item type
 * @since 2.1
 */
public class MenuItemsArrayGenerator<I extends MenuItemBase<?, I, ?>>
        implements Serializable {

    private Component menu;

    private final SerializableBiConsumer<String, Integer> itemsSender;
    private final BeforeClientResponseAction itemsUpdate;
    private final Element container;

    public MenuItemsArrayGenerator(Component menu) {
        this(menu, (appId, nodeId) -> menu.getElement()
                .callJsFunction("$connector.generateItems", appId, nodeId));
    }

    MenuItemsArrayGenerator(Component menu,
            SerializableBiConsumer<String, Integer> itemsSender) {
        this.menu = menu;
        this.itemsSender = itemsSender;
        itemsUpdate = new BeforeClientResponseAction(menu, this::updateItems);
        container = new Element("div");
        getElement().appendVirtualChild(container);

        menu.getUI().ifPresent(this::addContextMenuDependencies);
        menu.addAttachListener(e -> addContextMenuDependencies(e.getUI()));
    }

    /**
     * Rebuilds the client-side items array with the current components in the
     * menu and its sub menus.
     */
    public void generate() {
        itemsUpdate.schedule();
    }

    private void updateItems() {
        container.removeAllChildren();
        getItems().forEach(this::resetContainers);

        int containerNodeId = createNewContainer(menu.getChildren());
        // The action only runs while the menu is attached
        String appId = menu.getUIOrThrow().getInternals().getAppId();
        itemsSender.accept(appId, containerNodeId);
    }

    private void resetContainers(MenuItemBase<?, I, ?> menuItem) {
        if (!menuItem.isParentItem()) {
            menuItem.getElement().removeProperty("_containerNodeId");
            return;
        }
        SubMenuBase<?, I, ?> subMenu = menuItem.getSubMenu();

        int containerNodeId = createNewContainer(subMenu.getChildren());
        menuItem.getElement().setProperty("_containerNodeId", containerNodeId);

        subMenu.getItems().stream().forEach(this::resetContainers);
    }

    private int createNewContainer(Stream<Component> components) {
        Element subContainer = new Element("div");
        container.appendChild(subContainer);

        components
                .forEach(child -> subContainer.appendChild(child.getElement()));
        return subContainer.getNode().getId();
    }

    private Stream<MenuItemBase> getItems() {
        return menu.getChildren().filter(MenuItemBase.class::isInstance)
                .map(MenuItemBase.class::cast);
    }

    private Element getElement() {
        return menu.getElement();
    }

    private void addContextMenuDependencies(UI ui) {
        ui.getInternals().addComponentDependencies(ContextMenu.class);
    }
}
