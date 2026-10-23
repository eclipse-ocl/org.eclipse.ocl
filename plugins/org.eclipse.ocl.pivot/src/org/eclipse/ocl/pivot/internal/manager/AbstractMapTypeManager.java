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
package org.eclipse.ocl.pivot.internal.manager;

import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Map;

import org.eclipse.jdt.annotation.NonNull;
import org.eclipse.jdt.annotation.Nullable;
import org.eclipse.ocl.pivot.EntryType;
import org.eclipse.ocl.pivot.MapType;
import org.eclipse.ocl.pivot.Property;
import org.eclipse.ocl.pivot.StandardLibrary;
import org.eclipse.ocl.pivot.Type;
import org.eclipse.ocl.pivot.manager.MapTypeManager;
import org.eclipse.ocl.pivot.utilities.ClassUtil;
import org.eclipse.ocl.pivot.utilities.NameUtil;
import org.eclipse.ocl.pivot.utilities.PivotConstants;
import org.eclipse.ocl.pivot.utilities.PivotUtil;
import org.eclipse.ocl.pivot.values.MapTypeArguments;
import org.eclipse.ocl.pivot.values.TemplateArguments;

/**
 * AbstractMapTypeManager encapsulates the knowledge about known map types.
 *
 * @since 7.0
 */
public abstract class AbstractMapTypeManager implements MapTypeManager
{
	protected final @NonNull StandardLibrary standardLibrary;

	/**
	 * Map from actual types to specialization.
	 * <br>
	 * The specializations are weakly referenced so that stale specializations are garbage collected.
	 */
	// FIXME tests fail if keys are weak since GC is too aggressive across tests
	// The actual types are weak keys so that parameterizations using stale types are garbage collected.
	// No. The problem is that MapTypeParameters is not a singleton since it passes key/value types. Attempting to use
	// a SingletonScope needs to use the IdResolver to convert the TemplateParameterId to its type which seemed reluctant
	// to work, and failing to GC within the scope of this CompleteClass is not a disaster. May change once CompleteClass goes.
	//
	private @NonNull /*WeakHash*/Map<@NonNull MapTypeArguments, @NonNull WeakReference<@Nullable MapType>> mapTypes = new /*Weak*/HashMap<>();		// Keys are not singletons;

	private @Nullable Map<@NonNull MapType, @NonNull Map<org.eclipse.ocl.pivot.@NonNull Class, @NonNull MapType>> mapType2entryClass2mapEntryType = null;

	protected AbstractMapTypeManager(@NonNull StandardLibrary standardLibrary) {
		this.standardLibrary = standardLibrary;
	}

	@Override
	public @Nullable MapType basicGetMapType(@NonNull MapTypeArguments typeArguments) {
		synchronized (mapTypes) {
			WeakReference<@Nullable MapType> weakReference = mapTypes.get(typeArguments);
			if (weakReference != null) {
				MapType specializedType = weakReference.get();
				if (specializedType != null) {
					Type keyType = specializedType.getKeyType();
					Type valueType = specializedType.getValueType();
					if (isValid(keyType) && isValid(valueType)) {		// If no GC pending
						return specializedType;
					}
					weakReference.clear();
				}
				mapTypes.remove(typeArguments);
			}
			return null;
		}
	}

	/**
	 * @since 7.0
	 */
	@Override
	public boolean conformsToMapType(@NonNull MapType leftType, @Nullable TemplateArguments leftTemplateArguments,
			@NonNull MapType rightType, @Nullable TemplateArguments rightTemplateArguments, boolean enforceNullity) {
		Type leftKeyType = PivotUtil.getKeyType(leftType);
		Type rightKeyType = PivotUtil.getKeyType(rightType);
		if (enforceNullity) {
			boolean leftKeysAreNullFree =  leftType.isKeysAreNullFree();
			boolean rightKeysAreNullFree = rightType.isKeysAreNullFree();
			if (!standardLibrary.conformsTo(leftKeyType, leftKeysAreNullFree, leftTemplateArguments, rightKeyType, rightKeysAreNullFree, rightTemplateArguments)) {
				return false;
			}
		}
		else {
			if (!standardLibrary.conformsTo(leftKeyType, leftTemplateArguments, rightKeyType, rightTemplateArguments, false)) {
				return false;
			}
		}
		Type leftValueType = PivotUtil.getValueType(leftType);
		Type rightValueType = PivotUtil.getValueType(rightType);
		if (enforceNullity) {
			boolean leftValuesAreNullFree = leftType.isValuesAreNullFree();
			boolean rightValuesAreNullFree = rightType.isValuesAreNullFree();
			return standardLibrary.conformsTo(leftValueType, leftValuesAreNullFree, leftTemplateArguments, rightValueType, rightValuesAreNullFree, rightTemplateArguments);
		}
		else {
			return standardLibrary.conformsTo(leftValueType, leftTemplateArguments, rightValueType, rightTemplateArguments, false);
		}
	}

