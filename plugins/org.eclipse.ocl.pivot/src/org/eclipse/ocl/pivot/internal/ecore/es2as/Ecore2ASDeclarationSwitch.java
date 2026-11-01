/*******************************************************************************
 * Copyright (c) 2010, 2026 Willink Transformations and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v2.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/epl-v20.html
 *
 * Contributors:
 *   E.D.Willink - initial API and implementation
 *   E.D.Willink (Obeo) - Bug 416287 - tuple-valued constraints
 *   E.D.Willink (CEA List) - Bug 424057 - UML 2.5 CG
 *******************************************************************************/
package org.eclipse.ocl.pivot.internal.ecore.es2as;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.emf.common.util.EMap;
import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EGenericType;
import org.eclipse.emf.ecore.EModelElement;
import org.eclipse.emf.ecore.ENamedElement;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EOperation;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EParameter;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.ETypeParameter;
import org.eclipse.emf.ecore.ETypedElement;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.impl.EStringToStringMapEntryImpl;
import org.eclipse.emf.ecore.util.EcoreSwitch;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.ecore.xmi.XMIException;
import org.eclipse.emf.ecore.xmi.impl.EMOFExtendedMetaData;
import org.eclipse.jdt.annotation.NonNull;
import org.eclipse.jdt.annotation.Nullable;
import org.eclipse.ocl.common.OCLCommon;
import org.eclipse.ocl.pivot.Annotation;
import org.eclipse.ocl.pivot.AnyType;
import org.eclipse.ocl.pivot.BagType;
import org.eclipse.ocl.pivot.BooleanType;
import org.eclipse.ocl.pivot.CollectionType;
import org.eclipse.ocl.pivot.Comment;
import org.eclipse.ocl.pivot.CompleteClass;
import org.eclipse.ocl.pivot.CompleteModel;
import org.eclipse.ocl.pivot.Constraint;
import org.eclipse.ocl.pivot.DataType;
import org.eclipse.ocl.pivot.Detail;
import org.eclipse.ocl.pivot.Element;
import org.eclipse.ocl.pivot.Enumeration;
import org.eclipse.ocl.pivot.EnumerationLiteral;
import org.eclipse.ocl.pivot.ExpressionInOCL;
import org.eclipse.ocl.pivot.InvalidType;
import org.eclipse.ocl.pivot.Iteration;
import org.eclipse.ocl.pivot.LanguageExpression;
import org.eclipse.ocl.pivot.Library;
import org.eclipse.ocl.pivot.MapType;
import org.eclipse.ocl.pivot.Model;
import org.eclipse.ocl.pivot.NamedElement;
import org.eclipse.ocl.pivot.Operation;
import org.eclipse.ocl.pivot.OrderedSetType;
import org.eclipse.ocl.pivot.Parameter;
import org.eclipse.ocl.pivot.ParameterVariable;
import org.eclipse.ocl.pivot.PivotFactory;
import org.eclipse.ocl.pivot.PivotPackage;
import org.eclipse.ocl.pivot.PrimitiveType;
import org.eclipse.ocl.pivot.Property;
import org.eclipse.ocl.pivot.SelfType;
import org.eclipse.ocl.pivot.SequenceType;
import org.eclipse.ocl.pivot.SetType;
import org.eclipse.ocl.pivot.Stereotype;
import org.eclipse.ocl.pivot.TemplateParameter;
import org.eclipse.ocl.pivot.TemplateableElement;
import org.eclipse.ocl.pivot.TypedElement;
import org.eclipse.ocl.pivot.VoidType;
import org.eclipse.ocl.pivot.WildcardType;
import org.eclipse.ocl.pivot.ids.TypeId;
import org.eclipse.ocl.pivot.internal.CompleteModelImpl;
import org.eclipse.ocl.pivot.internal.ConstraintImpl;
import org.eclipse.ocl.pivot.internal.PrimitiveCompletePackageImpl;
import org.eclipse.ocl.pivot.internal.delegate.DelegateInstaller;
import org.eclipse.ocl.pivot.internal.ecore.annotations.EAnnotationConverter;
import org.eclipse.ocl.pivot.internal.library.CompleteStandardLibrary;
import org.eclipse.ocl.pivot.internal.utilities.PivotConstantsInternal;
import org.eclipse.ocl.pivot.internal.utilities.Technology;
import org.eclipse.ocl.pivot.util.DerivedConstants;
import org.eclipse.ocl.pivot.utilities.ClassUtil;
import org.eclipse.ocl.pivot.utilities.EnvironmentFactory;
import org.eclipse.ocl.pivot.utilities.NameUtil;
import org.eclipse.ocl.pivot.utilities.PivotConstants;
import org.eclipse.ocl.pivot.utilities.PivotUtil;
import org.eclipse.ocl.pivot.values.IntegerValue;
import org.eclipse.ocl.pivot.values.RealValue;
import org.eclipse.ocl.pivot.values.UnlimitedNaturalValue;

/**
 * @since 7.0
 */
public class Ecore2ASDeclarationSwitch extends EcoreSwitch<Object> implements External2ASDeclarationSwitch
{
	protected final @NonNull AbstractExternal2AS converter;
	protected final @NonNull EnvironmentFactory environmentFactory;
	protected final @NonNull Technology technology;

	private @NonNull Map<@NonNull ENamedElement, @NonNull List<@NonNull WildcardType>> eTemplateableElement2wildcards = new HashMap<>();

	public Ecore2ASDeclarationSwitch(@NonNull AbstractExternal2AS converter) {
		this.converter = converter;
		this.environmentFactory = converter.getEnvironmentFactory();
		this.technology = environmentFactory.getTechnology();
	}

