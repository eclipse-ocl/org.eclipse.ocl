/*******************************************************************************
 * Copyright (c) 2010, 2022 Willink Transformations and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v2.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/epl-v20.html
 *
 * Contributors:
 *   E.D.Willink - initial API and implementation
 *   E.D.Willink (CEA List) - Bug 424057 - UML 2.5 CG
 *******************************************************************************/
package org.eclipse.ocl.pivot.internal.ecore.es2as;

import java.lang.reflect.Method;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EGenericType;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EOperation;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.ETypedElement;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.util.EcoreSwitch;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.jdt.annotation.NonNull;
import org.eclipse.ocl.pivot.Annotation;
import org.eclipse.ocl.pivot.AnyType;
import org.eclipse.ocl.pivot.AssociativityKind;
import org.eclipse.ocl.pivot.CollectionType;
import org.eclipse.ocl.pivot.Constraint;
import org.eclipse.ocl.pivot.DataType;
import org.eclipse.ocl.pivot.Element;
import org.eclipse.ocl.pivot.EntryType;
import org.eclipse.ocl.pivot.NamedElement;
import org.eclipse.ocl.pivot.Operation;
import org.eclipse.ocl.pivot.Parameter;
import org.eclipse.ocl.pivot.PivotFactory;
import org.eclipse.ocl.pivot.Precedence;
import org.eclipse.ocl.pivot.PrimitiveType;
import org.eclipse.ocl.pivot.Property;
import org.eclipse.ocl.pivot.Stereotype;
import org.eclipse.ocl.pivot.Type;
import org.eclipse.ocl.pivot.TypedElement;
import org.eclipse.ocl.pivot.ids.CollectionTypeId;
import org.eclipse.ocl.pivot.ids.IdManager;
import org.eclipse.ocl.pivot.internal.ecore.annotations.EAnnotationConverter;
import org.eclipse.ocl.pivot.internal.library.CompleteStandardLibrary;
import org.eclipse.ocl.pivot.internal.library.JavaCompareToOperation;
import org.eclipse.ocl.pivot.internal.manager.PrecedenceManager;
import org.eclipse.ocl.pivot.internal.utilities.OppositePropertyDetails;
import org.eclipse.ocl.pivot.internal.utilities.PivotConstantsInternal;
import org.eclipse.ocl.pivot.library.LibraryConstants;
import org.eclipse.ocl.pivot.oclstdlib.OCLstdlibPackage;
import org.eclipse.ocl.pivot.utilities.ClassUtil;
import org.eclipse.ocl.pivot.utilities.EnvironmentFactory;
import org.eclipse.ocl.pivot.utilities.NameUtil;
import org.eclipse.ocl.pivot.utilities.PivotConstants;
import org.eclipse.ocl.pivot.utilities.PivotUtil;
import org.eclipse.ocl.pivot.utilities.ValueUtil;
import org.eclipse.ocl.pivot.values.CollectionTypeArguments;
import org.eclipse.ocl.pivot.values.IntegerValue;
import org.eclipse.ocl.pivot.values.MapTypeArguments;
import org.eclipse.ocl.pivot.values.UnlimitedNaturalValue;

/**
 * Resolve the references in the Pivot tree wrt the Ecore tree.
 *
 * caseXXXX returns:
 *  null to delegate to the super-caseXXX; never happens
 *  'this' or an invalid-type/property to fail requiring a retry later when some dependency might have been resolved
 *  non-null, typically the pivot element for success
 */
public class Ecore2ASReferenceSwitch extends EcoreSwitch<Object>
{
	protected final @NonNull ExternalEcore2AS converter;
	/**
	 * @since 7.0
	 */
	protected final @NonNull EnvironmentFactory environmentFactory;
	protected final @NonNull CompleteStandardLibrary standardLibrary;
	private /*@LazyNonNull*/ Property oclInvalidProperty = null;

	/**
	 * @since 7.0
	 */
	public Ecore2ASReferenceSwitch(@NonNull ExternalEcore2AS converter) {
		this.converter = converter;
		this.environmentFactory = converter.getEnvironmentFactory();
		this.standardLibrary = environmentFactory.getStandardLibrary();
	}

