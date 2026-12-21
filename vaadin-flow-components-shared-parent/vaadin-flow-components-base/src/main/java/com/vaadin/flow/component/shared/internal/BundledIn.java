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
 * with the given React components package.
 * <p>
 * A React application installs the web components through the React components
 * packages instead of one by one. The versions file a module ships declares
 * each React components package its classes are bundled in, for the React mode.
 * It lists the {@code @vaadin/*} packages of those classes as its exclusions,
 * so a React application does not install them itself. A module whose classes
 * are not bundled in a React components package does not make a React
 * application install it.
 * <p>
 * Only the {@code @vaadin/*} packages of the class, declared with
 * {@link NpmPackage}, are bundled. Other packages, such as {@code date-fns},
 * are installed as they are.
 * <p>
 * Add it to every class that declares the {@link NpmPackage} of a web
 * component. Leave it out only for packages no React components package brings,
 * such as a theme. The build stops on a class that declares another
 * {@code @vaadin/*} package without it.
 * <p>
 * The annotation is read from the sources when the versions file is generated,
 * one source file at a time. It covers every {@code @vaadin/*} package declared
 * in the same source file, also by nested classes. All annotations in a source
 * file must name the same React components package. The annotation is not kept
 * in the class files.
 * <p>
 * For internal use only. May be renamed or removed in a future release.
 */
@Retention(RetentionPolicy.SOURCE)
@Target(ElementType.TYPE)
public @interface BundledIn {

    /**
     * The React components package that brings the {@code @vaadin/*} packages
     * of the annotated class.
     *
     * @return the React components package
     */
    ReactBundle value();
}