	@Override
	public Object caseEAnnotation(EAnnotation eObject) {
		assert eObject != null;
		EAnnotationConverter eAnnotationConverter = EAnnotationConverter.getEAnnotationConverter(eObject);
		Annotation asAnnotation = eAnnotationConverter.createAnnotation(converter, eObject);
		if (asAnnotation != null) {
			String source = eObject.getSource();
			EMap<String, String> details = eObject.getDetails();
			assert details != null;
			asAnnotation.setName(source);
			converter.addMapping(eObject, asAnnotation);
			copyAnnotatedElement(asAnnotation, eObject);
			doSwitchAll(asAnnotation.getOwnedContents(), eObject.getContents(), null);
			if (details.size() > 0) {
				List<Detail> asDetails = asAnnotation.getOwnedDetails();
				for (Map.Entry<String, String> entry : details) {
					assert entry != null;
					Detail asDetail = eAnnotationConverter.convertEDetail(entry);
					if (asDetail != null) {
						asDetails.add(asDetail);	// FIXME refreshList
					}
				}
			}
			if (!eObject.getReferences().isEmpty()) {
				converter.queueReference(eObject);
			}
		}
		return asAnnotation;
	}

	@Override
	public Object caseEAttribute(EAttribute eObject) {
		assert eObject != null;
		Property pivotElement = converter.refreshElement(Property.class, PivotPackage.Literals.PROPERTY, eObject);
		copyStructuralFeature(pivotElement, eObject);
		pivotElement.setIsID(eObject.isID());
		return pivotElement;
	}

	/**
	 * @since 7.0
	 */
	@Override
	public Object caseEClass(EClass eClass) {
		assert eClass != null;
		String newName = technology.getOriginalName(eClass);
		org.eclipse.ocl.pivot.Class pivotElement;
		if (technology.isStereotype(environmentFactory, eClass)) {
			pivotElement = converter.refreshElement(Stereotype.class, PivotPackage.Literals.STEREOTYPE, eClass);
		}
		else if (TypeId.BAG_NAME.equals(newName)) {
			pivotElement = converter.refreshElement(BagType.class, PivotPackage.Literals.BAG_TYPE, eClass);
		}
		else if (TypeId.COLLECTION_NAME.equals(newName)) {
			pivotElement = converter.refreshElement(CollectionType.class, PivotPackage.Literals.COLLECTION_TYPE, eClass);
		}
	//	else if (TypeId.INTEGER.equals(newName)) {
	//		pivotElement = converter.refreshElement(PrimitiveType.class, PivotPackage.Literals.PRIMITIVE_TYPE, eClass);
	//	}
		else if (TypeId.MAP_NAME.equals(newName)) {
			pivotElement = converter.refreshElement(MapType.class, PivotPackage.Literals.MAP_TYPE, eClass);
		}
		else if (TypeId.OCL_ANY_NAME.equals(newName)) {
			pivotElement = converter.refreshElement(AnyType.class, PivotPackage.Literals.ANY_TYPE, eClass);
		}
		else if (TypeId.OCL_INVALID_NAME.equals(newName)) {
			pivotElement = converter.refreshElement(InvalidType.class, PivotPackage.Literals.INVALID_TYPE, eClass);
		}
		else if (TypeId.OCL_SELF_NAME.equals(newName)) {
			pivotElement = converter.refreshElement(SelfType.class, PivotPackage.Literals.SELF_TYPE, eClass);
		}
		else if (TypeId.OCL_VOID_NAME.equals(newName)) {
			pivotElement = converter.refreshElement(VoidType.class, PivotPackage.Literals.VOID_TYPE, eClass);
		}
		else if (TypeId.ORDERED_COLLECTION_NAME.equals(newName)) {
			pivotElement = converter.refreshElement(CollectionType.class, PivotPackage.Literals.COLLECTION_TYPE, eClass);
		}
		else if (TypeId.ORDERED_SET_NAME.equals(newName)) {
			pivotElement = converter.refreshElement(OrderedSetType.class, PivotPackage.Literals.ORDERED_SET_TYPE, eClass);
		}
	//	else if (TypeId.REAL.equals(newName)) {
	//		pivotElement = converter.refreshElement(PrimitiveType.class, PivotPackage.Literals.PRIMITIVE_TYPE, eClass);
	//	}
		else if (TypeId.SEQUENCE_NAME.equals(newName)) {
			pivotElement = converter.refreshElement(SequenceType.class, PivotPackage.Literals.SEQUENCE_TYPE, eClass);
		}
		else if (TypeId.SET_NAME.equals(newName)) {
			pivotElement = converter.refreshElement(SetType.class, PivotPackage.Literals.SET_TYPE, eClass);
		}
		else if (TypeId.UNIQUE_COLLECTION_NAME.equals(newName)) {
			pivotElement = converter.refreshElement(CollectionType.class, PivotPackage.Literals.COLLECTION_TYPE, eClass);
		}
		else {
			pivotElement = converter.refreshElement(org.eclipse.ocl.pivot.Class.class, PivotPackage.Literals.CLASS, eClass);
		}
		String oldName = pivotElement.getName();
		boolean nameChange = (oldName != newName) || ((oldName != null) && !oldName.equals(newName));
		if (nameChange) {
			org.eclipse.ocl.pivot.Package parentPackage = pivotElement.getOwningPackage();
			if (parentPackage != null) {
				parentPackage.getOwnedClasses().remove(pivotElement);
			}
		}
		EAnnotation duplicatesAnnotation = eClass.getEAnnotation(PivotConstantsInternal.DUPLICATES_ANNOTATION_SOURCE);
		@SuppressWarnings("unused") EAnnotation redefinesAnnotation = eClass.getEAnnotation(PivotConstantsInternal.REDEFINES_ANNOTATION_SOURCE);
		copyClassifier(pivotElement, eClass);
		pivotElement.setIsAbstract(eClass.isAbstract());
		pivotElement.setIsInterface(eClass.isInterface());
		doSwitchAll(eClass.getEGenericSuperTypes());
		List<Operation> pivotOperations = pivotElement.getOwnedOperations();
		List<Constraint> pivotInvariants = pivotElement.getOwnedInvariants();
		convertEOperations(eClass.getEOperations(), pivotOperations, pivotInvariants);
		List<Property> pivotProperties = pivotElement.getOwnedProperties();
		doSwitchAll(pivotProperties, eClass.getEStructuralFeatures(), null);
		if (duplicatesAnnotation != null) {
			for (EObject eContent : duplicatesAnnotation.getContents()) {
				if (eContent instanceof EOperation) {
					if (converter.isInvariant((EOperation) eContent)) {
						Constraint pivotInvariant = (Constraint) doSwitch(eContent);
						pivotInvariants.add(pivotInvariant);
					}
					else {
						Operation pivotOperation = (Operation) doSwitch(eContent);
						pivotOperations.add(pivotOperation);
					}
					converter.queueReference(eContent);				// For redefinition
				}
				else if (eContent instanceof EStructuralFeature) {
					Property pivotProperty = (Property) doSwitch(eContent);
					pivotProperties.add(pivotProperty);
					converter.queueReference(eContent);				// For redefinition
				}
				else if (eContent instanceof EAnnotation) {
				}
				else {
					converter.error("Unsupported duplicate " + eContent.eClass().getName());
				}
			}
		}
		List<@NonNull WildcardType> wildcards = popWildcards(eClass);
		PivotUtil.refreshList(pivotElement.getOwnedWildcards(), true, wildcards);
		converter.queueReference(eClass);				// For superclasses
		return pivotElement;
	}

