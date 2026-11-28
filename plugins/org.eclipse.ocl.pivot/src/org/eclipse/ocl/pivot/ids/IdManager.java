/*******************************************************************************
 * Copyright (c) 2011, 2022 Willink Transformations and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v2.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/epl-v20.html
 *
 * Contributors:
 *	 E.D.Willink - initial API and implementation
 *******************************************************************************/
package org.eclipse.ocl.pivot.ids;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.ETypeParameter;
import org.eclipse.jdt.annotation.NonNull;
import org.eclipse.jdt.annotation.Nullable;
import org.eclipse.ocl.pivot.CompletePackage;
import org.eclipse.ocl.pivot.Enumeration;
import org.eclipse.ocl.pivot.Iteration;
import org.eclipse.ocl.pivot.LambdaParameter;
import org.eclipse.ocl.pivot.LambdaType;
import org.eclipse.ocl.pivot.Operation;
import org.eclipse.ocl.pivot.Parameter;
import org.eclipse.ocl.pivot.ParameterDescriptor;
import org.eclipse.ocl.pivot.Property;
import org.eclipse.ocl.pivot.TemplateArgument;
import org.eclipse.ocl.pivot.TemplateParameter;
import org.eclipse.ocl.pivot.TemplateableElement;
import org.eclipse.ocl.pivot.TupleType;
import org.eclipse.ocl.pivot.Type;
import org.eclipse.ocl.pivot.TypedElement;
import org.eclipse.ocl.pivot.internal.ids.BindingsIdImpl.BindingsIdSingletonScope;
import org.eclipse.ocl.pivot.internal.ids.CompletePackageIdImpl.CompletePackageIdSingletonScope;
import org.eclipse.ocl.pivot.internal.ids.ExtraParameters;
import org.eclipse.ocl.pivot.internal.ids.GeneralizedCollectionTypeIdImpl.CollectionTypeIdSingletonScope;
import org.eclipse.ocl.pivot.internal.ids.GeneralizedLambdaTypeIdImpl.LambdaTypeIdSingletonScope;
import org.eclipse.ocl.pivot.internal.ids.GeneralizedMapTypeIdImpl.MapTypeIdSingletonScope;
import org.eclipse.ocl.pivot.internal.ids.GeneralizedTupleTypeIdImpl.TupleTypeIdSingletonScope;
import org.eclipse.ocl.pivot.internal.ids.JavaTypeId.JavaTypeIdSingletonScope;
import org.eclipse.ocl.pivot.internal.ids.NsURIPackageIdImpl.NsURIPackageIdSingletonScope;
import org.eclipse.ocl.pivot.internal.ids.ParameterIdImpl.ParameterIdSingletonScope;
import org.eclipse.ocl.pivot.internal.ids.ParametersIdImpl.ParametersIdSingletonScope;
import org.eclipse.ocl.pivot.internal.ids.PartIdImpl.PartIdSingletonScope;
import org.eclipse.ocl.pivot.internal.ids.PrimitiveTypeIdImpl.PrimitiveTypeIdSingletonScope;
import org.eclipse.ocl.pivot.internal.ids.RootPackageIdImpl.RootPackageIdSingletonScope;
import org.eclipse.ocl.pivot.internal.ids.TemplateParameterIdImpl;
import org.eclipse.ocl.pivot.internal.ids.UnspecifiedIdImpl;
import org.eclipse.ocl.pivot.internal.ids.WildcardIdImpl.WildcardIdSingletonScope;
import org.eclipse.ocl.pivot.internal.manager.TemplateParameterization;
import org.eclipse.ocl.pivot.internal.plugin.CompletePackageIdRegistryReader;
import org.eclipse.ocl.pivot.types.TemplateParameters;
import org.eclipse.ocl.pivot.util.DerivedConstants;
import org.eclipse.ocl.pivot.utilities.ClassUtil;
import org.eclipse.ocl.pivot.utilities.NameUtil;
import org.eclipse.ocl.pivot.utilities.PivotConstants;
import org.eclipse.ocl.pivot.utilities.PivotUtil;

import com.google.common.collect.Iterables;

/**
 * IdManager supervises the thread-safe allocation of unique hierarchical identifier to each metamodel element.
 *
 * @see ElementId
 */
