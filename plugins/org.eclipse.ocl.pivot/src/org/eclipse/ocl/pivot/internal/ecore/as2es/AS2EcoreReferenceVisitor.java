/*******************************************************************************
 * Copyright (c) 2010, 2018 Willink Transformations and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v2.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/epl-v20.html
 *
 * Contributors:
 *     E.D.Willink - initial API and implementation
 *******************************************************************************/
package org.eclipse.ocl.pivot.internal.ecore.as2es;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.apache.log4j.Logger;
import org.eclipse.emf.common.util.EList;
import org.eclipse.emf.common.util.EMap;
import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EGenericType;
import org.eclipse.emf.ecore.EModelElement;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EOperation;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.ETypeParameter;
import org.eclipse.emf.ecore.ETypedElement;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.jdt.annotation.NonNull;
import org.eclipse.jdt.annotation.Nullable;
import org.eclipse.ocl.pivot.Annotation;
import org.eclipse.ocl.pivot.CollectionType;
import org.eclipse.ocl.pivot.Constraint;
import org.eclipse.ocl.pivot.DataType;
import org.eclipse.ocl.pivot.Element;
import org.eclipse.ocl.pivot.EntryType;
import org.eclipse.ocl.pivot.KeyValueType;
import org.eclipse.ocl.pivot.MapType;
import org.eclipse.ocl.pivot.Operation;
import org.eclipse.ocl.pivot.Property;
import org.eclipse.ocl.pivot.TemplateParameter;
import org.eclipse.ocl.pivot.Type;
import org.eclipse.ocl.pivot.TypedElement;
import org.eclipse.ocl.pivot.VoidType;
import org.eclipse.ocl.pivot.ids.CollectionTypeId;
import org.eclipse.ocl.pivot.ids.IdManager;
import org.eclipse.ocl.pivot.ids.TypeId;
import org.eclipse.ocl.pivot.internal.delegate.DelegateInstaller;
import org.eclipse.ocl.pivot.internal.ecore.annotations.EAnnotationConverter;
import org.eclipse.ocl.pivot.internal.ecore.es2as.ExternalEcore2AS;
import org.eclipse.ocl.pivot.internal.library.CompleteStandardLibrary;
import org.eclipse.ocl.pivot.internal.manager.Orphanage;
import org.eclipse.ocl.pivot.internal.utilities.PivotConstantsInternal;
import org.eclipse.ocl.pivot.oclstdlib.OCLstdlibPackage;
import org.eclipse.ocl.pivot.util.AbstractExtendingVisitor;
import org.eclipse.ocl.pivot.util.Visitable;
import org.eclipse.ocl.pivot.utilities.ClassUtil;
import org.eclipse.ocl.pivot.utilities.PivotConstants;
import org.eclipse.ocl.pivot.utilities.PivotUtil;
import org.eclipse.ocl.pivot.utilities.ValueUtil;
import org.eclipse.ocl.pivot.values.CollectionTypeArguments;
import org.eclipse.ocl.pivot.values.IntegerValue;
import org.eclipse.ocl.pivot.values.InvalidValueException;
import org.eclipse.ocl.pivot.values.UnlimitedNaturalValue;

public class AS2EcoreReferenceVisitor extends AbstractExtendingVisitor<EObject, @NonNull AS2Ecore>
{
	private static final Logger logger = Logger.getLogger(AS2EcoreReferenceVisitor.class);

	protected final @NonNull AS2EcoreTypeRefVisitor typeRefVisitor;				// Optional
	/**
	 * @since 7.0
	 */
	protected final @NonNull CompleteStandardLibrary standardLibrary;

	public AS2EcoreReferenceVisitor(@NonNull AS2Ecore context) {
		super(context);
		typeRefVisitor = new AS2EcoreTypeRefVisitor(context);
		standardLibrary = context.getStandardLibrary();
	}