	@Override
	public Object caseEDataType(EDataType eDataType) {
		assert eDataType != null;
		Class<?> instanceClass = eDataType.getInstanceClass();
		String newName = technology.getOriginalName(eDataType);
		boolean isBoolean = false;
		boolean isPrimitive = false;
		if (TypeId.BOOLEAN_NAME.equals(newName) && ((instanceClass == Boolean.class) || (instanceClass == boolean.class))) {
			isBoolean = true;
			isPrimitive = true;
		}
		else if (TypeId.INTEGER_NAME.equals(newName) && ((instanceClass == IntegerValue.class)
				|| (instanceClass == Number.class) || (instanceClass == BigInteger.class)
				|| (instanceClass == Long.class) || (instanceClass == long.class)
				|| (instanceClass == Integer.class) || (instanceClass == int.class)
				|| (instanceClass == Short.class) || (instanceClass == short.class)
				|| (instanceClass == Byte.class) || (instanceClass == byte.class))) {
			isPrimitive = true;
		}
		else if (TypeId.REAL_NAME.equals(newName) && ((instanceClass == RealValue.class)
				|| (instanceClass == Number.class) || (instanceClass == BigDecimal.class)
				|| (instanceClass == Double.class) || (instanceClass == double.class)
				|| (instanceClass == Float.class) || (instanceClass == float.class))) {
			isPrimitive = true;
		}
		else if (TypeId.STRING_NAME.equals(newName) && (instanceClass == String.class)) {
			isPrimitive = true;
		}
		else if (TypeId.UNLIMITED_NATURAL_NAME.equals(newName) && ((instanceClass == UnlimitedNaturalValue.class)
				|| (instanceClass == Number.class) || (instanceClass == BigInteger.class)
				|| (instanceClass == Long.class) || (instanceClass == long.class)
				|| (instanceClass == Integer.class) || (instanceClass == int.class)
				|| (instanceClass == Short.class) || (instanceClass == short.class)
				|| (instanceClass == Byte.class) || (instanceClass == byte.class))) {
			isPrimitive = true;
		}
		DataType pivotElement;
		if (isBoolean) {
			pivotElement = converter.refreshElement(BooleanType.class, PivotPackage.Literals.BOOLEAN_TYPE, eDataType);
		}
		else if (isPrimitive) {
			pivotElement = converter.refreshElement(PrimitiveType.class, PivotPackage.Literals.PRIMITIVE_TYPE, eDataType);
		}
		else {
			pivotElement = converter.refreshElement(DataType.class, PivotPackage.Literals.DATA_TYPE, eDataType);
		}
		String oldName = pivotElement.getName();
		boolean nameChange = (oldName != newName) || ((oldName != null) && !oldName.equals(newName));
		if (nameChange) {
			org.eclipse.ocl.pivot.Package parentPackage = pivotElement.getOwningPackage();
			if (parentPackage != null) {
				parentPackage.getOwnedClasses().remove(pivotElement);
			}
		}
		pivotElement.setName(newName);
		copyDataTypeOrEnum(pivotElement, eDataType);
		if (isPrimitive) {
			CompleteModel completeModel = environmentFactory.getCompleteModel();
			PrimitiveCompletePackageImpl primitiveCompletePackage = ((CompleteModelImpl)completeModel).getPrimitiveCompletePackage();
			CompleteClass completeClass = primitiveCompletePackage.getCompleteClass(pivotElement);
			if (!completeClass.getPartialClasses().contains(pivotElement)) {
				completeClass.addClass(pivotElement);
			}
		}
		else if (instanceClass != null) {
			try {
				CompleteStandardLibrary standardLibrary = environmentFactory.getStandardLibrary();
				PrimitiveType behavioralClass = standardLibrary.basicGetBehavioralClass(instanceClass);
				if (behavioralClass == null) {
					instanceClass.getDeclaredMethod("compareTo", instanceClass);		// inline to avoid exception
				}
			} catch (Exception e) {
			}
			converter.queueReference(eDataType);			// Defer synthesis till supertypes resolved
		}
		return pivotElement;
	}