public final class IdManager
{
	/*
	 * IdManager is final and the sole instance of IdManager is private and ElementId implementations need an IdManager
	 * for construction so ElementId uniqueness is guaranteed.
	 */
	private static final @NonNull IdManager PRIVATE_INSTANCE = new IdManager();

	/**
	 * Map from the BindingsId hashCode to the elements with the same hash.
	 */
	private static final @NonNull BindingsIdSingletonScope bindingsIds = new BindingsIdSingletonScope();

	/**
	 * Map from a Collection type name to the corresponding CollectionTypeId.
	 */
	private static final @NonNull CollectionTypeIdSingletonScope collectionNames = new CollectionTypeIdSingletonScope();

	/**
	 * Map from a name to the corresponding CompletePackageId.
	 */
	private static final @NonNull CompletePackageIdSingletonScope completePackages = new CompletePackageIdSingletonScope();

	/**
	 * Map from a Map type name to the corresponding MapTypeId.
	 */
	private static final @NonNull MapTypeIdSingletonScope mapNames = new MapTypeIdSingletonScope();

	/**
	 * Map from an nsURI to the corresponding NsURITypeId.
	 */
	private static final @NonNull NsURIPackageIdSingletonScope nsURIs = new NsURIPackageIdSingletonScope();

	/**
	 * Map from a Java class to the corresponding JavaTypeId singleton.
	 */
	private static @NonNull JavaTypeIdSingletonScope javaTypes = new JavaTypeIdSingletonScope();

	/**
	 * Map from the Lambda hashCode to the lambda typeIds with the same hash.
	 */
	private static final @NonNull LambdaTypeIdSingletonScope lambdaTypes = new LambdaTypeIdSingletonScope();

	/**
	 * Map from the Part hashCode to the PartIds with the same hash.
	 */
	private static final @NonNull PartIdSingletonScope tupleParts = new PartIdSingletonScope();

	/**
	 * Map from a name to the corresponding URI-less unnested RootPackageTypeId.
	 */
	private static final @NonNull RootPackageIdSingletonScope roots = new RootPackageIdSingletonScope();

	/**
	 * Map from the Tuple hashCode to the tuple typeIds with the same hash.
	 */
	private static final @NonNull TupleTypeIdSingletonScope tupleTypes = new TupleTypeIdSingletonScope();

	/**
	 * Map from the ParameterId hashCode to the parameterId with the same hash.
	 */
	private static final @NonNull ParameterIdSingletonScope parameterIds = new ParameterIdSingletonScope();

	/**
	 * Map from the ParametersId hashCode to the parametersId with the same hash.
	 */
	private static final @NonNull ParametersIdSingletonScope parametersIds = new ParametersIdSingletonScope();

	/**
	 * Map from a Primitive type name to the corresponding PrimitiveTypeId.
	 */
	private static final @NonNull PrimitiveTypeIdSingletonScope primitiveTypes = new PrimitiveTypeIdSingletonScope();

	/**
	 * Map from a container relative index to the corresponding WildcardId.
	 */
	private static final @NonNull WildcardIdSingletonScope wildcardIds = new WildcardIdSingletonScope();

	/**
	 * @since 7.0
	 */
	public static final @NonNull RootPackageId METAMODEL_ID = getRootPackageId(PivotConstants.METAMODEL_NAME);

	/**
	 * Return the bindingsId for a given list of bindings.
	 *
	 * @since 7.0
	 */
	public static @Nullable BindingsId basicGetBindingsId(@NonNull TemplateableElement asTemplateableElement) {
		Iterable<@NonNull TemplateArgument> templateArguments = asTemplateableElement.basicGetOwnedTemplateArguments();
		if (templateArguments == null) {
			return null;
		}
		List<@NonNull ElementId> elementIdList = new ArrayList<>();
		for (@NonNull TemplateArgument templateArgument : templateArguments) {
			Type actual = templateArgument.getActual();
			elementIdList.add(actual.getTypeId());
		}
		int size = elementIdList.size();
		if (size <= 0) {
			return null;
		}
		@NonNull ElementId[] elementIds = elementIdList.toArray(new @NonNull ElementId[size]);
		return bindingsIds.getSingleton(PRIVATE_INSTANCE, elementIds, null);
	}

