/*******************************************************************************
 * Copyright (c) 2026 Willink Transformations and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v2.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/epl-v20.html
 *
 * Contributors:
 *   E.D.Willink - initial API and implementation
 *******************************************************************************/
package org.eclipse.ocl.pivot.internal.ecore.es2as;

import java.util.List;

import org.eclipse.emf.ecore.EModelElement;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.jdt.annotation.NonNull;
import org.eclipse.jdt.annotation.Nullable;
import org.eclipse.ocl.pivot.Element;
import org.eclipse.ocl.pivot.NamedElement;
import org.eclipse.ocl.pivot.internal.utilities.AbstractConversion;

/**
 * External2ASDeclarationSwitch abstract the disjoint Ecore2ASDeclarationSwitch and UML2ASDeclarationSwitch
 * @since 7.0
 */
public interface External2ASDeclarationSwitch
{
	void copyAnnotatedElement(@NonNull NamedElement pivotElement, @NonNull EModelElement eModelElement);

	<T extends Element, V extends EObject> void doSwitchAll(/*@NonNull*/ List<T> pivotObjects, /*@NonNull*/ List<V> eObjects, AbstractConversion.@Nullable Predicate<V> predicate);

	@NonNull AbstractExternal2AS getConverter();
}