	@Override
	public Object caseEEnum(EEnum eObject) {
		@SuppressWarnings("null") @NonNull EEnum eObject2 = eObject;
		Enumeration pivotElement = converter.refreshElement(Enumeration.class, PivotPackage.Literals.ENUMERATION, eObject2);
		String oldName = pivotElement.getName();
		String newName = technology.getOriginalName(eObject2);
		boolean nameChange = (oldName != newName) || ((oldName != null) && !oldName.equals(newName));
		if (nameChange) {
			org.eclipse.ocl.pivot.Package parentPackage = pivotElement.getOwningPackage();
			if (parentPackage != null) {
				parentPackage.getOwnedClasses().remove(pivotElement);
			}
		}
		pivotElement.setName(newName);
		copyDataTypeOrEnum(pivotElement, eObject2);
		doSwitchAll(pivotElement.getOwnedLiterals(), eObject2.getELiterals(), null);
		return pivotElement;
	}

	@Override
	public Object caseEEnumLiteral(EEnumLiteral eEnumLiteral) {
		@SuppressWarnings("null") @NonNull EEnumLiteral eEnumLiteral2 = eEnumLiteral;
		EnumerationLiteral pivotElement = converter.refreshElement(EnumerationLiteral.class, PivotPackage.Literals.ENUMERATION_LITERAL, eEnumLiteral2);
		copyNamedElement(pivotElement, eEnumLiteral2);
		copyAnnotatedElement(pivotElement, eEnumLiteral2);
		if (eEnumLiteral2.eIsSet(EcorePackage.Literals.EENUM_LITERAL__LITERAL)) {
			pivotElement.setLiteral(eEnumLiteral2.getLiteral());
		}
		else {
			pivotElement.eUnset(PivotPackage.Literals.ENUMERATION_LITERAL__LITERAL);
		}
		if (eEnumLiteral2.eIsSet(EcorePackage.Literals.EENUM_LITERAL__VALUE)) {
			pivotElement.setValue(BigInteger.valueOf(eEnumLiteral2.getValue()));
		}
		else {
			pivotElement.eUnset(PivotPackage.Literals.ENUMERATION_LITERAL__VALUE);
		}
		//			String literal = basicGet(eObject, EcorePackage.Literals.EENUM_LITERAL__LITERAL, String.class);
		//			Enumerator instance = eEnumLiteral.getInstance();
		//			if (literal != null) {
		/*				AnnotationCS csAnnotation = PivotFactory.eINSTANCE.createAnnotationCS();
				csAnnotation.setIdSource(EcorePackage.eNS_URI);
				DetailCS csDetail = PivotFactory.eINSTANCE.createDetailCS();
				csDetail.setIdName("literal");
				copyDetailLines(csDetail.getValue(), literal);
				csAnnotation.getDetails().add(csDetail);
				pivotElement.getAnnotations().add(csAnnotation); */
		//			}
		return pivotElement;
	}

	@Override
	public Object caseEGenericType(EGenericType eObject) {
		EClassifier eClassifier = eObject.getEClassifier();
		if (!converter.isEcoreOnlyEntryClass(eClassifier)) {
			doSwitchAll(eObject.getETypeArguments());
			converter.addGenericType(eObject);		// Wait till all unspecialized types converted
		}
		if (eObject.getETypeArguments().isEmpty() && (eClassifier == null)
		 && (eObject.getETypeParameter() == null) && (eObject.getERawType() == EcorePackage.Literals.EJAVA_OBJECT)) {
			ENamedElement eTemplatableElement = Ecore2AS.getContainingETemplateableElement(eObject);
			List<@NonNull WildcardType> wildcards = eTemplateableElement2wildcards.get(eTemplatableElement);
			if (wildcards == null) {
				wildcards = new ArrayList<>();
				eTemplateableElement2wildcards.put(eTemplatableElement, wildcards);
			}
			WildcardType wildcardType = PivotFactory.eINSTANCE.createWildcardType();
			wildcardType.setName(PivotConstants.WILDCARD_NAME + wildcards.size());
			wildcards.add(wildcardType);
			converter.addMapping(eObject, wildcardType);
			return wildcardType;
		}
		return true;
	}

	@Override
	public Object caseEOperation(EOperation eObject) {
		@SuppressWarnings("null") @NonNull EOperation eOperation = eObject;
		if (converter.isInvariant(eOperation)) {
			return convertEOperation2Constraint(eOperation);
		}
		else {
			return convertEOperation2Operation(eOperation);
		}
	}