	public static @NonNull BindingsId getBindingsId(@NonNull Type... types) {
		@NonNull ElementId @NonNull [] elementIds = new @NonNull ElementId @NonNull [types.length];
		for (int i = 0; i < types.length; i++) {
			elementIds[i] = types[i].getTypeId();
		}
		return getBindingsId(elementIds);
	}

	/**
	 * Return the bindingsId for a given type list.
	 */
	public static @NonNull BindingsId getBindingsId(@NonNull ElementId @NonNull ... elementIds) {
		return bindingsIds.getSingleton(PRIVATE_INSTANCE, elementIds, null);
	}

	/**
	 * Return the bindingsId for a given types followed by values list.
	 *
	 * @since 1.18
	 */
	public static @NonNull BindingsId getBindingsId(@NonNull Object @NonNull ... elementIdAndValues) {
		int elementIdCount = 0;
		for (@NonNull Object elementId : elementIdAndValues) {
			if (elementId instanceof ElementId) {
				elementIdCount++;
			}
		}
		int valuesCount = elementIdAndValues.length - elementIdCount;
		@NonNull ElementId[] elementIds = new @NonNull ElementId[elementIdCount];
		@NonNull Object[] values = new @NonNull Object[valuesCount];
		int index = 0;
		for (int i = 0; i < elementIdCount; i++) {
			elementIds[i] = (ElementId)elementIdAndValues[index++];
		}
		for (int i = 0; i < valuesCount; i++) {
			values[i] = elementIdAndValues[index++];
		}
		return bindingsIds.getSingleton(PRIVATE_INSTANCE, elementIds, values);
	}

	/**
	 * Return the bindingsId for a given type list of element and value parameters.
	 *
	 * @since 1.18
	 */
	public static @NonNull BindingsId getBindingsId(@NonNull ElementId @NonNull [] elementIds, @NonNull Object @Nullable [] values) {
		return bindingsIds.getSingleton(PRIVATE_INSTANCE, elementIds, values);
	}

	/**
	 * Return the classId for aType.
	 */
	public static @NonNull ClassId getClassId(org.eclipse.ocl.pivot.@NonNull Class aType) {
		if (aType.eIsProxy()) {
			return getUnspecifiedTypeId(aType);		// FIXME This occurs for underspecified/wildcard types
		}
		org.eclipse.ocl.pivot.Class genericType = PivotUtil.getGenericElement(aType);
		String name = aType.getName();
		assert name != null;
		org.eclipse.ocl.pivot.Package parentPackage = genericType.getOwningPackage();
		if (parentPackage != null) {
			TemplateParameters templateParameters = genericType.getTemplateParameters();
			PackageId packageId = parentPackage.getPackageId();
			ClassId unspecializedClassId = packageId.getClassId(name, templateParameters.parametersSize());
			BindingsId bindingsId = basicGetBindingsId(aType);
			return bindingsId != null ? (ClassId)unspecializedClassId.getSpecializedId(bindingsId) : unspecializedClassId;
		}
		else {
			return getUnspecifiedTypeId(aType);		// FIXME This occurs for underspecified/wildcard types -- testBug516274_oclinecore
		}
	}

	/**
	 * Return the classId for eClass.
	 */
	public static @NonNull ClassId getClassId(@NonNull EClass eClass) {
		EPackage ePackage = ClassUtil.requireNonNull(eClass.getEPackage());
		PackageId packageId = IdManager.getPackageId(ePackage);
		String className = ClassUtil.requireNonNull(NameUtil.getOriginalName(eClass));
		ClassId classId = packageId.getClassId(className, eClass.getETypeParameters().size());
		return classId;
	}

