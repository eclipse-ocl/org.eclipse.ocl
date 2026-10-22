/*******************************************************************************
 * Copyright (c) 2014, 2020 Willink Transformations and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v2.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/epl-v20.html
 *
 * Contributors:
 *     E.D.Willink - initial API and implementation
 *******************************************************************************/
package org.eclipse.ocl.pivot.values;

import org.eclipse.jdt.annotation.NonNull;
import org.eclipse.jdt.annotation.Nullable;
import org.eclipse.ocl.pivot.EntryType;
import org.eclipse.ocl.pivot.StandardLibrary;
import org.eclipse.ocl.pivot.Type;

/**
 * MapTypeArguments aggregates the template parameter specialization of a MapType providing a single identity
 * that can be used as a key for a Map lookup.
 *
 * @since 7.0
 */
public class MapTypeArguments extends EntryTypeArguments
{
	private final @Nullable EntryType entryType;		// non-null for Map<EntryType>, null for Map<Key,Value>

	public MapTypeArguments(@NonNull StandardLibrary standardLibrary, @NonNull Type keyType, boolean keysAreNullFree, @NonNull Type valueType, boolean valuesAreNullFree, @Nullable EntryType entryType) {
		super(standardLibrary, keyType, keysAreNullFree, valueType, valuesAreNullFree, entryType);
		this.entryType = entryType;
	}

	@Override
	public boolean equals(Object o) {
		if (!super.equals(o)) {
			return false;
		}
		if (!(o instanceof MapTypeArguments)) {
			return false;
		}
		MapTypeArguments that = (MapTypeArguments)o;
		if (this.entryType != that.entryType){
			return false;
		}
		return true;
	}

	public @Nullable EntryType getEntryType() {
		return entryType;
	}

	@Override
	public String toString() {
		StringBuilder s = new StringBuilder();
		s.append('(');
		s.append(keyType);
		s.append(',');
		s.append(keysAreNullFree);
		s.append(',');
		s.append(valueType);
		s.append(',');
		s.append(valuesAreNullFree);
		s.append(',');
		s.append(entryType);
		s.append(')');
		return s.toString();
	}
}