	@Override
	public Object caseEPackage(EPackage ePackage) {
		assert eTemplateableElement2wildcards.isEmpty() : "No wildcards should be lying around";
		assert ePackage != null;;
		org.eclipse.ocl.pivot.Package pivotElement;
		if (PivotUtil.isLibrary(ePackage)) {				// has http://www.eclipse.org/OCL/ASLibrary EAnnotation
			pivotElement = converter.refreshElement(Library.class, PivotPackage.Literals.LIBRARY, ePackage);
		}
		else {
			pivotElement = converter.refreshElement(org.eclipse.ocl.pivot.Package.class, PivotPackage.Literals.PACKAGE, ePackage);
		}
		String oldName = pivotElement.getName();
		String newName = technology.getOriginalName(ePackage);
		//		if (newName == null) {
		//			newName = "anon_" + Integer.toHexString(System.identityHashCode(eObject2));
		//			logger.error("Anonymous package named as '" + newName + "'");
		//		}
		String oldNsURI = pivotElement.getURI();
		String newNsURI = ePackage.getNsURI();
		boolean nameChange = (oldName != newName) || ((oldName != null) && !oldName.equals(newName));
		boolean nsURIChange = (oldNsURI != newNsURI) || ((oldNsURI != null) && !oldNsURI.equals(newNsURI));
		if (nameChange || nsURIChange) {
			EObject eContainer = pivotElement.eContainer();
			if (eContainer instanceof Model) {
				((Model)eContainer).getOwnedPackages().remove(pivotElement);
			}
			else if (eContainer instanceof org.eclipse.ocl.pivot.Package) {
				((org.eclipse.ocl.pivot.Package)eContainer).getOwnedPackages().remove(pivotElement);
			}
		}
		pivotElement.setName(newName);
		if (ePackage.eIsSet(EcorePackage.Literals.EPACKAGE__NS_URI)) {
		//	RootPackageId metamodel = technology.getMetamodelId(environmentFactory, ePackage);
		//	PackageId packageId = IdManager.getPackageId(ePackage);
		//	if (metamodel != null) {
		//		((PackageImpl)pivotElement).setPackageId(packageId);
		//	}
		//	else {		// Seems like this should be better, but interacts with perhaps inconsistently shared $uml$ metamodel name
		//		((PackageImpl)pivotElement).setPackageId(IdManager.getPackageId(ePackage));
		//	}
			pivotElement.setURI(ePackage.getNsURI());
		}
		else {
			pivotElement.setURI(null);
		}
		if (ePackage.eIsSet(EcorePackage.Literals.EPACKAGE__NS_PREFIX)) {
			pivotElement.setNsPrefix(ePackage.getNsPrefix());
		}
		else {
			pivotElement.setNsPrefix(null);
		}
		if (!(ePackage.eContainer() instanceof EAnnotation)) {
//			String moniker = AS2Moniker.toString(pivotElement);
//			MonikerAliasAdapter adapter = MonikerAliasAdapter.getAdapter(ClassUtil.requireNonNull(ePackage.eResource()));
//			adapter.getAliasMap().put(ePackage, moniker);
		}
		converter.addMapping(ePackage, pivotElement);
		//		copyNamedElement(pivotElement, eObject2);
		copyAnnotatedElement(pivotElement, ePackage);
		doSwitchAll(pivotElement.getOwnedPackages(), ePackage.getESubpackages(), null);
		//		doSwitchAll(pivotElement.getOwnedClasses(), eObject2.getEClassifiers());
		List<org.eclipse.ocl.pivot.@NonNull Class> newList = new ArrayList<>();
		for (EClassifier eClassifier : ePackage.getEClassifiers()) {
			if (!converter.isEcoreOnlyEntryClass(eClassifier)) {
				@SuppressWarnings("null")
				org.eclipse.ocl.pivot.@NonNull Class pivotObject = (org.eclipse.ocl.pivot.Class) doSwitch(eClassifier);
				newList.add(pivotObject);
			}
		}
		PivotUtil.refreshList(pivotElement.getOwnedClasses(), true, newList);
		assert eTemplateableElement2wildcards.isEmpty() : "All wildcards should have been containerized";
		return pivotElement;
	}

	@Override
	public Object caseEParameter(EParameter eParameter) {
		assert eParameter != null;
		Parameter asParameter = converter.refreshElement(Parameter.class, PivotPackage.Literals.PARAMETER, eParameter);
		copyTypedElement(asParameter, eParameter);
		asParameter.setIsTypeof(Boolean.valueOf(EcoreUtil.getAnnotation(eParameter, PivotConstants.PARAMETER_ANNOTATION_SOURCE, PivotConstants.PARAMETER_ISTYPEOF_KEY)));
		return asParameter;
	}

	@Override
	public Object caseEReference(EReference eObject) {
		@SuppressWarnings("null") @NonNull EReference eObject2 = eObject;
		Property pivotElement = converter.refreshElement(Property.class, PivotPackage.Literals.PROPERTY, eObject2);
		EAnnotation oppositeRole = eObject2.getEAnnotation(EMOFExtendedMetaData.EMOF_PACKAGE_NS_URI_2_0);
		if (oppositeRole == null) {
			oppositeRole = eObject2.getEAnnotation(EMOFExtendedMetaData.EMOF_PROPERTY_OPPOSITE_ROLE_NAME_ANNOTATION_SOURCE);
		}
		copyStructuralFeature(pivotElement, eObject2);
		pivotElement.setIsComposite(eObject2.isContainment());
		pivotElement.setIsResolveProxies(eObject2.isResolveProxies());
		if ((eObject2.getEOpposite() != null)
				|| (oppositeRole != null)
				|| !eObject2.getEKeys().isEmpty()) {
			converter.queueReference(eObject2);	// Defer
		}
		return pivotElement;
	}

	@Override
	public Object caseETypeParameter(ETypeParameter eObject) {
		@SuppressWarnings("null") @NonNull ETypeParameter eObject2 = eObject;
		TemplateParameter pivotElement = converter.refreshElement(TemplateParameter.class, PivotPackage.Literals.TEMPLATE_PARAMETER, eObject2);
		converter.addMapping(eObject2, pivotElement);
		String name = technology.getOriginalName(eObject2);
		pivotElement.setName(name);
		//		TemplateParameter templateParameter = pivotElement.isTemplateParameter();
		//		if (templateParameter == null) {
		//			templateParameter = PivotFactory.eINSTANCE.createTemplateParameter();
		//			templateParameter.setOwnedParameteredElement(pivotElement);
		//		}
		List<EGenericType> eBounds = eObject2.getEBounds();
		if (!eBounds.isEmpty()) {
			doSwitchAll(eBounds);
			converter.queueETypeParameter(eObject2);
		}
		return pivotElement;
	}

