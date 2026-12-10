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
package com.vaadin.flow.component.menubar.tests;

import com.vaadin.flow.component.contextmenu.MenuItem;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.component.menubar.MenuBar;
import com.vaadin.flow.router.Route;

@Route("repro-6867")
public class Repro6867View extends Div {

    public Repro6867View() {
        // Failing case: detach, remove class name, reattach in one round trip
        Div failingHolder = new Div();
        failingHolder.setId("failing-holder");
        MenuBar failing = new MenuBar();
        failing.setId("failing");
        MenuItem failingItem = failing.addItem("Sample");
        failingHolder.add(failing);

        NativeButton execute = new NativeButton(
                "Execute (detach, remove class, attach)", e -> {
                    failingHolder.remove(failing);
                    failingItem.removeClassName("foobar");
                    failingHolder.add(failing);
                });
        execute.setId("execute");

        NativeButton executeAdd = new NativeButton(
                "Execute (detach, add class, attach)", e -> {
                    failingHolder.remove(failing);
                    failingItem.addClassName("foobar");
                    failingHolder.add(failing);
                });
        executeAdd.setId("execute-add");

        NativeButton executeNoop = new NativeButton(
                "Execute (detach, attach, no class change)", e -> {
                    failingHolder.remove(failing);
                    failingHolder.add(failing);
                });
        executeNoop.setId("execute-noop");

        NativeButton removeOnly = new NativeButton(
                "Remove class only (no detach)",
                e -> failingItem.removeClassName("foobar"));
        removeOnly.setId("remove-only");

        NativeButton attachThenRemove = new NativeButton(
                "Execute (detach, attach, remove class)", e -> {
                    failingHolder.remove(failing);
                    failingHolder.add(failing);
                    failingItem.removeClassName("foobar");
                });
        attachThenRemove.setId("attach-then-remove");

        add(execute, executeAdd, executeNoop, removeOnly, attachThenRemove,
                failingHolder);
    }
}