	/**
	 * Return the named collection typeId.
	 */
	public static @NonNull CollectionTypeId getCollectionTypeId(@NonNull String collectionTypeName) {
		return collectionNames.getSingleton(PRIVATE_INSTANCE, collectionTypeName);
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull CollectionTypeId getCollectionTypeId(boolean isOrdered, boolean isUnique) {
		if (isOrdered) {
			if (isUnique) {
				return TypeId.ORDERED_SET;
			}
			else {
				return TypeId.SEQUENCE;
			}
		}
		else {
			if (isUnique) {
				return TypeId.SET;
			}
			else {
				return TypeId.BAG;
			}
		}
	}

	/**
	 * Return the CompletePackageId for the root package name.
	 * @since 7.0
	 */
	public static @NonNull CompletePackageId getCompletePackageId(@NonNull String packageName) {
		return completePackages.getSingleton(PRIVATE_INSTANCE, packageName);
	}

	/**
	 * Return the CompletePackageId for the nested package name.
	 * @since 7.0
	 */
	public static @NonNull CompletePackageId getCompletePackageId(@NonNull CompletePackage parentCompletePackage, String packageName) {
		String completePackageName = parentCompletePackage.getName() + "#" + packageName;
		return getCompletePackageId(completePackageName);
	}

	/**
	 * Return the dataTypeId for aType.
	 */
	public static @NonNull DataTypeId getDataTypeId(org.eclipse.ocl.pivot.@NonNull Class aType) {
		if (aType.eIsProxy()) {
			return getUnspecifiedTypeId(aType);		// FIXME This occurs for underspecified/wildcard types
		}
		org.eclipse.ocl.pivot.Class genericType = PivotUtil.getGenericElement(aType);
		String name = aType.getName();
		assert name != null;
		org.eclipse.ocl.pivot.Package parentPackage = genericType.getOwningPackage();
		if (parentPackage != null) {
			TemplateParameters templateParameters = genericType.getTemplateParameters();
			PackageId packageId = parentPackage.getPackageId();
			DataTypeId unspecializedDataTypeId = packageId.getDataTypeId(name, templateParameters.parametersSize());
			BindingsId bindingsId = basicGetBindingsId(aType);
			return bindingsId != null ? (DataTypeId)unspecializedDataTypeId.getSpecializedId(bindingsId) : unspecializedDataTypeId;
		}
		else {
			return getUnspecifiedTypeId(aType);		// FIXME This occurs for underspecified/wildcard types
		}
	}

	/**
	 * Return the typeId for aType.
	 */
	public static @NonNull EnumerationId getEnumerationId(@NonNull Enumeration anEnumeration) {
		String name = anEnumeration.getName();
		assert name != null;
		org.eclipse.ocl.pivot.Package parentPackage = anEnumeration.getOwningPackage();
		assert parentPackage != null;
		return parentPackage.getPackageId().getEnumerationId(name);
	}

	/**
	 * Return the named Java typeId.
	 *
	 * @since 7.0
	 */
	public static @NonNull TypeId getJavaTypeId(@NonNull Class<?> javaClass) {
		if (javaClass == Boolean.class) {
			return TypeId.BOOLEAN;
		}
		else if (javaClass == String.class) {
			return TypeId.STRING;
		}
		return javaTypes.getSingleton(javaClass);
	}

	/**
	 * Return the typeId for aLambdaType.
	 */
	public static @NonNull LambdaTypeId getLambdaTypeId(@NonNull LambdaType lambdaType) {
		String name = NameUtil.getSafeName(lambdaType);
		return getLambdaTypeId(name, PivotUtil.getOwnedContext(lambdaType), PivotUtil.getOwnedParametersList(lambdaType), PivotUtil.getOwnedResult(lambdaType));
	}

	/**
	 * Return the named lambda typeId with the defined type parameters.
	 * @since 7.0
	 */
	public static @NonNull LambdaTypeId getLambdaTypeId(@NonNull String name, @NonNull LambdaParameter context,
			@Nullable List<@NonNull LambdaParameter> parameters, @NonNull LambdaParameter result) {
		return lambdaTypes.getSingleton(PRIVATE_INSTANCE, name, context, parameters, result);
	}

	/**
	 * Return the named map typeId.
	 */
	public static @NonNull MapTypeId getMapTypeId(@NonNull String mapTypeName) {
		return mapNames.getSingleton(PRIVATE_INSTANCE, mapTypeName);
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull TemplateParameterId getNormalizedTemplateParameterId(@NonNull TemplateParameter templateParameter) {
		TemplateParameterization templateParameterization = TemplateParameterization.getTemplateParameterization(templateParameter);
		int index = templateParameterization.indexOf(templateParameter);
		@NonNull TypeId @NonNull [] constrainingTypeIds = templateParameter.getConstrainingTypeIds();
		return TemplateParameterIdImpl.getNormalizedTemplateParameterId(index, constrainingTypeIds);
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull TemplateParameterId getNormalizedTemplateParameterId(int index, @NonNull TypeId @NonNull [] constrainingTypeIds) {
		assert index >= 0;
		return TemplateParameterIdImpl.getNormalizedTemplateParameterId(index, constrainingTypeIds);
	}

	/**
	 * Return the URIed package typeId.
	 */
	public static @NonNull NsURIPackageId getNsURIPackageId(@NonNull String nsURI, @Nullable String nsPrefix, @Nullable EPackage ePackage) {
		assert nsURI.length() > 0;
		NsURIPackageId nsURIPackageId = nsURIs.getSingleton(PRIVATE_INSTANCE, nsURI, nsPrefix, ePackage);
		if ((ePackage != null) && (nsURIPackageId.getEPackage() == null)) {		// Late ePackage may occur if early lifecycle is OCLinEcore then AS
			nsURIPackageId.setEPackage(ePackage);
		}
		return nsURIPackageId;
	}

	/**
	 * Return the OperationId for anOperation.
	 */
	public static @NonNull OperationId getOperationId(@NonNull Operation anOperation) {
		String name = NameUtil.getSafeName(anOperation);
		org.eclipse.ocl.pivot.Class owningClass = PivotUtil.getOwningClass(anOperation);
		TypeId parentTypeId = owningClass.getTypeId();
		TemplateParameters templateParameters = anOperation.getTemplateParameters();
		int typeParametersSize = templateParameters.parametersSize();
		ParametersId parametersId;
		if ((typeParametersSize <= 0) || (anOperation.getGeneric() != null)) {	// If unspecializeable or specialized
			parametersId = getParametersId(anOperation);
		}
		else {																				// If unspecialized
			TemplateParameterization contextTemplateParameterization = TemplateParameterization.getTemplateParameterization(owningClass);
			int operationTemplateParameterSize = Iterables.size(PivotUtil.getOwnedTemplateParametersList(anOperation));
			if (operationTemplateParameterSize <= 0) {									// Never happens
				parametersId = ParametersId.EMPTY;
			}
			else {		// Templated operations cannot be overloaded so use the normalized template parameter ids only
				@NonNull ParameterId parameterIds[] = new @NonNull ParameterId[operationTemplateParameterSize];
				int contextTemplateParameterSize = contextTemplateParameterization != null ? contextTemplateParameterization.size() : 0;
				for (int i = 0; i < operationTemplateParameterSize; i++) {
					TemplateParameter templateParameter = templateParameters.get(i);
					@NonNull TypeId[] constrainingTypeIds = templateParameter.getConstrainingTypeIds();
				//	TemplateParameterId templateParameterId = templateParameter.getTemplateParameterId();
				//	parameterIds[i] = IdManager.getParameterId(templateParameterId, false);
					parameterIds[i] = IdManager.getParameterId(IdManager.getNormalizedTemplateParameterId(contextTemplateParameterSize + i, constrainingTypeIds), false);
				}
				parametersId = getParametersId(parameterIds);
			}
		}
		int accumulators = 0;
		int iterators = 0;
		if (anOperation instanceof Iteration) {
			iterators = ((Iteration)anOperation).getOwnedIterators().size();
			accumulators = ((Iteration)anOperation).getOwnedAccumulator() != null ? 1 : 0;
		}
		ExtraParameters extraParameters = ExtraParameters.get(typeParametersSize, iterators, accumulators);
		return parentTypeId.getOperationId(extraParameters, name, parametersId);
	}

	/**
	 * Return the named tuple typeId with the defined parts (which have not been alphabetically ordered by part name).
	 * @since 7.0
	 */
	public static @NonNull TupleTypeId getOrderedTupleTypeId(@NonNull Collection<@NonNull PartId> unOrderedPartIds) {
		@NonNull PartId @NonNull [] orderedPartIds = unOrderedPartIds.toArray(new @NonNull PartId [unOrderedPartIds.size()]);
		Arrays.sort(orderedPartIds);
		return tupleTypes.getSingleton(PRIVATE_INSTANCE, orderedPartIds);
	}

	/**
	 * Return the named tuple typeId with the defined parts (which are alphabetically ordered by part name).
	 *
	 * @since 7.0
	 */
	public static @NonNull TupleTypeId getOrderedTupleTypeId(@NonNull PartId @NonNull [] orderedPartIds) {
		return tupleTypes.getSingleton(PRIVATE_INSTANCE, orderedPartIds);
	}

	/**
	 * Return the typeId for aPackage.
	 */
	public static @NonNull PackageId getPackageId(org.eclipse.ocl.pivot.@NonNull Package asPackage) {
		String nsURI = asPackage.getURI();
		CompletePackageId completePackageId = CompletePackageIdRegistryReader.basicGetCompletePackageId(nsURI);
		if (completePackageId != null) {				// If nsURI configured to an explicit (overlaid) CompletePackage
			return getRootPackageId(completePackageId.toString());
		}
		EPackage ePackage = asPackage.getEPackage();
		if (ePackage != null) {
			return getPackageId(ePackage);
		}
		if ((nsURI != null) && (nsURI.length() > 0)) {
			return getNsURIPackageId(nsURI, asPackage.getNsPrefix(), null);
		}
		String name = asPackage.getName();
		//		assert name != null;
		if (name == null) name = "";
		org.eclipse.ocl.pivot.Package parentPackage = asPackage.getOwningPackage();
		if (parentPackage != null) {
			return parentPackage.getPackageId().getNestedPackageId(name);
		}
		else {
			return getRootPackageId(name);
		}
	}

	/**
	 * Return the typeId for ePackage.
	 */
	public static @NonNull PackageId getPackageId(@NonNull EPackage ePackage) {
	//	if (ClassUtil.basicGetMetamodelAnnotation(ePackage) != null) {
	//		return METAMODEL;
	//	}
		String ePackageURI = ePackage.getNsURI();
		if (ePackageURI != null) {
			CompletePackageId completePackageId = CompletePackageIdRegistryReader.basicGetCompletePackageId(ePackageURI);
		//	if (packageURI2completePackageId != null) {										// XXX review
		//		CompletePackageId completePackageId = packageURI2completePackageId.get(ePackageURI);
				if (completePackageId != null) {
					return getRootPackageId(completePackageId.toString());
				}
		//	}
			//			if (nsURI.equals(UMLPackage.eNS_URI)) {		// FIXME use extension point
			//				return getRootPackageId(PivotConstants.UML_METAMODEL_NAME);
			//			}
			//			else if (nsURI.equals(TypesPackage.eNS_URI)) {		// FIXME use extension point
			//				return getRootPackageId(PivotConstants.TYPES_METAMODEL_NAME);
			//			}
			EObject eContainer1 = ePackage.eContainer();
			if (eContainer1 instanceof EAnnotation) {
				EAnnotation eAnnotation = (EAnnotation)eContainer1;
				if (DerivedConstants.UML2_UML_PACKAGE_2_0_NS_URI.equals(eAnnotation.getSource())) {
					EObject eContainer2 = eAnnotation.eContainer();
					if (eContainer2 != null) {
						EClass eClass2 = eContainer2.eClass();
						if ("Profile".equals(eClass2.getName())) {
							EStructuralFeature eStructuralFeature = eClass2.getEStructuralFeature("URI");
							if (eStructuralFeature != null) {
								Object uri = eContainer2.eGet(eStructuralFeature);
								if (uri != null) {
									return getNsURIPackageId(String.valueOf(uri), ePackage.getNsPrefix(), ePackage);
								}
								eStructuralFeature = eClass2.getEStructuralFeature("name");
								if (eStructuralFeature != null) {
									Object name = eContainer2.eGet(eStructuralFeature);
									if (name != null) {
										return getRootPackageId(String.valueOf(name));
									}
								}
							}
						}
					}
				}
			//	System.out.println("Looks like a UML Profile has not been used in place of its EPackage for " + nsURI);
			}
			return getNsURIPackageId(ePackageURI, ePackage.getNsPrefix(), ePackage);
		}
		String name = ePackage.getName();
		assert name != null;
		EPackage parentPackage = ePackage.getESuperPackage();
		if (parentPackage != null) {
			return getPackageId(parentPackage).getNestedPackageId(name);
		}
		return getNsURIPackageId(name, ePackage.getNsPrefix(), null);
	}

	/**
	 * Return the parametersId for a given type list.
	 * @since 7.0
	 */
	public static @NonNull ParameterId getParameterId(@NonNull TypeId typeId, boolean isTypeOf) {
		return parameterIds.getSingleton(PRIVATE_INSTANCE, typeId, isTypeOf);
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull ParameterId getParameterId(@NonNull Parameter parameter) {
		return parameterIds.getSingleton(PRIVATE_INSTANCE, parameter.getTypeId(), parameter.isIsTypeof());
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull ParametersId getParametersId(@NonNull Operation anOperation) {
		@NonNull ParameterId @NonNull [] parameterIds;
		int iParameter = 0;
		List<@NonNull ? extends TypedElement> ownedParameters = PivotUtil.getOwnedParametersList(anOperation);
		if (anOperation instanceof Iteration) {
			Iteration anIteration = (Iteration)anOperation;
			List<@NonNull ? extends TypedElement> ownedIterators = PivotUtil.getOwnedIteratorsList(anIteration);
			TypedElement ownedAccumulator = anIteration.getOwnedAccumulator();
			parameterIds = new @NonNull ParameterId[ownedIterators.size() + (ownedAccumulator != null ? 1 : 0) + ownedParameters.size()];
			for (@NonNull TypedElement ownedIterator : ownedIterators) {
				parameterIds[iParameter++] = getParameterId(ownedIterator.getTypeId(), false);
			}
			if (ownedAccumulator != null) {
				parameterIds[iParameter++] = getParameterId(ownedAccumulator.getTypeId(), false);
			}
		}
		else {
			parameterIds = new @NonNull ParameterId[ownedParameters.size()];
		}
		for (@NonNull TypedElement ownedParameter : ownedParameters) {
			parameterIds[iParameter++] = getParameterId(ownedParameter.getTypeId(), false);
		}
		return getParametersId(parameterIds);
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull ParametersId getParametersId(@NonNull ParameterDescriptor @NonNull [] parameterTypes) {
		int iSize = parameterTypes.length;
		@NonNull ParameterId @NonNull [] parameterIds = new @NonNull ParameterId[parameterTypes.length];
		for (int i = 0; i < iSize; i++) {
			ParameterDescriptor parameterType = parameterTypes[i];
			parameterIds[i] = getParameterId(parameterType.getTypeId(), parameterType.isTypeof());
		}
		return getParametersId(parameterIds);
	}

	/**
	 * Return the parametersId for a given type list.
	 * @since 7.0
	 */
	public static @NonNull ParametersId getParametersId(@NonNull TypeId typeId) {
		return parametersIds.getSingleton(PRIVATE_INSTANCE, new @NonNull ParameterId[] { getParameterId(typeId, false) });
	}

	/**
	 * Return the parametersId for a given type list.
	 * @since 7.0
	 */
	public static @NonNull ParametersId getParametersId(@NonNull ParameterId @NonNull ... parameterIds) {
		return parametersIds.getSingleton(PRIVATE_INSTANCE, parameterIds);
	}

	/**
	 * Return the named lambda/tuple PartId with the defined name and type and nullity.
	 * @since 7.0
	 */
	public static @NonNull PartId getPartId(int index, @NonNull String name, @NonNull TypeId typeId, boolean isRequired) {
		return tupleParts.getSingleton(PRIVATE_INSTANCE, index, name, typeId, isRequired);
	}

	/**
	 * Return the named tuple PartId for the given property of a TupleType.
	 *
	 * @since 7.0
	 */
	public static @NonNull PartId getPartId(@NonNull Property asProperty) {
		TupleType tupleType = (TupleType) PivotUtil.getOwningClass(asProperty);
		String name = NameUtil.getSafeName(asProperty);
		int index = tupleType.getOwnedProperties().indexOf(asProperty);
		return getPartId(index, name, asProperty.getTypeId(), asProperty.isIsRequired());
	}

	/**
	 * Return the named primitive typeId.
	 */
	public static @NonNull PrimitiveTypeId getPrimitiveTypeId(@NonNull String name) {
		return primitiveTypes.getSingleton(PRIVATE_INSTANCE, name);
	}

	/**
	 * Return the propertyId for an EStructuralFeature.
	 */
	public static @NonNull PropertyId getPropertyId(@NonNull EStructuralFeature eFeature) {
		String name = NameUtil.getOriginalName(eFeature);
		assert name != null;
		EClass parentClass = eFeature.getEContainingClass();
		assert parentClass != null;
		ClassId classId = getClassId(parentClass);
		return classId.getPropertyId(name);
	}

	/**
	 * Return the URI-less unnested package typeId.
	 */
	public static @NonNull RootPackageId getRootPackageId(@NonNull String name) {
		//	if (PivotConstants.METAMODEL_NAME.equals(name)) {
		//		return METAMODEL;
		//	}
		return roots.getSingleton(PRIVATE_INSTANCE, name);
	}

	/**
	 * Return the named tuple typeId with the defined collection of parts (which need not be alphabetically ordered).
	 * @since 7.0
	 */
	public static @NonNull TupleTypeId getTupleTypeId(@NonNull Collection<@NonNull ? extends PartId> unOrderedPartIds) {
		@NonNull PartId @NonNull [] unOrderedPartIds2 = new @NonNull PartId[unOrderedPartIds.size()];
		int i = 0;
		for (PartId part : unOrderedPartIds) {
			unOrderedPartIds2[i++] = part;
		}
		return getTupleTypeId(unOrderedPartIds2);
	}

	/**
	 * Return the named tuple typeId with the defined array of parts (which need not be alphabetically ordered).
	 * @since 7.0
	 */
	public static @NonNull TupleTypeId getTupleTypeId(@NonNull PartId @NonNull ... unOrderedPartIds) {
		@NonNull PartId @NonNull [] orderedParts = new @NonNull PartId[unOrderedPartIds.length];
		int i = 0;
		for (PartId part : unOrderedPartIds) {
			orderedParts[i++] = part;
		}
		Arrays.sort(orderedParts);
		int index = 0;
		for (PartId part : unOrderedPartIds) {
			if (part.getIndex() != index) {
				orderedParts[index] = getPartId(index, part.getName(), part.getTypeId(), part.isRequired());
			}
			index++;
		}
		return getOrderedTupleTypeId(orderedParts);
	}

	/**
	 * Return the typeId for an EClassifier.
	 */
	public static @NonNull TypeId getTypeId(@NonNull EClassifier eClassifier) {
		String name = NameUtil.getOriginalName(eClassifier);
		assert name != null;
		EPackage parentPackage = eClassifier.getEPackage();
		assert parentPackage != null;
		List<ETypeParameter> eTypeParameters = eClassifier.getETypeParameters();
		assert eTypeParameters != null;
		PackageId packageId = getPackageId(parentPackage);
		int eTypeParameterCount = eTypeParameters.size();
		if (eClassifier instanceof EEnum) {
			return packageId.getEnumerationId(name);
		}
		else if (eClassifier instanceof EDataType) {
			return packageId.getDataTypeId(name, eTypeParameterCount);
		}
		else {
			return packageId.getClassId(name, eTypeParameterCount);
		}
	}

	/**
	 * Return a typeId when no TypeId can be resolved for aType. Perhaps a proxy or wildcard or cyclic template parameter constraining class.
	 *
	 * @since 7.0
	 */
	public static @NonNull UnspecifiedId getUnspecifiedTypeId(@NonNull Type aType) {
		UnspecifiedIdImpl newId = new UnspecifiedIdImpl(PRIVATE_INSTANCE, aType);
		//		System.out.println("Create " + newId.getClass().getSimpleName() + " " + newId + " => @" + Integer.toHexString(newId.hashCode()));
		return newId;
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull WildcardId getWildcardId(int index) {
		return wildcardIds.getSingleton(PRIVATE_INSTANCE, index);
	}

	private IdManager() {}		// private to guarantee ElementId uniqueness
}