	/**
	 * @since 7.0
	 */
	protected @Nullable TypedElement addPropertyRedefinitionEAnnotations(@NonNull EStructuralFeature eStructuralFeature, @NonNull Property pivotProperty) {
		@Nullable TypedElement optionalType = null;
		Type redefiningType = pivotProperty.getType();
		EAnnotation eRedefinesAnnotation = null;
		String changedEType = null;
		String changedLower = null;
		String changedUpper = null;
		for (@SuppressWarnings("null")@NonNull Property redefinedProperty : pivotProperty.getRedefinedProperties()) {
			EStructuralFeature eRedefined = getCreated(EStructuralFeature.class, redefinedProperty);
			if (eRedefined != null) {
				if (eRedefinesAnnotation == null) {
					eRedefinesAnnotation = EcoreFactory.eINSTANCE.createEAnnotation();
					eRedefinesAnnotation.setSource(PivotConstantsInternal.REDEFINES_ANNOTATION_SOURCE);
					eStructuralFeature.getEAnnotations().add(eRedefinesAnnotation);
				}
				eRedefinesAnnotation.getReferences().add(eRedefined);
				//
				IntegerValue redefinedLower = redefinedProperty.isIsRequired() ? ValueUtil.ONE_VALUE :  ValueUtil.ZERO_VALUE;
				UnlimitedNaturalValue redefinedUpper = ValueUtil.UNLIMITED_ONE_VALUE;
				Type redefinedType = redefinedProperty.getType();
				Type redefinedElementType = redefinedType;
				if (redefinedElementType instanceof CollectionType) {
					CollectionType redefinedCollectionType = (CollectionType)redefinedElementType;
					redefinedLower = redefinedCollectionType.getLowerValue();
					redefinedUpper = redefinedCollectionType.getUpperValue();
					redefinedElementType = redefinedCollectionType.getElementType();
				}
				//
				IntegerValue redefiningLower = pivotProperty.isIsRequired() ? ValueUtil.ONE_VALUE :  ValueUtil.ZERO_VALUE;
				UnlimitedNaturalValue redefiningUpper = ValueUtil.UNLIMITED_ONE_VALUE;
				Type redefiningElementType = redefiningType;
				if (redefiningElementType instanceof CollectionType) {
					CollectionType redefiningCollectionType = (CollectionType)redefiningElementType;
					redefiningLower = redefiningCollectionType.getLowerValue();
					redefiningUpper = redefiningCollectionType.getUpperValue();
					redefiningElementType = redefiningCollectionType.getElementType();
				}
				//
				if (!(redefinedType instanceof CollectionType) && (redefinedElementType != redefiningElementType)) {
					changedEType = redefiningElementType.toString();
				}
				if (!redefinedLower.equals(redefiningLower)) {
					changedLower = redefiningLower.toString();
				}
				if (!redefinedUpper.equals(redefiningUpper)) {
					changedUpper = redefiningUpper.equals(ValueUtil.UNLIMITED_VALUE) ? "-1" : redefiningUpper.toString();
				}
				//
				if (!(redefiningType instanceof CollectionType)) {
					if (!(redefinedType instanceof CollectionType)) {
						optionalType = PivotUtil.createTyping(redefinedElementType, redefinedProperty.isIsRequired());
					}
					else if (redefiningType != null) {
						CollectionType redefinedCollectionType = (CollectionType)redefinedType;
						CollectionTypeId genericCollectionTypeId = IdManager.getCollectionTypeId(redefinedCollectionType.isOrdered(), redefinedCollectionType.isUnique());
						CollectionTypeArguments typeArguments = standardLibrary.createCollectionTypeArguments(genericCollectionTypeId, redefiningType, redefinedCollectionType.isIsNullFree(),
							redefinedCollectionType.getLowerValue(), redefinedCollectionType.getUpperValue());
						optionalType = PivotUtil.createTyping(standardLibrary.getCollectionType(typeArguments), redefinedProperty.isIsRequired());
					}
				}
			}
		}
		if ((changedEType != null) || (changedLower != null) || (changedUpper != null)) {
			EAnnotation eCorrection = EcoreFactory.eINSTANCE.createEAnnotation();
			eCorrection.setSource(eStructuralFeature.getName());
			EMap<String, String> eDetails = eCorrection.getDetails();
			if (changedEType != null) {
				eDetails.put("eType", changedEType);
			}
			if (changedLower != null) {
				eDetails.put("lowerBound", changedLower);
			}
			if (changedUpper != null) {
				eDetails.put("upperBound", changedUpper);
			}
			EModelElement eContainer = (EModelElement) eStructuralFeature.eContainer();
			eContainer.getEAnnotations().add(eCorrection);
		}
		return optionalType;
	}

	protected boolean addPropertyRenameEAnnotations(@NonNull EStructuralFeature eStructuralFeature, @NonNull Property pivotProperty) {
		for (@SuppressWarnings("null")@NonNull Property redefinedProperty1 :  pivotProperty.getRedefinedProperties()) {
			if (!Objects.equals(pivotProperty.getName(), redefinedProperty1.getName())) {
				EAnnotation eAnnotation = EcoreFactory.eINSTANCE.createEAnnotation();
				eAnnotation.setSource(PivotConstantsInternal.REDEFINES_ANNOTATION_SOURCE);
				for (@SuppressWarnings("null")@NonNull Property redefinedProperty2 :  pivotProperty.getRedefinedProperties()) {
					EStructuralFeature eRedefined = getCreated(EStructuralFeature.class, redefinedProperty2);
					if (eRedefined != null) {
						eAnnotation.getReferences().add(eRedefined);
					}
				}
				eStructuralFeature.getEAnnotations().add(eAnnotation);
				return true;
			}
		}
		return false;
	}

	public <T extends EObject> void safeVisitAll(List<T> eObjects, List<? extends Element> pivotObjects) {
		for (Element pivotObject : pivotObjects) {
			@SuppressWarnings("unchecked")
			T eObject = (T) safeVisit(pivotObject);
			if (eObject != null) {
				eObjects.add(eObject);
			}
			// else error
		}
	}

	private <T extends EObject> @Nullable T getCreated(@NonNull Class<T> requiredClass, @NonNull Element pivotElement) {
		return context.getCreated(requiredClass, pivotElement, true);
	}