	protected @NonNull Constraint convertEOperation2Constraint(@NonNull EOperation eOperation) {
		Constraint constraint = PivotFactory.eINSTANCE.createConstraint();
		constraint.setName(technology.getOriginalName(eOperation));
		constraint.setIsCallable(true);
		String value = null;
		EAnnotation eAnnotation = OCLCommon.getDelegateAnnotation(eOperation);
		if (eAnnotation == null) {
			eAnnotation = eOperation.getEAnnotation(DerivedConstants.UML2_GEN_MODEL_PACKAGE_2_0_NS_URI);
		}
		if (eAnnotation == null) {
			eAnnotation = eOperation.getEAnnotation(DerivedConstants.UML2_GEN_MODEL_PACKAGE_1_1_NS_URI);
		}
		if (eAnnotation != null) {
			value = eAnnotation.getDetails().get(PivotConstants.BODY_DETAIL);
		}
		ExpressionInOCL specification = PivotFactory.eINSTANCE.createExpressionInOCL();
		constraint.setOwnedSpecification(specification);		// TODO Change Constraint.ownedSpecification to optional
		if (value != null) {
		//	specification.setBody(value);
		}
		if (eAnnotation != null) {
			PivotUtil.setESObject(specification, eOperation);
		}
	//	List<@NonNull WildcardType> wildcards = popWildcards(eOperation);
	//	PivotUtil.refreshList(constraint.getOwnedWildcards(), wildcards);
		converter.addMapping(eOperation, constraint);
		copyAnnotatedElement(constraint, eOperation);
		return constraint;
	}

	protected @NonNull Operation convertEOperation2Operation(@NonNull EOperation eOperation) {
		List<EParameter> eParameters = eOperation.getEParameters();
		boolean hasRoleEAnnotation = false;
		if (eParameters.size() > 0) {
			EParameter eParameter = eParameters.get(0);
			hasRoleEAnnotation = EcoreUtil.getAnnotation(eParameter, PivotConstants.PARAMETER_ANNOTATION_SOURCE, PivotConstants.PARAMETER_ROLE_KEY) != null;
		}
		Operation asOperation;
		Iteration asIteration = null;
		if (hasRoleEAnnotation) {
			asOperation = asIteration = converter.refreshElement(Iteration.class, PivotPackage.Literals.ITERATION, eOperation);
		}
		else {
			asOperation = converter.refreshElement(Operation.class, PivotPackage.Literals.OPERATION, eOperation);
		}
		copyTypedElement(asOperation, eOperation);
		for (EParameter eParameter : eParameters) {
			Parameter asParameter = (Parameter)doInPackageSwitch(eParameter);
			if (asIteration != null) {
				String role = EcoreUtil.getAnnotation(eParameter, PivotConstants.PARAMETER_ANNOTATION_SOURCE, PivotConstants.PARAMETER_ROLE_KEY);
				if (PivotConstants.PARAMETER_ROLE_ACCUMULATOR.equals(role)) {
					asIteration.setOwnedAccumulator(asParameter);
					continue;
				}
				else if (PivotConstants.PARAMETER_ROLE_ITERATOR.equals(role)) {
					asIteration.getOwnedIterators().add(asParameter);
					continue;
				}
			}
			asOperation.getOwnedParameters().add(asParameter);
		}
	//	List<EParameter> eParameters = eOperation.getEParameters();
	//	doSwitchAll(asOperation.getOwnedParameters(), eParameters);
		@SuppressWarnings("null") @NonNull List<ETypeParameter> eTypeParameters = eOperation.getETypeParameters();
		copyTemplateParameters(asOperation, eTypeParameters);
		List<@NonNull WildcardType> wildcards = popWildcards(eOperation);
		PivotUtil.refreshList(asOperation.getOwnedWildcards(), true, wildcards);
		doSwitchAll(eOperation.getEGenericExceptions());
		converter.queueReference(eOperation);				// For superclasses
		return asOperation;
	}

	/**
	 * @since 7.0
	 */
	protected void convertEOperations(Iterable<EOperation> eOperations, List<Operation> pivotOperations, List<Constraint> pivotInvariants) {
		for (@SuppressWarnings("null")@NonNull EOperation eOperation : eOperations) {
			if (converter.isInvariant(eOperation)) {
				Object pivotObject = doSwitch(eOperation);
				pivotInvariants.add((Constraint) pivotObject);
			}
			else {
				Object pivotObject = doSwitch(eOperation);
				pivotOperations.add((Operation) pivotObject);
			}
		}
	}

	/**
	 * @since 7.0
	 */
	protected void convertEStructuralFeature(Iterable<EStructuralFeature> eFeatures, List<Property> pivotProperties) {
		for (@SuppressWarnings("null")@NonNull EStructuralFeature eFeature : eFeatures) {
			Object pivotObject = doSwitch(eFeature);
			pivotProperties.add((Property) pivotObject);

		}
	}

	/**
	 * @since 7.0
	 */
	protected void copyClassifier(org.eclipse.ocl.pivot.@NonNull Class pivotElement, @NonNull EClassifier eClassifier) {
		refreshTypeConstraints(pivotElement, eClassifier);
		copyNamedElement(pivotElement, eClassifier);
		copyAnnotatedElement(pivotElement, eClassifier);
		if (eClassifier.eIsSet(EcorePackage.Literals.ECLASSIFIER__INSTANCE_CLASS_NAME)) {
			String instanceClassName = eClassifier.getInstanceClassName();
			pivotElement.setInstanceClassName(instanceClassName);
		}
		else {
			pivotElement.eUnset(PivotPackage.Literals.CLASS__INSTANCE_CLASS_NAME);
		}
		@SuppressWarnings("null") @NonNull List<ETypeParameter> eTypeParameters = eClassifier.getETypeParameters();
		copyTemplateParameters(pivotElement, eTypeParameters);
	}

