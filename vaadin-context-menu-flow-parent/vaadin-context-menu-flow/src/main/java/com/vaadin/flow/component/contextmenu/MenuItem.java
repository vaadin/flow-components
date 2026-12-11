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

import java.util.Objects;

import com.vaadin.flow.component.ClickNotifier;
import com.vaadin.flow.component.ComponentEventListener;
import com.vaadin.flow.component.download.DownloadTarget;
import com.vaadin.flow.function.SerializableRunnable;
import com.vaadin.flow.server.streams.DownloadEvent;
import com.vaadin.flow.server.streams.DownloadHandler;

/**
 * Item component used inside {@link ContextMenu} and {@link SubMenu}. This
 * component can be created and added to a menu overlay with
 * {@link HasMenuItems#addItem(String, ComponentEventListener)} and similar
 * methods.
 *
 * @author Vaadin Ltd.
 * @since 1.0
 */
@SuppressWarnings("serial")
public class MenuItem extends MenuItemBase<ContextMenu, MenuItem, SubMenu>
        implements ClickNotifier<MenuItem> {

    private final SerializableRunnable contentReset;
    private DownloadHandler downloadHandler;
    private DownloadTarget downloadTarget = DownloadTarget.SAVE_AS_FILE;

    public MenuItem(ContextMenu contextMenu,
            SerializableRunnable contentReset) {
        super(contextMenu, contentReset);
        this.contentReset = contentReset;
    }

    @Override
    protected SubMenu createSubMenu() {
        return new SubMenu(this, contentReset);
    }

    /**
     * Sets the menu item explicitly disabled or enabled. When disabled, menu
     * items are rendered as "dimmed".
     * <p>
     * By default, disabled items are not focusable and don't react to hover. As
     * a result, they are hidden from assistive technologies, and it's not
     * possible to show a tooltip to explain why they are disabled. This can be
     * addressed by enabling the feature flag
     * {@code accessibleDisabledMenuItems}, which makes disabled items focusable
     * and hoverable, while still preventing them from being activated. To
     * enable this feature flag, add the following line to
     * {@code src/main/resources/vaadin-featureflags.properties}:
     *
     * <pre>
     * com.vaadin.experimental.accessibleDisabledMenuItems = true
     * </pre>
     * 
     * @since 25.2
     */
    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
    }

    /**
     * Gets the handler that produces the file downloaded when the item is
     * clicked.
     *
     * @return the download handler, or {@code null} if clicking the item does
     *         not start a download
     * @see #setDownloadHandler(DownloadHandler)
     * @since 25.4
     */
    public DownloadHandler getDownloadHandler() {
        return downloadHandler;
    }

    /**
     * Sets a handler that produces a file to download when the item is clicked.
     * By default the file is saved; use
     * {@link #setDownloadTarget(DownloadTarget)} to show it in a new browser
     * tab instead. The download starts in the browser as part of the click, and
     * click listeners still run as usual. Setting a new handler replaces the
     * previous one, and {@code null} stops the item from starting a download.
     * <p>
     * The handler runs only when the browser requests the file, once per click,
     * so you can create the content, file name and response headers at that
     * point. If the handler fails, the browser reports an error instead of
     * saving or showing empty content. Use the transfer callbacks of the
     * handler, for example
     * {@link com.vaadin.flow.server.streams.TransferProgressAwareHandler#whenComplete(com.vaadin.flow.function.SerializableConsumer)
     * whenComplete}, to react on the server when the transfer has finished or
     * failed.
     * <p>
     * The file is only served while the item is in its menu, visible and
     * enabled, so hiding or removing the item in a click listener makes the
     * download fail. The exception is an item with
     * {@link #setDisableOnClick(boolean) disable on click}: it disables itself
     * before the browser requests the file, so the file is also served while
     * the item is disabled by the click. Once the enabled state is set
     * explicitly, for example with {@code setEnabled(false)}, or the menu is
     * disabled, the file is no longer served while the item is disabled. To
     * serve the file regardless of the enabled state, pass
     * {@link DownloadHandler#allowDisabled() handler.allowDisabled()}.
     * <p>
     * For an item of a {@link ContextMenu}, the file is served on behalf of the
     * target of the menu, so the download only works while the menu has a
     * target that is attached. Closing the menu does not affect the download.
     * The URL of the file stays valid while the target is attached, also when
     * the menu is closed, so hide or disable the item to stop serving the file.
     * The {@link DownloadEvent#getOwningComponent() owning component} of the
     * download is the target of the menu.
     * <p>
     * For an item of a {@code MenuBar}, the file is served on behalf of the
     * item itself, so the download only works while the menu bar is attached.
     * The {@link DownloadEvent#getOwningComponent() owning component} of the
     * download is the item.
     *
     * <pre>{@code
     * MenuItem export = menu.addItem("Export");
     * export.setDownloadHandler(
     *         DownloadHandler.fromInputStream(event -> createReport()));
     * }</pre>
     *
     * @param downloadHandler
     *            the handler that produces the file, or {@code null} to not
     *            start a download on click
     * @see #setDownloadTarget(DownloadTarget)
     * @since 25.4
     */
    public void setDownloadHandler(DownloadHandler downloadHandler) {
        this.downloadHandler = downloadHandler;
        updateDownloadRegistrations();
    }

    /**
     * Gets where the browser puts the file of the
     * {@link #setDownloadHandler(DownloadHandler) download handler} when the
     * item is clicked.
     *
     * @return the download target, not {@code null}; defaults to
     *         {@link DownloadTarget#SAVE_AS_FILE}
     * @see #setDownloadTarget(DownloadTarget)
     * @since 25.4
     */
    public DownloadTarget getDownloadTarget() {
        return downloadTarget;
    }

    /**
     * Sets where the browser puts the file of the
     * {@link #setDownloadHandler(DownloadHandler) download handler} when the
     * item is clicked: saved as a file, which is the default, or shown in a new
     * browser tab. The target is kept when the handler is replaced or cleared.
     * <p>
     * With {@link DownloadTarget#NEW_TAB}, the browser shows the content when
     * it can, for example a PDF or an image, and saves it as a file otherwise.
     * Reloading the tab fails once the file is no longer served, for example
     * after the item is removed.
     * <p>
     * Built-in handlers, such as {@link DownloadHandler#forFile(java.io.File)},
     * always follow the target. A custom handler follows it when it sets the
     * file name with {@link DownloadEvent#fileName(String)}. It does not follow
     * it when it calls {@link DownloadEvent#inline(String)} or
     * {@link DownloadEvent#attachment(String)}, or sets the
     * {@code Content-Disposition} header on the response itself.
     *
     * <pre>{@code
     * MenuItem view = menu.addItem("View invoice");
     * view.setDownloadHandler(DownloadHandler.forFile(invoicePdf));
     * view.setDownloadTarget(DownloadTarget.NEW_TAB);
     * }</pre>
     *
     * @param downloadTarget
     *            where the browser puts the file, not {@code null}
     * @see DownloadTarget
     * @since 25.4
     */
    public void setDownloadTarget(DownloadTarget downloadTarget) {
        this.downloadTarget = Objects.requireNonNull(downloadTarget,
                "downloadTarget must not be null");
        updateDownloadRegistrations();
    }

    private void updateDownloadRegistrations() {
        MenuDownloadManager downloadManager = getMenuDownloadManager();
        if (downloadManager != null) {
            downloadManager.update();
        }
    }

    /**
     * Gets the manager for the download registrations of the menu that this
     * item belongs to.
     * <p>
     * For internal use only. May be renamed or removed in a future release.
     *
     * @return the manager for the download registrations, or {@code null} if
     *         the item does not belong to a menu
     * @since 25.4
     */
    protected MenuDownloadManager getMenuDownloadManager() {
        return getContextMenu() != null ? getContextMenu().getDownloadManager()
                : null;
    }
}