	private @NonNull EClass getEntryEClass(@NonNull EPackage ePackage, @NonNull KeyValueType pivotType) {
		Type keyType = PivotUtil.getKeyType(pivotType);
		Type valueType = PivotUtil.getValueType(pivotType);
		boolean keysAreNullFree = pivotType.isKeysAreNullFree();
		boolean valuesAreNullFree = pivotType.isValuesAreNullFree();
		boolean keyIsTemplate = keyType instanceof TemplateParameter;
		boolean valueIsTemplate = valueType instanceof TemplateParameter;
		StringBuilder s = new StringBuilder();
		s.append(TypeId.ENTRY_NAME);
		s.append(keysAreNullFree ? "_r" : "_o");
		/*if (keyType instanceof NormalizedTemplateParameter) {
			s.append(((NormalizedTemplateParameter)keyType).getIndex());	-- Entry leapfrogs to Map templates
		}
		else*/ if (!keyIsTemplate) {
			s.append(keyType.getName());
		}
		s.append(valuesAreNullFree ? "_r" : "_o");
		/*if (valueType instanceof NormalizedTemplateParameter) {
			s.append(((NormalizedTemplateParameter)valueType).getIndex());	-- Entry leapfrogs to Map templates
		}
		else*/ if (!valueIsTemplate) {
			s.append(valueType.getName());
		}
		String name = s.toString();
		//
		//	Find pre-existing entry EClass
		//
		EClassifier eClassifier = ePackage.getEClassifier(name);
		if ((eClassifier instanceof EClass) && (eClassifier.getEAnnotation(PivotConstants.ENTRY_ECLASS_ANNOTATION_SOURCE) != null)) {
			return (EClass) eClassifier;
		}
		//
		//	Create new EClass
		//
		@SuppressWarnings("null")
		@NonNull EClass eClass = EcoreFactory.eINSTANCE.createEClass();
		eClass.setName(name);
		eClass.setInstanceClassName(java.util.Map.Entry.class.getName());
		//
		//	Create K ETypeParameter if required
		//
		EObject eKeyType;
		if (keyIsTemplate) {
			ETypeParameter eTypeParameter = EcoreFactory.eINSTANCE.createETypeParameter();
			eTypeParameter.setName("K");
			eClass.getETypeParameters().add(eTypeParameter);
			eKeyType = eTypeParameter;
		}
		else {
			TypedElement keyTyping = PivotUtil.createTyping(keyType, keysAreNullFree);
			eKeyType = typeRefVisitor.safeVisit(keyTyping);
		}
		//
		//	Create V ETypeParameter if required
		//
		EObject eValueType;
		if (valueIsTemplate) {
			ETypeParameter eTypeParameter = EcoreFactory.eINSTANCE.createETypeParameter();
			eTypeParameter.setName("V");
			eClass.getETypeParameters().add(eTypeParameter);
			eValueType = eTypeParameter;
		}
		else {
			TypedElement valueTyping = PivotUtil.createTyping(valueType, valuesAreNullFree);
			eValueType = typeRefVisitor.safeVisit(valueTyping);
		}
		//
		//	Create key EStructuralFeature
		//
		EStructuralFeature eKeyFeature;
		if (keyType instanceof DataType) {
			eKeyFeature = EcoreFactory.eINSTANCE.createEAttribute();
		}
		else {
			eKeyFeature = EcoreFactory.eINSTANCE.createEReference();
		}
		eKeyFeature.setName(PivotConstants.ENTRY_KEY_NAME);
		if (eKeyType instanceof EClassifier) {
			eKeyFeature.setEType((EClassifier)eKeyType);
		}
		else {
			EGenericType eGenericType = EcoreFactory.eINSTANCE.createEGenericType();
			eGenericType.setETypeParameter((ETypeParameter) eKeyType);
			eKeyFeature.setEGenericType(eGenericType);
		}
		eKeyFeature.setLowerBound(keysAreNullFree ? 1 : 0);
		eKeyFeature.setUpperBound(1);
		eClass.getEStructuralFeatures().add(eKeyFeature);
		//
		//	Create value EStructuralFeature
		//
		EStructuralFeature eValueFeature;
		if (valueType instanceof DataType) {
			eValueFeature = EcoreFactory.eINSTANCE.createEAttribute();
		}
		else {
			eValueFeature = EcoreFactory.eINSTANCE.createEReference();
		}
		eValueFeature.setName(PivotConstants.ENTRY_VALUE_NAME);
		if (eValueType instanceof EClassifier) {
			eValueFeature.setEType((EClassifier)eValueType);
		}
		else {
			EGenericType eGenericType = EcoreFactory.eINSTANCE.createEGenericType();
			eGenericType.setETypeParameter((ETypeParameter) eValueType);
			eValueFeature.setEGenericType(eGenericType);
		}
		eValueFeature.setLowerBound(valuesAreNullFree ? 1 : 0);
		eValueFeature.setUpperBound(1);
		eClass.getEStructuralFeatures().add(eValueFeature);
		//
		//	Install the entry EClass
		//
		EAnnotation eAnnotation = EcoreFactory.eINSTANCE.createEAnnotation();
		eAnnotation.setSource(PivotConstants.ENTRY_ECLASS_ANNOTATION_SOURCE);
		eClass.getEAnnotations().add(eAnnotation);
		ePackage.getEClassifiers().add(eClass);
		return eClass;
	}