	protected void copyDataTypeOrEnum(@NonNull DataType pivotElement, @NonNull EDataType eDataType) {
		copyClassifier(pivotElement, eDataType);
		pivotElement.setIsSerializable(eDataType.isSerializable());
		List<Operation> pivotOperations = pivotElement.getOwnedOperations();
		List<Constraint> pivotInvariants = pivotElement.getOwnedInvariants();
		List<Property> pivotProperties = pivotElement.getOwnedProperties();
		EAnnotation eAnnotation = eDataType.getEAnnotation(PivotConstants.CO_ECLASS_ANNOTATION_SOURCE);
		if (eAnnotation != null) {
			List<@NonNull EOperation> eOperations = new ArrayList<>();
			List<@NonNull EStructuralFeature> eFeatures = new ArrayList<>();
			for (EObject eObject : eAnnotation.getContents()) {
				if (eObject instanceof EOperation) {
					eOperations.add((EOperation)eObject);
				}
				else if (eObject instanceof EStructuralFeature) {
					eFeatures.add((EStructuralFeature)eObject);
				}
				else {
					throw new UnsupportedOperationException();
				}
			}
			convertEOperations(eOperations, pivotOperations, pivotInvariants);
			convertEStructuralFeature(eFeatures, pivotProperties);
		}
	}

	/**
	 * @since 7.0
	 */
	protected void copyTemplateParameters(@NonNull TemplateableElement pivotElement, @NonNull List<ETypeParameter> eTypeParameters) {
		if (!eTypeParameters.isEmpty()) {
			doSwitchAll(PivotUtil.getOwnedTemplateParametersList(pivotElement, true), eTypeParameters, null);
		}
	}

	/**
	 * Convert all eModelElement EAnnotations to pivotElement Annotations.
	 * Documentation EAnnotations are converted to Comments rather than Annotations.
	 * Import EAnnotations are excluded here and processed at the root.
	 *
	 * @since 7.0
	 */
	@Override
	public void copyAnnotatedElement(@NonNull NamedElement pivotElement, @NonNull EModelElement eModelElement) {
		List<Element> asAnnotations = pivotElement.getOwnedAnnotations();
		for (@NonNull EAnnotation eAnnotation : ClassUtil.nullFree(eModelElement.getEAnnotations())) {
			EAnnotationConverter eAnnotationConverter = EAnnotationConverter.getEAnnotationConverter(eAnnotation);
			try {
				if (eAnnotationConverter.convertEAnnotationDetails(eAnnotation, pivotElement)) {
					Annotation asAnnotation = (Annotation)doSwitch(eAnnotation);
					if (asAnnotation != null) {
						asAnnotations.add(asAnnotation);
					}
				}
			} catch (XMIException e) {
				converter.error(e);
			}
		}
	}

	protected void copyNamedElement(@NonNull NamedElement pivotElement, @NonNull ENamedElement eNamedElement) {
		converter.addMapping(eNamedElement, pivotElement);
		String name = technology.getOriginalName(eNamedElement);
		pivotElement.setName(name);
	}

	/**
	 * @since 7.0
	 */
	protected void copyStructuralFeature(@NonNull Property pivotElement, @NonNull EStructuralFeature eObject) {
		copyTypedElement(pivotElement, eObject);
		pivotElement.setIsReadOnly(!eObject.isChangeable());
		pivotElement.setIsDerived(eObject.isDerived());
		pivotElement.setIsTransient(eObject.isTransient());
		pivotElement.setIsUnsettable(eObject.isUnsettable());
		pivotElement.setIsVolatile(eObject.isVolatile());
	}

	/**
	 * @since 7.0
	 */
	protected void copyTypedElement(@NonNull TypedElement pivotElement, @NonNull ETypedElement eTypedElement) {
		copyNamedElement(pivotElement, eTypedElement);
		copyAnnotatedElement(pivotElement, eTypedElement);
		int lower = eTypedElement.getLowerBound();
		if ((lower == 0) && converter.cannotBeOptional(eTypedElement)) {
			Ecore2AS.NOT_OPTIONAL.println(NameUtil.qualifiedNameFor(eTypedElement) + " converted to not-optional");
			lower = 1;
		}
		int upper = eTypedElement.getUpperBound();
		pivotElement.setIsRequired((upper == 1) && (lower == 1));				// XXX upper != 1
		EGenericType eGenericType = eTypedElement.getEGenericType();
		if (eGenericType != null) {
			doInPackageSwitch(eGenericType);
			converter.queueReference(eTypedElement);
		}
	}

	@Override
	public Element defaultCase(EObject object) {
		converter.error("Unsupported " + object.eClass().getName() + " for Ecore2ASDeclarationSwitch");
		return null;
	}

	public Object doInPackageSwitch(EObject eObject) {
		EClass eClass = eObject.eClass();
		assert eClass.getEPackage() == EcorePackage.eINSTANCE;				// redundant since error detected in caller
		int classifierID = eClass.getClassifierID();
		return doSwitch(classifierID, eObject);
	}

	@Override
	public <T extends Element, V extends EObject> void doSwitchAll(/*@NonNull*/ List<T> pivotObjects, /*@NonNull*/ List<V> eObjects, Ecore2AS.@Nullable Predicate<V> predicate) {
		List<T> newList = new ArrayList<>();
		for (EObject eObject : eObjects) {
			@SuppressWarnings("unchecked")
			T pivotObject = (T) doSwitch(eObject);
			newList.add(pivotObject);
		}
		PivotUtil.refreshList(pivotObjects, true, newList);
	}

	public <T extends Element> void doSwitchAll(List<? extends EObject> eObjects) {
		for (EObject eObject : eObjects) {
			doSwitch(eObject);
		}
	}

	/**
	 * @since 7.0
	 */
	@Override
	public @NonNull AbstractExternal2AS getConverter() {
		return converter;
	}

	/**
	 * @since 7.0
	 */
	protected @Nullable List<@NonNull WildcardType> popWildcards(@NonNull ENamedElement eTemplateableElement) {
		return eTemplateableElement2wildcards.remove(eTemplateableElement);
	}

