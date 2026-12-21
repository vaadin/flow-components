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
package com.vaadin.flow.component.shared.internal;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import com.vaadin.flow.component.dependency.NpmPackage;

/**
 * Declares that the {@code @vaadin/*} npm packages of the annotated class come
 * with {@code @vaadin/react-components-pro}, the commercial React components,
 * rather than with {@code @vaadin/react-components}.
 * <p>
 * A React application installs the web components through the React components
 * packages instead of one by one. The versions file a module ships declares the
 * React components package its classes are bundled in, for the React mode. It
 * lists the {@code @vaadin/*} packages of those classes as its exclusions, so a
 * React application does not install them itself. A React application installs
 * {@code @vaadin/react-components-pro} only when a module with an annotated
 * class is on the classpath.
 * <p>
 * Without the annotation, the {@code @vaadin/*} packages of a class are bundled
 * in {@code @vaadin/react-components}. The theme packages are the exception, as
 * no React components package brings them. Only the {@code @vaadin/*} packages
 * declared with {@link NpmPackage} are bundled. Other packages, such as
 * {@code date-fns}, are installed as they are.
 * <p>
 * Add it to every class that declares the {@link NpmPackage} of a commercial
 * web component. The build stops when one source file of a module bundles a
 * package in {@code @vaadin/react-components-pro} and another bundles it in
 * {@code @vaadin/react-components}.
 * <p>
 * The annotation is read from the sources when the versions file is generated,
 * one source file at a time. It covers every {@code @vaadin/*} package declared
 * in the same source file, also by nested classes. It is not kept in the class
 * files.
 * <p>
 * For internal use only. May be renamed or removed in a future release.
 */
@Retention(RetentionPolicy.SOURCE)
@Target(ElementType.TYPE)
public @interface BundledInReactPro {
}