	public <T extends EClassifier> void safeVisitAll(Class<?> javaClass, List<EGenericType> eGenericTypes, List<T> eTypes, List<? extends Type> asTypes) {
		if (asTypes.size() > 0) {
			List<EObject> eClasses = new ArrayList<EObject>(asTypes.size());
			typeRefVisitor.safeVisitAll(eClasses, asTypes);
			eTypes.clear();
			eGenericTypes.clear();
			for (EObject superEClass : eClasses) {
				if (superEClass instanceof EGenericType) {
					eGenericTypes.add((EGenericType)superEClass);
				}
				else if (javaClass.isAssignableFrom(superEClass.getClass())){
					@SuppressWarnings("unchecked") T castSuperEClass = (T)superEClass;
					eTypes.add(castSuperEClass);
				}
			}
		}
		else {
			eGenericTypes.clear();
		}
	}

	private void resolveSuperClasses(@NonNull EClass eClass, org.eclipse.ocl.pivot.@NonNull Class pivotClass) {
		// If an EClass has a non-null instanceClass as is ensured by the GenModel PackageClass.javajet template and if
		// that EClass is used as a superType (e.g. test_containment_navigation) then EFactoryImpl.create gives an IAE.
		// Therefore all OCL pseudotypes (with null AS instance classes but non-null ES instance classes) must be pruned.
		Element savedAsScope = typeRefVisitor.pushScope(pivotClass);
		try {
			EList<EGenericType> eGenericTypes = eClass.getEGenericSuperTypes();
			EList<EClass> eTypes = eClass.getESuperTypes();
			eTypes.clear();
			eGenericTypes.clear();
			for (org.eclipse.ocl.pivot.@NonNull Class superClass : PivotUtil.getSuperClasses(pivotClass)) {
				// See #2437 for the problems that arise if OCL's injected pseudotypes are reified as Ecore superTypes.
				// #2438 special cases runtime algorithms that use Ecore supertypes.
				if (superClass.isIsAbstract() && (superClass.getInstanceClassName() != null)) {	// OCL pseudo type
					// assert Object.class.getName().equals(superClass.getInstanceClassName());
				}
				else {
					EObject superEClass = typeRefVisitor.safeVisit(superClass);
					if (superEClass instanceof EGenericType) {
						eGenericTypes.add((EGenericType)superEClass);
					}
					else if (superEClass instanceof EClass) {
						eTypes.add((EClass)superEClass);
					}
				}
			}
		}
		finally {
			typeRefVisitor.popScope(savedAsScope);
		}
	}

	private void setEType(@NonNull ETypedElement eTypedElement, @NonNull TypedElement asTypedElement) {
		EObject eObject = typeRefVisitor.safeVisit(asTypedElement);
		assert eObject != null;
		EMap<String, String> eDetails = null;
		if (eObject instanceof EAnnotation) {
			EAnnotation eAnnotation = (EAnnotation)eObject;
			assert eAnnotation.eContainer() == null;
			assert eAnnotation.getReferences().size() == 1;
			eObject = eAnnotation.getReferences().get(0);
			eDetails = eAnnotation.getDetails();
		}
		if (eObject instanceof EGenericType) {
			EGenericType eGenericType = (EGenericType)eObject;
			if (eDetails != null) {					// XXX use values
				boolean isNullFree = ExternalEcore2AS.getCollectionIsNullFreeDetail(eDetails);
				IntegerValue lowerValue = ExternalEcore2AS.getCollectionLowerValueDetail(eDetails);
				UnlimitedNaturalValue upperValue = ExternalEcore2AS.getCollectionUpperValueDetail(eDetails);
			}
			eTypedElement.setEGenericType(eGenericType);
		}
		else if (eObject instanceof EClassifier) {
			eTypedElement.setEType((EClassifier)eObject);
		}
		else if (eObject instanceof ETypeParameter) {
			EGenericType eGenericType = EcoreFactory.eINSTANCE.createEGenericType();
			eGenericType.setETypeParameter((ETypeParameter)eObject);
			eTypedElement.setEGenericType(eGenericType);
		}
		else {
			throw new IllegalArgumentException("Unsupported pivot type '" + asTypedElement + "' in AS2Ecore Reference pass");
		}
	}