	@Override
	public Object caseEAnnotation(EAnnotation eAnnotation) {
		assert eAnnotation != null;
		Annotation asAnnotation = converter.getCreated(Annotation.class, eAnnotation);
		if (asAnnotation == null) {
			return this;
		}
		EAnnotationConverter eAnnotationConverter = EAnnotationConverter.getEAnnotationConverter(eAnnotation);
		eAnnotationConverter.convertReferences(converter, asAnnotation, eAnnotation);
		return asAnnotation;
	}

	@Override
	public Object caseEClass(EClass eClass) {
		assert eClass != null;
		org.eclipse.ocl.pivot.Class pivotElement = converter.getCreated(org.eclipse.ocl.pivot.Class.class, eClass);
		if (pivotElement == null) {
			return this;
		}
		doSwitchAll(org.eclipse.ocl.pivot.Class.class, ClassUtil.<org.eclipse.ocl.pivot.Class>nullFree(pivotElement.getSuperClasses()), eClass.getEGenericSuperTypes());
		if (pivotElement.getSuperClasses().isEmpty() && !(pivotElement instanceof AnyType)) {
			org.eclipse.ocl.pivot.Class superType;
			if (pivotElement instanceof Stereotype) {
				superType = standardLibrary.getOclStereotypeType();
			}
			else {
				org.eclipse.ocl.pivot.Class oclElementType = standardLibrary.getOclElementType();
				if (pivotElement != oclElementType) {
					superType = oclElementType;
				}
				else {
					superType = standardLibrary.getOclAnyType();
				}
			}
			pivotElement.getSuperClasses().add(superType);
		}
		return pivotElement;
	}

	@Override
	public Object caseEDataType(EDataType eDataType) {
		assert eDataType != null;
		DataType pivotElement = converter.getCreated(DataType.class, eDataType);
		if (pivotElement == null) {
			return this;
		}
		if (!(pivotElement instanceof PrimitiveType)) {
			doCompareToOperation(pivotElement, eDataType);
		}
		return pivotElement;
	}

	@Override
	public Object caseEEnum(EEnum eEnum) {
		return null;			// Drop through to caseEDataType
	}

