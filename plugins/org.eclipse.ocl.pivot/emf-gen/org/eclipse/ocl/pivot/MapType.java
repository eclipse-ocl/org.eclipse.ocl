/**
 * Copyright (c) 2010, 2021 Willink Transformations and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v2.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/epl-v20.html
 *
 * Contributors:
 *   E.D.Willink - Initial API and implementation
 */
package org.eclipse.ocl.pivot;

import org.eclipse.jdt.annotation.NonNull;
import org.eclipse.jdt.annotation.Nullable;

/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Map Type</b></em>'.
 * <!-- end-user-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link org.eclipse.ocl.pivot.MapType#getEntryType <em>Entry Type</em>}</li>
 * </ul>
 *
 * @see org.eclipse.ocl.pivot.PivotPackage#getMapType()
 * @generated
 */
public interface MapType extends KeyValueType, IterableType
{
	/**
	 * Returns the value of the '<em><b>Entry Type</b></em>' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * A type for an entry that may allow an external syntax serialization as a set-of-entryClass.
	 * <!-- end-model-doc -->
<<<<<<< ewillink/2442
	 * @return the value of the '<em>Entry Type</em>' reference.
	 * @see #setEntryType(EntryType)
	 * @see org.eclipse.ocl.pivot.PivotPackage#getMapType_EntryType()
=======
	 * @return the value of the '<em>Entry Class</em>' reference.
	 * @see #setEntryType(org.eclipse.ocl.pivot.Class)
	 * @see org.eclipse.ocl.pivot.PivotPackage#getMapType_EntryClass()
>>>>>>> b1adeed 0+0 Refactor MapType.entryClass to entryType
	 * @generated
	 */
	EntryType getEntryType();

	/**
	 * Sets the value of the '{@link org.eclipse.ocl.pivot.MapType#getEntryType <em>Entry Type</em>}' reference.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
<<<<<<< ewillink/2442
	 * @param value the new value of the '<em>Entry Type</em>' reference.
=======
	 * @param value the new value of the '<em>Entry Class</em>' reference.
>>>>>>> b1adeed 0+0 Refactor MapType.entryClass to entryType
	 * @see #getEntryType()
	 * @generated
	 */
	void setEntryType(EntryType value);

	/**
	 * Returns the value of the '<em><b>Keys Are Null Free</b></em>' attribute.
	 * The default value is <code>"true"</code>.
	 * <!-- begin-user-doc -->
	 * <p>
	 * If the meaning of the '<em>Keys Are Null Free</em>' attribute isn't clear,
	 * there really should be more of a description here...
	 * </p>
	 * @since 1.6
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Keys Are Null Free</em>' attribute.
	 * @see #setKeysAreNullFree(boolean)
	 * @see org.eclipse.ocl.pivot.PivotPackage#getMapType_KeysAreNullFree()
	 * @generated NOT
	 */
	@Override
	default boolean isKeysAreNullFree() { return false; }

	/**
	 * Sets the value of the '{@link org.eclipse.ocl.pivot.MapType#isKeysAreNullFree <em>Keys Are Null Free</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * @since 1.6
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Keys Are Null Free</em>' attribute.
	 * @see #isKeysAreNullFree()
	 * @generated NOT
	 */
	@Override
	default void setKeysAreNullFree(boolean value) {}

	/**
	 * Returns the value of the '<em><b>Values Are Null Free</b></em>' attribute.
	 * The default value is <code>"true"</code>.
	 * <!-- begin-user-doc -->
	 * <p>
	 * If the meaning of the '<em>Values Are Null Free</em>' attribute isn't clear,
	 * there really should be more of a description here...
	 * </p>
	 * @since 1.6
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Values Are Null Free</em>' attribute.
	 * @see #setValuesAreNullFree(boolean)
	 * @see org.eclipse.ocl.pivot.PivotPackage#getMapType_ValuesAreNullFree()
	 * @generated NOT
	 */
	@Override
	default boolean isValuesAreNullFree() { return false; }

	/**
	 * Sets the value of the '{@link org.eclipse.ocl.pivot.MapType#isValuesAreNullFree <em>Values Are Null Free</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * @since 1.6
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Values Are Null Free</em>' attribute.
	 * @see #isValuesAreNullFree()
	 * @generated NOT
	 */
	@Override
	default void setValuesAreNullFree(boolean value) {}

	/**
	 * @since 7.0
	 */
	@Nullable EntryType basicGetEntryType();

	/**
	 * @since 1.14
	 */
	default @NonNull MapType getContainerType() { return this; } // A slightly better default that abstrct / UsupporteOperationException

} // MapType