	/**
	 * @since 7.0
	 */
	protected void setETypeAndMultiplicity(@NonNull ETypedElement eTypedElement, final @NonNull TypedElement asTypedElement) {
		final @Nullable Type pivotType = asTypedElement.getType();
		final boolean isRequired = asTypedElement.isIsRequired();
		if ((pivotType == null) || (pivotType instanceof VoidType)) {				// Occurs for Operation return type
			eTypedElement.setLowerBound(0);
			eTypedElement.setUpperBound(1);
			eTypedElement.setOrdered(true);
			eTypedElement.setUnique(true);
		}
		else if ((pivotType instanceof CollectionType) && (((CollectionType)pivotType).getGeneric() != standardLibrary.getCollectionType())) {		// Collection(T) cannot be distinguished from concrete Ecore collections
			CollectionType collectionType = (CollectionType)pivotType;
			Type elementType = collectionType.getElementType();
			EObject eObject = typeRefVisitor.safeVisit(elementType);
			if (eObject instanceof EGenericType) {
				EGenericType eGenericType = (EGenericType)eObject;
				eTypedElement.setEGenericType(eGenericType);
			}
			else if (eObject instanceof EAnnotation) {
				EAnnotation eAnnotation = (EAnnotation)eObject;
				EGenericType eGenericType = (EGenericType)eAnnotation.getReferences().get(0);
				eTypedElement.setEGenericType(eGenericType);
				eTypedElement.getEAnnotations().add(eAnnotation);
				while (!eAnnotation.getEAnnotations().isEmpty() && (eAnnotation = eAnnotation.getEAnnotations().remove(0)) != null) {
					eTypedElement.getEAnnotations().add(eAnnotation);
				}
			}
			else if (eObject instanceof EClassifier) {
				eTypedElement.setEType((EClassifier)eObject);
			}
			else if (eObject instanceof ETypeParameter) {
				EGenericType eGenericType = EcoreFactory.eINSTANCE.createEGenericType();
				eGenericType.setETypeParameter((ETypeParameter)eObject);
				eTypedElement.setEGenericType(eGenericType);
			}
			else {
				assert false;
			}
			eTypedElement.setOrdered(collectionType.isOrdered());
			eTypedElement.setUnique(collectionType.isUnique());
			IntegerValue lower = collectionType.getLowerValue();
			UnlimitedNaturalValue upper = collectionType.getUpperValue();
			try {
				eTypedElement.setLowerBound(lower.intValue());
			} catch (InvalidValueException e) {
				logger.error("Illegal lower bound", e);
			}
			try {
				eTypedElement.setUpperBound(upper.intValue());
			} catch (InvalidValueException e) {
				logger.error("Illegal upper bound", e);
			}
			EAnnotation rootEAnnotation = null;
			for (EAnnotation eAnnotation : eTypedElement.getEAnnotations()) {
				if (PivotConstants.COLLECTION_ANNOTATION_SOURCE.equals(eAnnotation.getSource()) && eAnnotation.getReferences().isEmpty()) {
					rootEAnnotation = eAnnotation;
					break;
				}
			}
			boolean defaultIsNullFree = context.getDefaultIsNullFree(asTypedElement);
			if (collectionType.isIsNullFree() != defaultIsNullFree) {
				if (rootEAnnotation == null) {
					rootEAnnotation = EcoreFactory.eINSTANCE.createEAnnotation();
					rootEAnnotation.setSource(PivotConstants.COLLECTION_ANNOTATION_SOURCE);
				}
				rootEAnnotation.getDetails().put(PivotConstants.COLLECTION_IS_NULL_FREE, Boolean.toString(collectionType.isIsNullFree()));
				eTypedElement.getEAnnotations().add(rootEAnnotation);
			}
			else if (rootEAnnotation != null) {
				eTypedElement.getEAnnotations().remove(rootEAnnotation);
			}
		}
		else if ((pivotType instanceof EntryType) && Orphanage.isOrphan(pivotType)) {
			EObject eType = typeRefVisitor.safeVisit(pivotType);
			AS2Ecore.setEType(eTypedElement, eType);
			eTypedElement.setOrdered(true);		// sic; Ecore idiom is OrderedSet(Entry(K,V)[*|1])[1]
			eTypedElement.setUnique(true);
			eTypedElement.setLowerBound(0);
			eTypedElement.setUpperBound(-1);
		}
		else if (pivotType instanceof MapType) {
			MapType mapType = (MapType)pivotType;
			EntryType entryType = mapType.getEntryType();
			if (entryType != null) {									// Explicit EntryType available for Ecore Collection of Entry idiom
				TypedElement entryTyping = PivotUtil.createTyping(entryType, isRequired);
				setEType(eTypedElement, entryTyping);
			}
			else {
				Type keyType = PivotUtil.getKeyType(mapType);
				Type valueType = PivotUtil.getValueType(mapType);
				boolean keysAreNullFree = mapType.isKeysAreNullFree();
				boolean valuesAreNullFree = mapType.isValuesAreNullFree();
				//
				//	Create root EGenericType
				//
				EClassifier eEntryType = OCLstdlibPackage.Literals.ENTRY; //(EClassifier) typeRefVisitor.safeVisit(asEntryType);			// OCLstdlibPackage.Literals.ENTRY or asEntryTYpe.esObject
				EGenericType rootEGenericType = EcoreFactory.eINSTANCE.createEGenericType();
				rootEGenericType.setEClassifier(eEntryType);
				//
				//	Create K ETypeArgument
				//
				EObject eKeyType = typeRefVisitor.safeVisit(keyType);
				EGenericType kEGenericType = AS2Ecore.getEGenericType(eKeyType);
				if (keysAreNullFree) {
					EAnnotation eAnnotation = context.getEAnnotation(kEGenericType);
					eAnnotation.getDetails().put(PivotConstants.COLLECTION_IS_NULL_FREE, Boolean.TRUE.toString());
				}
				rootEGenericType.getETypeArguments().add(kEGenericType);
				//
				//	Create V ETypeArgument
				//
				EObject eValueType = typeRefVisitor.safeVisit(valueType);
				EGenericType vEGenericType = AS2Ecore.getEGenericType(eValueType);
				if (valuesAreNullFree) {
					EAnnotation eAnnotation = context.getEAnnotation(vEGenericType);
					eAnnotation.getDetails().put(PivotConstants.COLLECTION_IS_NULL_FREE, Boolean.TRUE.toString());
				}
				rootEGenericType.getETypeArguments().add(vEGenericType);
				//
				//	Create key EStructuralFeature
				/*
				EStructuralFeature eKeyFeature;
				if (keyType instanceof DataType) {
					eKeyFeature = EcoreFactory.eINSTANCE.createEAttribute();
				}
				else {
					eKeyFeature = EcoreFactory.eINSTANCE.createEReference();
				}
				eKeyFeature.setName("key");
				if (eKeyType instanceof EClassifier) {
					eKeyFeature.setEType((EClassifier)eKeyType);
				}
				else {
					EGenericType eGenericType = EcoreFactory.eINSTANCE.createEGenericType();
					eGenericType.setETypeParameter(eKeyType);
					eKeyFeature.setEGenericType(eGenericType);
				}
				eKeyFeature.setLowerBound(keysAreNullFree ? 1 : 0);
				eKeyFeature.setUpperBound(1);
				eClass.getEStructuralFeatures().add(eKeyFeature);
				//
				//	Create value EStructuralFeature
				//
				EStructuralFeature eValueFeature;
				if (valueType instanceof DataType) {
					eValueFeature = EcoreFactory.eINSTANCE.createEAttribute();
				}
				else {
					eValueFeature = EcoreFactory.eINSTANCE.createEReference();
				}
				eValueFeature.setName("value");
				if (eValueType instanceof EClassifier) {
					eValueFeature.setEType((EClassifier)eValueType);
				}
				else {
					EGenericType eGenericType = EcoreFactory.eINSTANCE.createEGenericType();
					eGenericType.setETypeParameter(eValueType);
					eValueFeature.setEGenericType(eGenericType);
				}
				eValueFeature.setLowerBound(valuesAreNullFree ? 1 : 0);
				eValueFeature.setUpperBound(1);
				eClass.getEStructuralFeatures().add(eValueFeature); * /
				return rootEGenericType;
			} */




			/*	zfor (EObject eContainer = eTypedElement; eContainer != null; eContainer = eContainer.eContainer()) {
					if (eContainer instanceof EPackage) {
						EClass entryEClass = getEntryEClass((EPackage)eContainer, mapType);
						if (entryEClass.getETypeParameters().isEmpty()) {
							eTypedElement.setEType(entryEClass);
						}
						else {
							TemplateParameterization templateParameterization = TemplateParameterization.getTemplateParameterization(asTypedElement);
							EGenericType eGenericType = EcoreFactory.eINSTANCE.createEGenericType();
							eGenericType.setEClassifier(entryEClass);
							for (TemplateArgument templateArgument : mapType.getOwnedTemplateArguments()) {
								Type actual = templateArgument.getActual();
								if (actual instanceof NormalizedTemplateParameter) {
									int index = ((NormalizedTemplateParameter)actual).getIndex();
									TemplateParameter templateParameter = templateParameterization.get(index);
									ETypeParameter eTypeParameter = context.getCreated(ETypeParameter.class, templateParameter);
									EGenericType eGenericType2 = EcoreFactory.eINSTANCE.createEGenericType();
									eGenericType2.setETypeParameter(eTypeParameter);
									eGenericType.getETypeArguments().add(eGenericType2);
								}
							}
							eTypedElement.setEGenericType(eGenericType);
						}
						break;
					}
				} */
				eTypedElement.setEGenericType(rootEGenericType);
			}
			eTypedElement.setOrdered(true);		// sic; Ecore idiom is OrderedSet(Entry(K,V)[*|1])[1]
			eTypedElement.setUnique(true);
			eTypedElement.setLowerBound(0);
			eTypedElement.setUpperBound(-1);
		}
		else {						// LambdaType trims to just a type in Ecore
			if (isRequired) {
				eTypedElement.setLowerBound(1);
				eTypedElement.setUpperBound(1);
			}
			else {
				eTypedElement.setLowerBound(0);
				eTypedElement.setUpperBound(1);
			}
			eTypedElement.setUnique(true);
			eTypedElement.setOrdered(true);		// Ecore default
			setEType(eTypedElement, asTypedElement);
		}
	}