	@Override
	public Object caseEOperation(EOperation eOperation) {
		assert eOperation != null;
		if (converter.isInvariant(eOperation)) {
			Constraint asConstraint = converter.getCreated(Constraint.class, eOperation);
			if (asConstraint == null) {
				return this;
			}
			EAnnotation redefinesAnnotation = eOperation.getEAnnotation(PivotConstantsInternal.REDEFINES_ANNOTATION_SOURCE);
			if (redefinesAnnotation != null) {
				for (EObject eReference : redefinesAnnotation.getReferences()) {
					if ((eReference != null) && converter.checkProxy(eReference)) {
						NamedElement redefinedConstraint = converter.getCreated(NamedElement.class, eReference);
						if (redefinedConstraint instanceof Constraint) {
							asConstraint.getRedefinedConstraints().add((Constraint)redefinedConstraint);
						}
					}
				}
			}
			return asConstraint;
		}
		else {
			TypedElement pivotElement = caseETypedElement(eOperation);
			//	if (pivotElement == oclInvalidProperty) {
			if (!(pivotElement instanceof Operation)) {
				return this;
			}
			Operation asOperation = (Operation)pivotElement;
			EAnnotation redefinesAnnotation = eOperation.getEAnnotation(PivotConstantsInternal.REDEFINES_ANNOTATION_SOURCE);
			if (redefinesAnnotation != null) {
				for (EObject eReference : redefinesAnnotation.getReferences()) {
					if ((eReference != null) && converter.checkProxy(eReference)) {
						NamedElement redefinedOperation = converter.getCreated(NamedElement.class, eReference);
						if (redefinedOperation instanceof Operation) {
							asOperation.getRedefinedOperations().add((Operation)redefinedOperation);
						}
					}
				}
			}
			doSwitchAll(Type.class, ClassUtil.<Type>nullFree(asOperation.getRaisedExceptions()), eOperation.getEGenericExceptions());
			asOperation.setIsInvalidating(Boolean.valueOf(EcoreUtil.getAnnotation(eOperation, PivotConstants.OPERATION_ANNOTATION_SOURCE, PivotConstants.OPERATION_INVALIDATING_KEY)));
			Boolean isValidating = Boolean.valueOf(EcoreUtil.getAnnotation(eOperation, PivotConstants.OPERATION_ANNOTATION_SOURCE, PivotConstants.OPERATION_VALIDATING_KEY));
			asOperation.setIsValidating(isValidating);
			String precedenceString = EcoreUtil.getAnnotation(eOperation, PivotConstants.OPERATION_ANNOTATION_SOURCE, PivotConstants.OPERATION_PRECEDENCE_KEY);
			Precedence asPrecedence = null;
			if (precedenceString != null) {
				int index = precedenceString.indexOf("-");
				AssociativityKind associativityKind = AssociativityKind.get(precedenceString.substring(0, index));
				PrecedenceManager precedenceManager = environmentFactory.getPrecedenceManager();
				List<@NonNull Precedence> asPrecedences = precedenceManager.getPrecedences(precedenceString.substring(index+1));
				if (asPrecedences != null) {
					for (Precedence aPrecedence : asPrecedences) {
						if (associativityKind == aPrecedence.getAssociativity()) {
							asPrecedence = aPrecedence;
							break;
						}
					}
				}
			}
			asOperation.setPrecedence(asPrecedence);
		/*	if (asOperation instanceof Iteration) {
				Iteration asIteration = (Iteration)asOperation;
				org.eclipse.ocl.pivot.Package localOrphanPackage = Orphanage.getLocalOrphanPackage(PivotUtil.getContainingModel(asIteration));
			//	TemplateParameterization templateParameterization = TemplateParameterization.getTemplateParameterization(asIteration);
			//	int templateParameterCount = templateParameterization.size();
				String iteratorNames = EcoreUtil.getAnnotation(eOperation, PivotConstants.OPERATION_ANNOTATION_SOURCE, PivotConstants.OPERATION_ITERATORS_KEY);
				for (String iteratorName : iteratorNames.split(" ")) {
					int index = iteratorName.indexOf(":");
					String name = iteratorName.substring(0, index);
					Integer templateParameterNumber = Integer.valueOf(iteratorName.substring(index+1));
					NormalizedTemplateParameter type = Orphanage.getNormalizedTemplateParameter(localOrphanPackage, templateParameterNumber, null);
					Parameter asIterator = PivotUtil.createParameter(name, type, !isValidating);
					asIteration.getOwnedIterators().add(asIterator);
				}
				String resultName = EcoreUtil.getAnnotation(eOperation, PivotConstants.OPERATION_ANNOTATION_SOURCE, PivotConstants.OPERATION_RESULT_KEY);
				if (resultName != null) {
					Parameter asAccumulator = PivotUtil.createParameter(resultName, asIteration.getType(), asOperation.isIsRequired());
					asIteration.setOwnedAccumulator(asAccumulator);
				}
			} */
			return asOperation;
		}
	}

	@Override
	public Object caseEReference(EReference eReference) {
		assert eReference != null;
		//		Property pivotElement = converter.getCreated(Property.class, eObject);
		Property asProperty = caseEStructuralFeature(eReference);
		if (asProperty == oclInvalidProperty) {
			return this;
		}
		doSwitchAll(Property.class, ClassUtil.<Property>nullFree(asProperty.getKeys()), eReference.getEKeys());
		Property oppositeProperty = null;
		EReference eOpposite = eReference.getEOpposite();
		if (eOpposite != null) {
			oppositeProperty = converter.getCreated(Property.class, eOpposite);
			asProperty.setOpposite(oppositeProperty);
		}
		else {
			OppositePropertyDetails oppositePropertyDetails = OppositePropertyDetails.createFromEReference(eReference);
			if (oppositePropertyDetails != null) {
				standardLibrary.installOppositeProperty(asProperty, oppositePropertyDetails.getName(),
					oppositePropertyDetails.isOrdered(), oppositePropertyDetails.isUnique(),
					oppositePropertyDetails.getLower(), oppositePropertyDetails.getUpper());
			}
			else {
				standardLibrary.installImplicitOppositeProperty(asProperty);
			}
		}
		return asProperty;
	}