	protected @NonNull MapType createMapType(@NonNull MapTypeArguments typeArguments, @Nullable EntryType overrideEntryType) {
		Type keyType = typeArguments.getKeyType();
		Type primaryKeyType = standardLibrary.getPrimaryType(keyType);
		assert primaryKeyType == keyType;
		boolean keysAreNullFree = typeArguments.isKeysAreNullFree();
		Type valueType = typeArguments.getValueType();
		Type primaryValueType = standardLibrary.getPrimaryType(valueType);
		assert primaryValueType == valueType;
		boolean valuesAreNullFree = typeArguments.isValuesAreNullFree();
		EntryType entryType = typeArguments.getEntryType();
		Type primaryEntryType = entryType != null ? standardLibrary.getPrimaryType(entryType) : null;
		assert primaryEntryType == entryType;
		EntryType primaryOverrideEntryType = overrideEntryType != null ? (EntryType)standardLibrary.getPrimaryType(overrideEntryType) : null;
		assert primaryOverrideEntryType == overrideEntryType;
		MapType genericMapType;
		if (primaryOverrideEntryType == null) {
			// typeArguments.getEntryType() may be non-null for a new specialization
			genericMapType = standardLibrary.getMapType();
		}
		else {
			assert primaryOverrideEntryType == typeArguments.getEntryType();
		//	MapType specializedMapType = getMapType(typeArguments);
		//	assert specializedMapType.getEntryType() == null;
		//	genericMapType = PivotUtil.getGenericElement(specializedMapType);
		//	assert specializedMapType != genericMapType;
			genericMapType = standardLibrary.getMapType();
		}
		MapType mapType = PivotUtil.createMapType(genericMapType, primaryKeyType, keysAreNullFree, primaryValueType, valuesAreNullFree, primaryOverrideEntryType);
		standardLibrary.resolveSuperClasses(mapType, genericMapType);
		standardLibrary.addOrphanClass(mapType);
		return mapType;
	}

	@Override
	public void dispose() {
		mapTypes.clear();
	}

	/**
	 * @since 7.0
	 */
	@Override
	public @NonNull MapType getCommonMapType(@NonNull MapType leftMapType, @Nullable TemplateArguments leftTemplateArguments,
				@NonNull MapType rightMapType, @Nullable TemplateArguments rightTemplateArguments) {
		Type leftKeyType = PivotUtil.getKeyType(leftMapType);
		Type rightKeyType = PivotUtil.getKeyType(rightMapType);
		Type commonKeyType = standardLibrary.getCommonType(leftKeyType, leftTemplateArguments, rightKeyType, rightTemplateArguments);
		Type leftValueType = PivotUtil.getValueType(leftMapType);
		Type rightValueType = PivotUtil.getValueType(rightMapType);
		Type commonValueType = standardLibrary.getCommonType(leftValueType, leftTemplateArguments, rightValueType, rightTemplateArguments);
		boolean leftKeysAreNullFree = leftMapType.isKeysAreNullFree();
		boolean rightKeysAreNullFree = rightMapType.isKeysAreNullFree();
		boolean commonKeysAreNullFree = standardLibrary.getCommonIsRequired(leftKeysAreNullFree, rightKeysAreNullFree);
		boolean leftValuesAreNullFree = leftMapType.isValuesAreNullFree();
		boolean rightValuesAreNullFree = rightMapType.isValuesAreNullFree();
		boolean commonValuesAreNullFree = standardLibrary.getCommonIsRequired(leftValuesAreNullFree, rightValuesAreNullFree);
		if ((commonKeyType == leftKeyType) && (commonValueType == leftValueType) && (commonKeysAreNullFree == leftKeysAreNullFree) && (commonValuesAreNullFree == leftValuesAreNullFree)) {
			return leftMapType;
		}
		if ((commonKeyType == rightKeyType) && (commonValueType == rightValueType) && (commonKeysAreNullFree == rightKeysAreNullFree) && (commonValuesAreNullFree == rightValuesAreNullFree)) {
			return rightMapType;
		}
		MapTypeArguments typeArguments = standardLibrary.createMapTypeArguments(commonKeyType, commonKeysAreNullFree, commonValueType, commonValuesAreNullFree, null);
		return getMapType(typeArguments);
	}