	@Override
	public EObject visiting(@NonNull Visitable visitable) {
		throw new IllegalArgumentException("Unsupported " + visitable.eClass().getName() + " for AS2Ecore Reference pass");
	}

	@Override
	public EObject visitAnnotation(@NonNull Annotation pivotAnnotation) {
		String name = pivotAnnotation.getName();
		EAnnotationConverter eAnnotationConverter = EAnnotationConverter.getEAnnotationConverter(name);
		return eAnnotationConverter.convertAnnotation(context, pivotAnnotation);
	}

	@Override
	public EObject visitClass(org.eclipse.ocl.pivot.@NonNull Class pivotClass) {
		EClass eClass = getCreated(EClass.class, pivotClass);
		if (eClass == null) {
			return null;
		}
		resolveSuperClasses(eClass, pivotClass);
		return eClass;
	}

	@Override
	public @Nullable EObject visitCollectionType(@NonNull CollectionType pivotClass) {
		EClass eClass = getCreated(EClass.class, pivotClass);
		if (eClass == null) {
			return null;
		}
		resolveSuperClasses(eClass, pivotClass);
		return eClass;
	}

	@Override
	public EObject visitConstraint(@NonNull Constraint pivotConstraint) {
		EOperation eOperation = getCreated(EOperation.class, pivotConstraint);
		EAnnotation eRedefinesAnnotation = null;
		for (@SuppressWarnings("null")@NonNull Constraint redefinedConstraint : pivotConstraint.getRedefinedConstraints()) {
			EOperation eRedefined = getCreated(EOperation.class, redefinedConstraint);
			if (eRedefined != null) {
				if (eRedefinesAnnotation == null) {
					eRedefinesAnnotation = EcoreFactory.eINSTANCE.createEAnnotation();
					eRedefinesAnnotation.setSource(PivotConstantsInternal.REDEFINES_ANNOTATION_SOURCE);
				}
				eRedefinesAnnotation.getReferences().add(eRedefined);
			}
		}
		if ((eOperation != null) && (eRedefinesAnnotation != null)) {
			eOperation.getEAnnotations().add(eRedefinesAnnotation);
		}
		return eOperation;
	}