	@Override
	public @NonNull Property caseEStructuralFeature(EStructuralFeature eStructuralFeature) {
		assert eStructuralFeature != null;
		TypedElement pivotElement = caseETypedElement(eStructuralFeature);
		if (pivotElement == oclInvalidProperty) {
			return oclInvalidProperty;
		}
		Property asProperty = (Property)pivotElement;
		EAnnotation redefinesAnnotation = eStructuralFeature.getEAnnotation(PivotConstantsInternal.REDEFINES_ANNOTATION_SOURCE);
		if (redefinesAnnotation != null) {
			for (EObject eReference : redefinesAnnotation.getReferences()) {
				if ((eReference != null) && converter.checkProxy(eReference)) {
					Property redefinedProperty = converter.getCreated(Property.class, eReference);
					asProperty.getRedefinedProperties().add(redefinedProperty);
				}
			}
		}
		EObject eContainer = eStructuralFeature.eContainer();
		if (eContainer instanceof EAnnotation) {
			EAnnotation duplicatesAnnotation = (EAnnotation) eContainer;
			if (PivotConstantsInternal.DUPLICATES_ANNOTATION_SOURCE.equals(duplicatesAnnotation.getSource())) {
				EAnnotation eAnnotation = duplicatesAnnotation.getEAnnotation(eStructuralFeature.getName());
				if (eAnnotation != null) {
					String newLowerBound = null;
					Boolean newOrdered = null;
					Boolean newUnique = null;
					String newUpperBound = null;
					Type newType = null;
					boolean changedType = false;
					for (Map.Entry<String, String> detail : eAnnotation.getDetails()) {
						String key = detail.getKey();
						Object value = detail.getValue();
						if (value != null) {
							if ("lowerBound".equals(key)) {
								newLowerBound = value.toString();
								changedType = true;
							}
							else if ("ordered".equals(key)) {
								newOrdered = Boolean.valueOf(value.toString());
								changedType = true;
							}
							else  if ("unique".equals(key)) {
								newUnique = Boolean.valueOf(value.toString());
								changedType = true;
							}
							else if ("upperBound".equals(key)) {
								newUpperBound = value.toString();
								changedType = true;
							}
							else if ("eType".equals(key)) {
								String[] path = value.toString().split("::");
								EObject eRoot = EcoreUtil.getRootContainer(eStructuralFeature);
								int iSize = path.length;
								if ((iSize >= 2) && (eRoot instanceof EPackage)) {
									EPackage ePackage = (EPackage)eRoot;
									if (path[0].equals(ePackage.getName())) {
										for (int i = 1; (ePackage != null) && (i < iSize-1); i++) {
											ePackage = NameUtil.getENamedElement(ePackage.getESubpackages(), path[i]);
										}
										if (ePackage != null) {
											EClassifier eClassifier = NameUtil.getENamedElement(ePackage.getEClassifiers(), path[iSize-1]);
											if (eClassifier != null) {
												newType = converter.getASType(eClassifier);
												changedType = true;
											}
										}
									}
								}
							}
						}
					}
					if (changedType) {
						IntegerValue oldLowerValue;
						boolean oldOrdered;
						boolean oldUnique;
						UnlimitedNaturalValue oldUpperValue;
						Type oldType = asProperty.getType();
						if (oldType instanceof CollectionType) {
							CollectionType oldCollectionType = (CollectionType)oldType;
							oldType = oldCollectionType.getElementType();
							oldLowerValue = oldCollectionType.getLowerValue();
							oldOrdered = oldCollectionType.isOrdered();
							oldUnique = oldCollectionType.isUnique();
							oldUpperValue = oldCollectionType.getUpperValue();
						}
						else {
							oldLowerValue = asProperty.isIsRequired() ? ValueUtil.ONE_VALUE : ValueUtil.ZERO_VALUE;
							oldOrdered = false;
							oldUnique = false;
							oldUpperValue = ValueUtil.UNLIMITED_ONE_VALUE;
						}
						boolean isOrdered = newOrdered != null ? newOrdered.booleanValue() : oldOrdered;
						IntegerValue lowerValue = newLowerBound != null ? ValueUtil.integerValueOf(newLowerBound) : oldLowerValue;
						boolean isUnique = newUnique != null ? newUnique.booleanValue() : oldUnique;
						UnlimitedNaturalValue upperValue = newUpperBound != null ? ValueUtil.unlimitedNaturalValueOf(newUpperBound) : oldUpperValue;
						Type type = newType != null ? newType : oldType;
						boolean isRequired;
						Type pivotType;
						if (type != null) {
							pivotType = type;
							if (upperValue.equals(ValueUtil.UNLIMITED_ONE_VALUE)) {
								isRequired = lowerValue.equals(ValueUtil.ONE_VALUE);
							}
							else {
								isRequired = true;
								CollectionTypeId genericCollectionTypeId = IdManager.getCollectionTypeId(isOrdered, isUnique);
								CollectionTypeArguments typeArguments = standardLibrary.createCollectionTypeArguments(genericCollectionTypeId, pivotType, false, lowerValue, upperValue);
								pivotType = standardLibrary.getCollectionType(typeArguments);
							}
						}
						else {
							isRequired = false;
							pivotType = standardLibrary.getOclVoidType();
						}
						asProperty.setType(pivotType);
						asProperty.setIsRequired(isRequired);
					}
				}
			}
		}
		//			Object boxedDefaultValue = null;
		String defaultValueLiteral = null;
		if (eStructuralFeature.eIsSet(EcorePackage.Literals.ESTRUCTURAL_FEATURE__DEFAULT_VALUE_LITERAL)) {
			defaultValueLiteral = eStructuralFeature.getDefaultValueLiteral();
			/*				EClassifier eType = eObject.getEType();
				if (eType instanceof EEnum) {
					EEnum eEnum = (EEnum)eType;
					EEnumLiteral unboxedValue = eEnum.getEEnumLiteral(defaultValueLiteral);
					if (unboxedValue != null) {
						boxedDefaultValue = metamodelManager.getPivotOfEcore(EnumerationLiteral.class, unboxedValue);
					}
					else {
//						converter.addError("Unknown enumeration literal");
					}
				}
				else if (eType instanceof EDataType) {
					EDataType eDataType = (EDataType)eType;
					EPackage ePackage = eDataType.getEPackage();
					if (PivotPackage.eNS_URI.equals(ePackage.getNsURI()) && !(ePackage instanceof PivotPackage)) {	// Occurs when ConstraintMerger using dynamic Pivot
						ePackage = PivotPackage.eINSTANCE;
						eDataType = (EDataType) ePackage.getEClassifier(eDataType.getName());
					}
					EFactory eFactoryInstance = ePackage.getEFactoryInstance();
					boxedDefaultValue = eFactoryInstance.createFromString(eDataType, defaultValueLiteral);
				}
				else {
					URI uri = URI.createURI(defaultValueLiteral);
					EObject defaultEObject = metamodelManager.getExternalResourceSet().getEObject(uri, false);
					if (defaultEObject instanceof Element) {
						boxedDefaultValue = defaultEObject;
					}
					else {
						boxedDefaultValue = defaultEObject;
					}
				} */
		}
		asProperty.setDefaultValueString(defaultValueLiteral);
		return asProperty;
	}

