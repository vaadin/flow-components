/**
 * Copyright 2000-2026 Vaadin Ltd.
 *
 * This program is available under Vaadin Commercial License and Service Terms.
 *
 * See {@literal <https://vaadin.com/commercial-license-and-service-terms>} for the full
 * license.
 */
package com.vaadin.addon.spreadsheet.client;

import com.google.gwt.core.client.Scheduler;
import com.google.gwt.core.client.Scheduler.RepeatingCommand;
import com.google.gwt.dom.client.Element;
import com.google.gwt.dom.client.NativeEvent;
import com.google.gwt.dom.client.Style.Position;
import com.google.gwt.dom.client.Style.Unit;
import com.google.gwt.event.shared.HandlerRegistration;
import com.google.gwt.user.client.Event;
import com.google.gwt.user.client.Event.NativePreviewEvent;
import com.google.gwt.user.client.Event.NativePreviewHandler;
import com.google.gwt.user.client.ui.TextArea;

/**
 * TextArea that handles cut, copy and paste events inside the spreadsheet.
 * <p>
 * It works by intercepting the keyboard shortcuts for cut, copy and paste and
 * moving focus to a hidden textfield. In the textfield we can listen to oncopy
 * and oncut events, and put our string into the HTML clipboard instead of the
 * normal one.
 *
 */
public class CopyPasteTextBox extends TextArea implements NativePreviewHandler {

    /**
     * Handler interface for dealing with the data that is transferred in copy,
     * cut and paste operations.
     *
     * @author Thomas Mattsson / Vaadin Ltd.
     */
    public interface CopyPasteHandler {

        /**
         * Called when user has performed a copy operation.
         */
        public void onCut();

        /**
         * Called when user has performed a copy operation.
         */
        public void onCopy();

        /**
         * Called when the user has performed a paste operation.
         *
         * @param text
         *            the pasted text
         */
        public void onPaste(String text);

        /**
         * Called when the user has performed a paste operation.
         *
         * @param text
         *            the pasted text
         * @param internalCopy
         *            whether the text was copied from a spreadsheet
         */
        public default void onPaste(String text, boolean internalCopy) {
            onPaste(text);
        }

        /**
         * @return Textual representation to be put on the systems text
         *         clipboard.
         */
        public String getClipboardText();

    }

    /**
     * Clipboard data type that marks text copied from a spreadsheet. The
     * browser removes it when another application replaces the clipboard.
     */
    private static final String INTERNAL_CLIPBOARD_TYPE = "application/x-vaadin-spreadsheet";

    private SheetWidget widget;
    private CopyPasteHandler handler;
    private HandlerRegistration nativePreviewHandlerRegistration;
    private boolean internalPaste;

    public CopyPasteTextBox(SheetWidget widget, CopyPasteHandler handler) {

        this.widget = widget;
        this.handler = handler;

        getElement().getStyle().setPosition(Position.ABSOLUTE);
        getElement().getStyle().setZIndex(1);
        getElement().getStyle().setLeft(-1000, Unit.PX);

        // gets round browser security (field must be 'visible' when copying)
        getElement().getStyle().setOpacity(0);

        addClipboardListeners(getElement());
    }

    private native void addClipboardListeners(Element element)
    /*-{
        var self = this;
        var type = @com.vaadin.addon.spreadsheet.client.CopyPasteTextBox::INTERNAL_CLIPBOARD_TYPE;
        var onCopy = function(e) {
            if (!e.clipboardData) {
                return;
            }
            var text = element.value;
            e.clipboardData.setData('text/plain', text);
            e.clipboardData.setData(type, text);
            e.preventDefault();
        };
        element.addEventListener('copy', onCopy);
        element.addEventListener('cut', onCopy);
        element.addEventListener('paste', function(e) {
            if (!e.clipboardData) {
                return;
            }
            var text = e.clipboardData.getData('text/plain');
            var marker = e.clipboardData.getData(type);
            self.@com.vaadin.addon.spreadsheet.client.CopyPasteTextBox::internalPaste = !!marker && marker === text;
        });
    }-*/;

    /**
     * Register this instance to listen to all native events
     */
    public void registerHandler() {
        if (nativePreviewHandlerRegistration == null) {
            nativePreviewHandlerRegistration = Event
                    .addNativePreviewHandler(this);
        }
    }

    @Override
    public void onPreviewNativeEvent(NativePreviewEvent event) {
        final NativeEvent nativeEvent = event.getNativeEvent();
        switch (Event.getTypeInt(nativeEvent.getType())) {
        case Event.ONKEYDOWN:
            onKeyDown(nativeEvent);
            break;

        default:
            break;
        }
    }

    private void onKeyDown(final NativeEvent event) {
        boolean metaOrCtrlPressed = (!widget.isMac() && event.getCtrlKey())
                || event.getMetaKey();
        Element target = SheetWidget.getEventTarget(event);
        boolean sheetFocused = widget.isSheetElement(target);
        if (!metaOrCtrlPressed || !sheetFocused) {
            return;
        }

        // copy
        if (event.getKeyCode() == 67 || event.getKeyCode() == 88) { // C or X

            // before copy goes through, move the focus and selection to this
            // field
            setFocus(true);
            this.setValue(handler.getClipboardText());
            selectAll();

            // also, we need to move the field into the visible area of the
            // browser
            getElement().getStyle().setLeft(100, Unit.PX);

            Scheduler.get().scheduleFixedDelay(new RepeatingCommand() {
                @Override
                public boolean execute() {

                    // after copy, move focus back
                    widget.focusSheet();

                    // hide element
                    getElement().getStyle().setLeft(-1000, Unit.PX);

                    if (event.getKeyCode() == 67) {
                        handler.onCopy();
                    } else if (event.getKeyCode() == 88) {
                        handler.onCut();
                    }
                    return false;
                }
            }, 100);

            // browser copy happens here
        }

        // paste
        if (event.getKeyCode() == 86) {// V
            setText("");
            internalPaste = false;
            setFocus(true);

            Scheduler.get().scheduleFixedDelay(new RepeatingCommand() {
                @Override
                public boolean execute() {

                    // get pasted data
                    String data = getValue();
                    handler.onPaste(data, internalPaste);

                    // .. and move focus back
                    widget.focusSheet();

                    return false;
                }
            }, 100);

            // paste happens here
        }
    }

    /**
     * Removes the registration of the handler responsible for native events
     */
    public void onDestroy() {
        if (nativePreviewHandlerRegistration != null) {
            nativePreviewHandlerRegistration.removeHandler();
            nativePreviewHandlerRegistration = null;
        }
    }
}