	@Override
	public EObject visitDataType(@NonNull DataType pivotDataType) {
		EDataType eDataType = getCreated(EDataType.class, pivotDataType);
		return eDataType;
	}

	/**
	 * @since 7.0
	 */
	@Override
	public @Nullable EObject visitEntryType(@NonNull EntryType pivotClass) {
		EClass eClass = getCreated(EClass.class, pivotClass);
		if (eClass == null) {
			return null;
		}
		resolveSuperClasses(eClass, pivotClass);
		return eClass;
	}

	/**
	 * @since 1.3
	 */
	@Override
	public @Nullable EObject visitMapType(@NonNull MapType pivotClass) {
		EClass eClass = getCreated(EClass.class, pivotClass);
		if (eClass == null) {
			return null;
		}
		resolveSuperClasses(eClass, pivotClass);
		return eClass;
	}

	@Override
	public EObject visitOperation(@NonNull Operation pivotOperation) {
		EOperation eOperation = getCreated(EOperation.class, pivotOperation);
		if (eOperation == null) {
			return null;
		}
		Element savedAsScope = typeRefVisitor.pushScope(pivotOperation);
		try {
			safeVisitAll(EClassifier.class, eOperation.getEGenericExceptions(), eOperation.getEExceptions(), pivotOperation.getRaisedExceptions());
		}
		finally {
			typeRefVisitor.popScope(savedAsScope);
		}
		EAnnotation eRedefinesAnnotation = null;
		for (@SuppressWarnings("null")@NonNull Operation redefinedOperation : pivotOperation.getRedefinedOperations()) {
			EOperation eRedefined = getCreated(EOperation.class, redefinedOperation);
			if (eRedefined != null) {
				if (eRedefinesAnnotation == null) {
					eRedefinesAnnotation = EcoreFactory.eINSTANCE.createEAnnotation();
					eRedefinesAnnotation.setSource(PivotConstantsInternal.REDEFINES_ANNOTATION_SOURCE);
				}
				eRedefinesAnnotation.getReferences().add(eRedefined);
			}
		}
		if (eRedefinesAnnotation != null) {
			eOperation.getEAnnotations().add(eRedefinesAnnotation);
		}
		return super.visitOperation(pivotOperation);
	}

	@Override
	public EObject visitPackage(org.eclipse.ocl.pivot.@NonNull Package pivotPackage) {
		EPackage ePackage = getCreated(EPackage.class, pivotPackage);
		if (ePackage == null) {
			return null;
		}
		boolean needsDelegates = DelegateInstaller.needsDelegates(ePackage);
		if (needsDelegates) {
			context.getDelegateInstaller().installDelegates(ePackage);
		}
		if (context.isPivot(pivotPackage)) {				// XXX is this necessary ???
			ClassUtil.getMetamodelAnnotation(ePackage);
		}
		return null;
	}