	@Override
	public @NonNull TypedElement caseETypedElement(ETypedElement eTypedElement) {
		assert eTypedElement != null;
		TypedElement pivotElement = converter.getCreated(TypedElement.class, eTypedElement);
		if (pivotElement == null) {
			return getOclInvalidProperty();
		}
		boolean isRequired = false;
		Type pivotType = null;
		EGenericType eType = eTypedElement.getEGenericType();
		if (eType != null) {
			assert !eType.eIsProxy();								// eGenericType can not be a proxy
			EClassifier eClassifier = eType.getEClassifier();		// testStandaloneExecution_validate_BadEcore_filePath has a proxy
			int lower = eTypedElement.getLowerBound();
			int upper = eTypedElement.getUpperBound();
			if ((lower == 0) && (upper == -1) && converter.isEntryClass(eClassifier)) {
				assert eClassifier != null;
				String isMapOfEntry = EcoreUtil.getAnnotation(eTypedElement, PivotConstants.COLLECTION_ANNOTATION_SOURCE, PivotConstants.AGGREGATE_MAP_OF_ENTRY);
				isRequired = (isMapOfEntry == null) || Boolean.FALSE.toString().equals(isMapOfEntry);
				// XXX diagnose ordered / !unique
				EntryType entryType = converter.getCreated(EntryType.class, eType);
				assert entryType != null;
				if (eClassifier != OCLstdlibPackage.Literals.ENTRY) {
					pivotType = standardLibrary.getMapOfEntryType(entryType);
				}
				else {
					MapTypeArguments typeArguments = standardLibrary.createMapTypeArguments(entryType.getKeyType(), entryType.isKeysAreNullFree(), entryType.getValueType(), entryType.isValuesAreNullFree());
					pivotType = standardLibrary.getMapType(typeArguments);
				}
			}
			else {
				pivotType = converter.getASType(eType);			// May be null for proxy
				if (pivotType != null) {
					pivotType = converter.getNormalizedType(pivotType);
					assert pivotType != null;
					if (upper == 1) {
						if (lower == 0) {
							if (converter.cannotBeOptional(eTypedElement)) {
								lower = 1;
								Ecore2AS.NOT_OPTIONAL.println(NameUtil.qualifiedNameFor(eTypedElement) + " converted to not-optional");
							}
							else {
								if (eClassifier instanceof EDataType) {
									Class<?> instanceClass = eClassifier.getInstanceClass();
									if ((instanceClass == Boolean.class) && (pivotType.getESObject() == EcorePackage.Literals.EBOOLEAN_OBJECT)) {
										pivotType = standardLibrary.getBooleanType();		// Correct Ecore's BooleanObject but not UML's BooleanObject
									}
								}
							}
						}
						isRequired = lower == 1;
					}
					else {
						isRequired = true;
						if (converter.isEntryClass(eClassifier) && (lower == 0) && (upper != -1)) {
							Iterable<@NonNull Property> ownedProperties = PivotUtil.getOwnedProperties((org.eclipse.ocl.pivot.Class)pivotType);
							Property keyProperty1 = NameUtil.getNameable(ownedProperties, PivotConstants.ENTRY_KEY_NAME);
							Property valueProperty1 = NameUtil.getNameable(ownedProperties, PivotConstants.ENTRY_VALUE_NAME);
							Property keyProperty2 = ClassUtil.requireNonNull(keyProperty1);
							Property valueProperty2 = ClassUtil.requireNonNull(valueProperty1);
							if (keyProperty2.getType() == null) {
								return getOclInvalidProperty();			// Retry later once type defined
							}
							if (valueProperty2.getType() == null) {
								return getOclInvalidProperty();			// Retry later once type defined
							}
							pivotType = standardLibrary.getMapOfEntryType((EntryType)pivotType);
						}
						else {
							boolean isNullFree = Ecore2AS.isNullFree(eTypedElement);
							boolean isOrdered = eTypedElement.isOrdered();
							boolean isUnique = eTypedElement.isUnique();
							IntegerValue lowerValue = ValueUtil.integerValueOf(lower);
							UnlimitedNaturalValue upperValue;
							if (upper == -1) {
								upperValue = ValueUtil.UNLIMITED_VALUE;
							}
							else if (upper == -2) {
								upperValue = ValueUtil.UNSPECIFIED_VALUE;
							}
							else {
								upperValue = (UnlimitedNaturalValue)ValueUtil.integerValueOf(upper);
							}

							pivotType = converter.getNormalizedType(pivotType);
							assert pivotType != null;
							CollectionTypeId genericCollectionTypeId = IdManager.getCollectionTypeId(isOrdered, isUnique);
							CollectionTypeArguments typeArguments = standardLibrary.createCollectionTypeArguments(genericCollectionTypeId, pivotType, isNullFree, lowerValue, upperValue);
							pivotType = standardLibrary.getCollectionType(typeArguments);
						}
					}
				}
			}
		}
		if (pivotType == null) {
			pivotType = standardLibrary.getOclVoidType();
		}
	//	pivotType =pivotType
		pivotElement.setType(pivotType);
		pivotElement.setIsRequired(isRequired);
		return pivotElement;
	}