	/**
	 * @since 7.0
	 */
	protected void refreshTypeConstraints(org.eclipse.ocl.pivot.@NonNull Class pivotElement, @NonNull EClassifier eClassifier) {
		EMap<String, String> oclAnnotationDetails = null;
		Map<String, Constraint> newConstraintMap = null;
		Map<String, Constraint> oldInvariantMap = null;
		List<Constraint> newInvariants = null;
		List<Constraint> oldInvariants = pivotElement.getOwnedInvariants();
		if (oldInvariants.size() > 0) {
			oldInvariantMap = new HashMap<>();
			for (Constraint oldInvariant : oldInvariants) {
				oldInvariantMap.put(oldInvariant.getName(), oldInvariant);
			}
		}
		/*
		 * Create explicit constraints (ignore dynamic).
		 */
		EAnnotation oclAnnotation = OCLCommon.getDelegateAnnotation(eClassifier);
		if ((oclAnnotation != null) && !PivotConstants.OCL_DELEGATE_URI_PIVOT_DYNAMIC.equals(oclAnnotation.getSource())) {
			oclAnnotationDetails = oclAnnotation.getDetails();
			for (Map.Entry<String,String> eDetail : oclAnnotationDetails) {
				String invariantName = eDetail.getKey();
				if (invariantName == null) {
					invariantName = "";
				}
				@SuppressWarnings("deprecation")
				String messageAnnotationDetailSuffix = PivotConstantsInternal.MESSAGE_ANNOTATION_DETAIL_SUFFIX;
				if (!invariantName.endsWith(messageAnnotationDetailSuffix)) {
					Constraint invariant = null;
					LanguageExpression specification = null;
					if (oldInvariantMap != null) {
						invariant = oldInvariantMap.get(invariantName);
					}
					if (invariant == null) {
						invariant = PivotFactory.eINSTANCE.createConstraint();
						invariant.setName(invariantName);
						// XXX XXX	((ExpressionInOCLImpl)specification).setESObject(oclAnnotation);
					//	((ConstraintImpl)invariant).setESObject((EObject)eDetail);
						converter.addMapping((EStringToStringMapEntryImpl)eDetail, invariant);
					}
					else {
						specification = invariant.getOwnedSpecification();
					}
					ExpressionInOCL expression;
					if (specification instanceof ExpressionInOCL) {
						expression = (ExpressionInOCL)specification;
					}
					else {
						expression = PivotFactory.eINSTANCE.createExpressionInOCL();
						// XXX XXX	((ExpressionInOCLImpl)specification).setESObject(oclAnnotation);
						invariant.setOwnedSpecification(expression);
						ParameterVariable contextVariable = PivotFactory.eINSTANCE.createParameterVariable();
						contextVariable.setName(PivotConstants.SELF_NAME);
						contextVariable.setType(pivotElement);
						contextVariable.setIsRequired(true);
						expression.setOwnedContext(contextVariable);
					}
					String value = eDetail.getValue();
					// Rescue any deprecated format message expressions
					String message = oclAnnotationDetails.get(invariantName + messageAnnotationDetailSuffix);
					if ((value != null) && (message != null)) {
						value = PivotUtil.createTupleValuedConstraint(value, null, message);
					}
					expression.setBody(value);
					if (newInvariants == null) {
						newInvariants = new ArrayList<>();
					}
					newInvariants.add(invariant);
					if (newConstraintMap == null) {
						newConstraintMap = new HashMap<>();
					}
					newConstraintMap.put(invariantName, invariant);
					invariant.getOwnedComments().clear();
					String comment = EcoreUtil.getAnnotation(oclAnnotation, PivotConstantsInternal.DOCUMENTATION_ANNOTATION_SOURCE, PivotConstantsInternal.DOCUMENTATION_ANNOTATION_KEY);
					if (comment != null) {
						Comment pivotComment = PivotFactory.eINSTANCE.createComment();
						pivotComment.setBody(comment);
						invariant.getOwnedComments().add(pivotComment);
					}
				}
			}
		}
		/*
		 * Create dummy invariants for name-only invariants.
		 */
		EAnnotation ecoreAnnotation = eClassifier.getEAnnotation(EcorePackage.eNS_URI);
		if (ecoreAnnotation != null) {
			String invariantNameList = ecoreAnnotation.getDetails().get(DelegateInstaller.CONSTRAINTS_KEY);
			if (invariantNameList != null) {
				@NonNull Map<@NonNull String, @NonNull EOperation> name2eOperation = new HashMap<>();
				if (eClassifier instanceof EClass) {
					for (EOperation eOperation : ((EClass)eClassifier).getEOperations()) {
						if (EcoreUtil.isInvariant(eOperation)) {
							String name = NameUtil.getOriginalName(eOperation);
							EOperation old = name2eOperation.put(name, eOperation);
							assert old == null : "Conflicting invariant " + eOperation;
						}

					}
				}
				String[] invariantNames = invariantNameList.split(" ");
				for (String invariantName : invariantNames) {
					if ((oclAnnotationDetails == null) || !oclAnnotationDetails.containsKey(invariantName)) {
						Constraint invariant = null;
						if (newConstraintMap != null) {
							invariant = newConstraintMap.get(invariantName);
						}
						if (invariant == null) {
							invariant = PivotFactory.eINSTANCE.createConstraint();
							invariant.setName(invariantName);
							EOperation eOperation = name2eOperation.get(invariantName);
							((ConstraintImpl)invariant).setESObject(eOperation != null ? eOperation : ecoreAnnotation);
						}
						ExpressionInOCL specification = PivotFactory.eINSTANCE.createExpressionInOCL();		// TODO Change Constraint.ownedSpecification to optional
						invariant.setOwnedSpecification(specification);
						if (newInvariants == null) {
							newInvariants = new ArrayList<>();
						}
						newInvariants.add(invariant);
						if (newConstraintMap == null) {
							newConstraintMap = new HashMap<>();
						}
						newConstraintMap.put(invariantName, invariant);
					}
				}
			}
		}
		if (newInvariants != null) {
			PivotUtil.refreshList(oldInvariants, true, newInvariants);
		}
		else {
			oldInvariants.clear();
		}
	}
}