	@Override
	public @NonNull MapType getMapType(@NonNull EntryType entryType) {
		assert !entryType.eIsProxy();
		Iterable<@NonNull Property> ownedProperties = PivotUtil.getOwnedProperties(entryType);
		Property keyProperty = ClassUtil.requireNonNull(NameUtil.getNameable(ownedProperties, PivotConstants.ENTRY_KEY_NAME));
		Property valueProperty = ClassUtil.requireNonNull(NameUtil.getNameable(ownedProperties, PivotConstants.ENTRY_VALUE_NAME));
		Type keyType = PivotUtil.getType(keyProperty);
		boolean keysAreNullFree = keyProperty.isIsRequired();
		Type valueType = PivotUtil.getType(valueProperty);
		boolean valuesAreNullFree = valueProperty.isIsRequired();
		MapTypeArguments typeArguments = standardLibrary.createMapTypeArguments(keyType, keysAreNullFree, valueType, valuesAreNullFree, entryType);
		synchronized (mapTypes) {
			MapType mapType = getMapType(typeArguments);
			Map<@NonNull MapType, @NonNull Map<org.eclipse.ocl.pivot.@NonNull Class, @NonNull MapType>> mapType2entryClass2mapEntryType2 = mapType2entryClass2mapEntryType;
			if (mapType2entryClass2mapEntryType2 == null) {
				mapType2entryClass2mapEntryType = mapType2entryClass2mapEntryType2 = new HashMap<>();
			}
			Map<org.eclipse.ocl.pivot.@NonNull Class, @NonNull MapType> entryClass2mapEntryType = mapType2entryClass2mapEntryType2.get(mapType);
			if (entryClass2mapEntryType == null) {
				entryClass2mapEntryType = new HashMap<>();
				mapType2entryClass2mapEntryType2.put(mapType, entryClass2mapEntryType);
			}
			MapType mapEntryType = entryClass2mapEntryType.get(entryType);
			if (mapEntryType == null) {
				mapEntryType = createMapType(typeArguments, typeArguments.getEntryType());
				entryClass2mapEntryType.put(entryType, mapEntryType);
			}
			return mapEntryType;
		}
	}

	@Override
	public @NonNull MapType getMapType(@NonNull MapTypeArguments typeArguments) {
		synchronized (mapTypes) {
			WeakReference<@Nullable MapType> weakReference = mapTypes.get(typeArguments);
			if (weakReference != null) {
				MapType specializedType = weakReference.get();
				if (specializedType != null) {
					Type keyType = specializedType.getKeyType();
					Type valueType = specializedType.getValueType();
					if (isValid(keyType) && isValid(valueType)) {		// If no GC pending
						return specializedType;
					}
					weakReference.clear();
				}
				mapTypes.remove(typeArguments);
			}
			MapType specializedType = createMapType(typeArguments, null);
			mapTypes.put(typeArguments, new WeakReference<@Nullable MapType>(specializedType));
			return specializedType;
		}
	}

	@Override
	public boolean isEqualToMapType(@NonNull MapType leftMapType, @NonNull MapType rightMapType) {
		Type leftKeyType = leftMapType.getKeyType();
		Type rightKeyType = rightMapType.getKeyType();
		if (leftKeyType != rightKeyType) {
			if ((leftKeyType == null) || (rightKeyType == null)) {
				return false;
			}
			if (!standardLibrary.isEqualTo(leftKeyType, rightKeyType)) {
				return false;
			}
		}
		Type leftValueType = leftMapType.getValueType();
		Type rightValueType = rightMapType.getValueType();
		if (leftValueType != rightValueType) {
			if ((leftValueType == null) || (rightValueType == null)) {
				return false;
			}
			if (!standardLibrary.isEqualTo(leftValueType, rightValueType)) {
				return false;
			}
		}
		return true;
	}

	protected boolean isValid(@Nullable Type type) {
		return type != null;
	}

	@Override
	public void load(@NonNull MapType asMapType) {
		EntryType entryType = asMapType.getEntryType();
		Type keyType = PivotUtil.getKeyType(asMapType);
		Type valueType = PivotUtil.getValueType(asMapType);
		boolean keysAreNullFree = asMapType.isKeysAreNullFree();
		boolean valuesAreNullFree = asMapType.isValuesAreNullFree();
		MapTypeArguments mapTypeArguments = standardLibrary.createMapTypeArguments(keyType, keysAreNullFree, valueType, valuesAreNullFree, entryType);
		WeakReference<@Nullable MapType> ref = mapTypes.get(mapTypeArguments);
		MapType old = ref != null ? ref.get() : null;
		if (old == null) {
			mapTypes.put(mapTypeArguments, new WeakReference<>(asMapType));
		}
		else {
			assert old == asMapType;
		}
	}
}