	/**
	 * @since 1.17
	 */
	protected void doCompareToOperation(@NonNull DataType pivotElement, @NonNull EDataType eDataType) {
		Class<?> instanceClass = eDataType.getInstanceClass();
		if (instanceClass != null) {
			try {
				Method declaredMethod = instanceClass.getDeclaredMethod("compareTo", instanceClass);
				if (declaredMethod != null) {
					Operation operation = PivotFactory.eINSTANCE.createOperation();
					operation.setName(LibraryConstants.COMPARE_TO);
					operation.setImplementation(new JavaCompareToOperation(declaredMethod));
					Parameter parameter = PivotFactory.eINSTANCE.createParameter();
					parameter.setName("that");
					parameter.setType(standardLibrary.getOclSelfType());
					operation.getOwnedParameters().add(parameter);
					operation.setType(standardLibrary.getIntegerType());
					pivotElement.getOwnedOperations().add(operation);
					pivotElement.getSuperClasses().add(standardLibrary.getOclComparableType());
				}
			} catch (Exception e) {
			}
		}
	}

	public Object doInPackageSwitch(EObject eObject) {
		int classifierID = eObject.eClass().getClassifierID();
		return doSwitch(classifierID, eObject);
	}

	public <T extends Element> void doSwitchAll(Class<T> pivotClass, Collection<T> pivotElements, List<? extends EObject> eObjects) {
		@SuppressWarnings("null") @NonNull Class<T> pivotClass2 = pivotClass;
		for (EObject eObject : eObjects) {
			if ((eObject != null) && converter.checkProxy(eObject)) {
				T pivotElement = converter.getASElement(pivotClass2, eObject);
				if (pivotElement != null) {
					pivotElements.add(pivotElement);
				}
			}
		}
	}

