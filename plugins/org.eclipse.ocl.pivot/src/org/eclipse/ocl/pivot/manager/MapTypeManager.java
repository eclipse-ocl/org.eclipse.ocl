/*******************************************************************************
 * Copyright (c) 2011, 2018 Willink Transformations and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v2.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/epl-v20.html
 *
 * Contributors:
 *     E.D.Willink - initial API and implementation
 *******************************************************************************/
package org.eclipse.ocl.pivot.manager;

import org.eclipse.jdt.annotation.NonNull;
import org.eclipse.jdt.annotation.Nullable;
import org.eclipse.ocl.pivot.EntryType;
import org.eclipse.ocl.pivot.MapType;
import org.eclipse.ocl.pivot.values.MapTypeArguments;
import org.eclipse.ocl.pivot.values.TemplateArguments;

/**
 * MapTypeManager encapsulates the knowledge about known map type creation and access.
 *
 * @since 7.0
 */
public interface MapTypeManager
{
	@Nullable MapType basicGetMapOfEntryType(@NonNull EntryType entryType);

	/**
	 * Return the map type characterized by the typeArguments if it exists else null.
	 */
	@Nullable MapType basicGetMapType(@NonNull MapTypeArguments typeArguments);

	boolean conformsToMapType(@NonNull MapType leftType, @Nullable TemplateArguments leftTemplateArguments,
			@NonNull MapType rightType, @Nullable TemplateArguments rightTemplateArguments, boolean enforceNullity);

	void dispose();

	@NonNull MapType getCommonMapType(@NonNull MapType leftMapType, @Nullable TemplateArguments leftTemplateArguments,
			@NonNull MapType rightMapType, @Nullable TemplateArguments rightTemplateArguments);

	/**
	 * Return, and if necessary create, the map entry type characterized by the entryType.
	 */
	@NonNull MapType getMapOfEntryType(@NonNull EntryType entryType);

	/**
	 * Return, and if necessary create, the map type characterized by the typeArguments.
	 */
	@NonNull MapType getMapType(@NonNull MapTypeArguments typeArguments);

	boolean isEqualToMapType(@NonNull MapType leftMapType, @NonNull MapType rightMapType);

	/**
	 * Add a pre-existing MapType to the managed MapTypes.
	 */
	void load(@NonNull MapType asMapType);
}