	@Override
	public EObject visitProperty(@NonNull Property pivotProperty) {
		if (pivotProperty.isIsImplicit()) {
			return null;
		}
		EStructuralFeature eStructuralFeature = getCreated(EStructuralFeature.class, pivotProperty);
		if (eStructuralFeature == null) {
			return null;
		}
		if (eStructuralFeature instanceof EReference) {
			EReference eReference = (EReference) eStructuralFeature;
			Property pivotOpposite = pivotProperty.getOpposite();
			if (pivotOpposite != null) {
				if (pivotOpposite.isIsImplicit()) {
					// FIXME Use EAnnotations for non-navigable opposites as identified by an Association
				}
				else {
					EReference eOpposite = getCreated(EReference.class, pivotOpposite);
					if (eOpposite != null) {
						eReference.setEOpposite(eOpposite);
					}
				}
			}
			for (Property pivotKey : pivotProperty.getKeys()) {
				if (pivotKey != null) {
					EAttribute eAttribute = getCreated(EAttribute.class, pivotKey);
					if (eAttribute != null) {
						eReference.getEKeys().add(eAttribute);
					}
				}
			}
		}
		TypedElement resolvedTyping = pivotProperty;
		if (!addPropertyRenameEAnnotations(eStructuralFeature, pivotProperty)) {
			TypedElement redefinedTyping = addPropertyRedefinitionEAnnotations(eStructuralFeature, pivotProperty);
			if (redefinedTyping != null) {
				resolvedTyping = redefinedTyping;
			}
		}
		Element savedAsScope = typeRefVisitor.pushScope(pivotProperty);
		try {
			setETypeAndMultiplicity(eStructuralFeature, resolvedTyping);
		}
		finally {
			typeRefVisitor.popScope(savedAsScope);
		}
		return null;
	}

	@Override
	public EObject visitTemplateParameter(@NonNull TemplateParameter pivotTemplateParameter) {
		ETypeParameter eTypeParameter = getCreated(ETypeParameter.class, pivotTemplateParameter);
		if (eTypeParameter == null) {
			return null;
		}
		Iterable<org.eclipse.ocl.pivot.@NonNull Class> asConstrainingClasses = pivotTemplateParameter.basicGetConstrainingClasses();
		if (asConstrainingClasses != null) {
			for (org.eclipse.ocl.pivot.@NonNull Class constrainingType : asConstrainingClasses) {
				Element savedASScope = typeRefVisitor.pushScope(pivotTemplateParameter);
				try {
					EGenericType eGenericType = typeRefVisitor.resolveEGenericType(constrainingType);
					eTypeParameter.getEBounds().add(eGenericType);
				}
				finally {
					typeRefVisitor.popScope(savedASScope);
				}
			}
		}
		return null;
	}

	@Override
	public EObject visitTypedElement(@NonNull TypedElement asTypedElement) {
		ETypedElement eTypedElement = getCreated(ETypedElement.class, asTypedElement);
		if (eTypedElement != null) {
			Type pivotType = asTypedElement.getType();
			if (pivotType == null) {
				return null;				// Occurs for Operation return type
			}
			//			setEType(eTypedElement, pivotType);
			Element savedASScope = typeRefVisitor.pushScope(asTypedElement);
			try {
				setETypeAndMultiplicity(eTypedElement, asTypedElement);
			}
			finally {
				typeRefVisitor.popScope(savedASScope);
			}
		}
		return null;
	}

	/*	@Override
	public Object caseEAnnotation(EAnnotation eAnnotation) {
		AnnotationCS csAnnotation = (AnnotationCS) deferMap.get(eAnnotation);
		for (ModelElementCSRef csReference : csAnnotation.getReferences()) {
			EObject eObject = createMap.get(csReference.getRef());
			if (eObject != null) {
				eAnnotation.getReferences().add(eObject);
			}
		}
		return null;
	} */

	/*	@Override
	public Object caseEGenericType(EGenericType eGenericType) {
		TypedTypeRefCS csTypeRef = (TypedTypeRefCS) deferMap.get(eGenericType);
		TypeCS typeRef = csTypeRef.getType();
		if (typeRef != null) {
			EModelElement eType = (EModelElement) createMap.get(typeRef);
			if (eType == null) {
				eGenericType.setEClassifier((EClassifier) ((ModelElementCS)typeRef).getOriginalObject());
			}
			else if (eType instanceof EClassifier) {
				eGenericType.setEClassifier((EClassifier) eType);
			}
			else if (eType instanceof ETypeParameter) {
				eGenericType.setETypeParameter((ETypeParameter) eType);
			}
		}
		return null;
	} */

	/*	@Override
	public Object caseEReference(EReference eReference) {
		OCLinEcoreReferenceCS csReference = (OCLinEcoreReferenceCS) deferMap.get(eReference);
		ReferenceCSRef csOpposite = csReference.getOpposite();
		if (csOpposite != null) {
			EReference eOpposite = (EReference) createMap.get(csOpposite.getRef());
			if (eOpposite != null) {
				eReference.setEOpposite(eOpposite);
			}
		}
		for (AttributeCSRef csKey : csReference.getKeys()) {
			EAttribute eAttribute = (EAttribute) createMap.get(csKey.getRef());
			if (eAttribute != null) {
				eReference.getEKeys().add(eAttribute);
			}
		}
		return null;
	} */

	//	@Override
	//	public Object caseETypeParameter(ETypeParameter eTypeParameter) {
	//		TypeParameterCS csTypeParameter = (TypeParameterCS) deferMap.get(eTypeParameter);
	/*			ClassifierRef classifierRef = csTypedElement.getType();
		if (classifierRef != null) {
			EClassifier eClassifier = resolveClassifierRef(classifierRef);
			if (eClassifier != null) {
				eTypedElement.setEType(eClassifier);
			}
		} */
	//		return null;
	//	}

}