	/**
	 * Return the regular Pivot Map type from its synthetic representation as an EntryClass-EAnnotated EClass.
	 *
	 * @since 1.7
	 *
	protected @Nullable Type getEcoreOnlyEntryClassMapType(@NonNull EClass eClass) {
		EStructuralFeature keyFeature = eClass.getEStructuralFeature(PivotConstants.ENTRY_KEY_NAME);
		EStructuralFeature valueFeature = eClass.getEStructuralFeature(PivotConstants.ENTRY_VALUE_NAME);
		if (keyFeature == null) {
			converter.error("Missing 'key' feature for map '" + eClass.getName() + "");
		}
		else if (valueFeature == null) {
			converter.error("Missing 'value' feature for map '" + eClass.getName() + "");
		}
		else {
			EGenericType keyGenericType = keyFeature.getEGenericType();
			EGenericType valueGenericType = valueFeature.getEGenericType();
			if (keyGenericType == null) {
				converter.error("No 'key' EGenericType for map '" + eClass.getName() + "");
			}
			else if (valueGenericType == null) {
				converter.error("No 'value' EGenericType for map '" + eClass.getName() + "");
			}
			else {
			//	Map<@NonNull String, @NonNull Type> resolvedSpecializations = new HashMap<>();
				Type keyType = converter.resolveType(/ *resolvedSpecializations,* / keyGenericType);
				Type valueType = converter.resolveType(/ *resolvedSpecializations,* / valueGenericType);
				if ((keyType != null) && (valueType != null)) {
					boolean keysAreNullFree = keyFeature.isRequired();
					boolean valuesAreNullFree = valueFeature.isRequired();
					MapTypeArguments typeArguments = standardLibrary.createMapTypeArguments(keyType, keysAreNullFree, valueType, valuesAreNullFree);
					return standardLibrary.getMapType(typeArguments);
				}
			}
		}
		return null;
	} */

	private @NonNull TypedElement getOclInvalidProperty() {
		Property oclInvalidProperty2 = this.oclInvalidProperty;
		if (oclInvalidProperty2 == null) {
			this.oclInvalidProperty = oclInvalidProperty2 = standardLibrary.getOclInvalidProperty();
		}
		return oclInvalidProperty2;
	}
}