/*******************************************************************************
 * Copyright (c) 2013, 2022 Willink Transformations and others.
 * All rights reserved.   This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v2.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/epl-v20.html
 *
 * Contributors:
 *   E.D. Willink - Initial API and implementation
 *******************************************************************************/
package org.eclipse.ocl.pivot.internal.manager;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.jdt.annotation.NonNull;
import org.eclipse.jdt.annotation.Nullable;
import org.eclipse.ocl.pivot.CallExp;
import org.eclipse.ocl.pivot.CollectionType;
import org.eclipse.ocl.pivot.Element;
import org.eclipse.ocl.pivot.EntryType;
import org.eclipse.ocl.pivot.IterateExp;
import org.eclipse.ocl.pivot.Iteration;
import org.eclipse.ocl.pivot.IteratorExp;
import org.eclipse.ocl.pivot.LambdaParameter;
import org.eclipse.ocl.pivot.LambdaType;
import org.eclipse.ocl.pivot.MapType;
import org.eclipse.ocl.pivot.NamedElement;
import org.eclipse.ocl.pivot.NavigationCallExp;
import org.eclipse.ocl.pivot.NormalizedTemplateParameter;
import org.eclipse.ocl.pivot.OCLExpression;
import org.eclipse.ocl.pivot.Operation;
import org.eclipse.ocl.pivot.OperationCallExp;
import org.eclipse.ocl.pivot.OppositePropertyCallExp;
import org.eclipse.ocl.pivot.Parameter;
import org.eclipse.ocl.pivot.PrimitiveType;
import org.eclipse.ocl.pivot.Property;
import org.eclipse.ocl.pivot.PropertyCallExp;
import org.eclipse.ocl.pivot.SelfType;
import org.eclipse.ocl.pivot.StandardLibrary;
import org.eclipse.ocl.pivot.TemplateArgument;
import org.eclipse.ocl.pivot.TemplateParameter;
import org.eclipse.ocl.pivot.TemplateableElement;
import org.eclipse.ocl.pivot.TupleType;
import org.eclipse.ocl.pivot.Type;
import org.eclipse.ocl.pivot.TypedElement;
import org.eclipse.ocl.pivot.ids.IdManager;
import org.eclipse.ocl.pivot.ids.PartId;
import org.eclipse.ocl.pivot.ids.TypeId;
import org.eclipse.ocl.pivot.library.LibraryIterationOrOperation;
import org.eclipse.ocl.pivot.manager.LambdaTypeManager;
import org.eclipse.ocl.pivot.util.AbstractExtendingVisitor;
import org.eclipse.ocl.pivot.util.Visitable;
import org.eclipse.ocl.pivot.utilities.ClassUtil;
import org.eclipse.ocl.pivot.utilities.EnvironmentFactory;
import org.eclipse.ocl.pivot.utilities.NameUtil;
import org.eclipse.ocl.pivot.utilities.PivotUtil;
import org.eclipse.ocl.pivot.values.MapTypeArguments;
import org.eclipse.ocl.pivot.values.TemplateArguments;

/**
 * A TemplateArgumentVisitor supports synthesis of TemplateArguments by visiting AS elements that
 * have a partial parameterization and a partial specialization to establish the total specialization.
 *
 * Construction using create() analyzes the passed CallExp.
 *
 * Construction using createVisitor() defers analysis via calls to analyzeType() to the caller.
 *
 * Thereafter specializeType() may be used to import the specialization on a partially/un-specialized type.
 * <p>
 * The visitor should be constructed with a StandardLibrary in case any synthetic types need constructing, and the identity
 * of the self type in case one of the substitutions uses OclSelf.
 *
 * @since 7.0
 */
public /*abstract*/ class TemplateArgumentVisitor extends AbstractExtendingVisitor<Object, Object> implements TemplateArguments
{
	/**
	 * Create a TemplateArgumentVisitor suitable for specializing types with respect to the parameter
	 * substitutions present in the actualExp, with selfType as the optional kn own type of OclSelf.
	 *
	 * @since 7.0
	 */
	public static @NonNull TemplateArgumentVisitor create(@NonNull StandardLibrary standardLibrary,
				@NonNull CallExp actualExp, @Nullable Type selfType) {
		Element referredElement;
		 if (actualExp instanceof NavigationCallExp) {
			referredElement = PivotUtil.getReferredProperty((NavigationCallExp)actualExp);
		}
		else {
			referredElement = PivotUtil.getReferredOperation(actualExp);
		}
		TemplateArgumentVisitor visitor = createVisitor(referredElement, standardLibrary, selfType);
		if (visitor != null) {
			visitor.exclude(actualExp);
			visitor.visit(actualExp);
		}
		else {	// Nothing to specialize but may still have parameters and need to localize to the standardLibrary's orphanage.
			visitor = new TemplateArgumentVisitor(standardLibrary, selfType);
		}
		return visitor;
	}

	/**
	 * @since 7.0
	 */
	public static @Nullable TemplateArgumentVisitor createVisitor(@NonNull EObject eObject, @NonNull StandardLibrary standardLibrary, @Nullable Type selfType) {
		BasicTemplateSpecialization templateSpecialization = BasicTemplateSpecialization.basicGetTemplateSpecialization((Element)eObject);
		if (templateSpecialization == null) {
			return null;
		}
		TemplateArgumentVisitor visitor = standardLibrary.getCreateStrategy().createTemplateArgumentVisitor(standardLibrary, selfType);
		visitor.setTemplateSpecialization(templateSpecialization);
		return visitor;
	}

	/**
	 * Return true if asElement has template parameters.
	 *
	 * @since 7.0
	 */
	public static boolean hasTemplateParameters(@NonNull Element asElement) {
		boolean hasTemplateParameters = false;
		for (EObject eObject = asElement; eObject != null; eObject = eObject.eContainer()) {
			if (eObject instanceof TemplateableElement) {
				Iterable<@NonNull TemplateParameter> asTemplateParameters = ((TemplateableElement)eObject).basicGetOwnedTemplateParameters();
				if (asTemplateParameters != null) {
					hasTemplateParameters = true;
					break;
				}
			}
		}
		return hasTemplateParameters;
	}

	/**
	 * Return true if a referencedType needs specialization to resolve a template parameter.
	 *
	 * @since 7.0
	 */
	public static boolean needsSpecialization(@Nullable Type referencedType)
	{
		if (referencedType == null) {
			return true;
		}
		TemplateParameter templateParameter = referencedType.isTemplateParameter();
		if (templateParameter != null) {
			return true;
		}
		if (referencedType instanceof CollectionType) {			// XXX generalize to templateArguments
			Type elementType = ((CollectionType)referencedType).getElementType();
			return needsSpecialization(elementType);
		}
		if (referencedType instanceof EntryType) {
			EntryType entryType = (EntryType)referencedType;
			Type keyType = entryType.getKeyType();
			Type valueType = entryType.getValueType();
			return needsSpecialization(keyType) || needsSpecialization(valueType);
		}
		if (referencedType instanceof MapType) {
			MapType mapType = (MapType)referencedType;
			EntryType entryType = mapType.getEntryType();
			Type keyType = mapType.getKeyType();
			Type valueType = mapType.getValueType();
			return (entryType != null) || needsSpecialization(keyType) || needsSpecialization(valueType);
		}
		if (referencedType instanceof TupleType) {
			TupleType tupleType = (TupleType)referencedType;
			for (Property tuplePart : tupleType.getOwnedProperties()) {
				Type tuplePartType = tuplePart.getType();
				if (needsSpecialization(tuplePartType)) {
					return true;
				}
			}
			return false;
		}
		if (referencedType instanceof LambdaType) {
			LambdaType lambdaType = (LambdaType)referencedType;
			Type contextType = PivotUtil.getContextType(lambdaType);
			if (needsSpecialization(contextType)) {
				return true;
			}
			Type resultType = PivotUtil.getResultType(lambdaType);
			if (needsSpecialization(resultType)) {
				return true;
			}
			for (LambdaParameter parameter : lambdaType.getOwnedParameters()) {
				Type parameterType = parameter.getType();
				if (needsSpecialization(parameterType)) {
					return true;
				}
			}
			return false;
		}
		if (referencedType instanceof org.eclipse.ocl.pivot.Class) {
			@Nullable Iterable<@NonNull TemplateParameter> templateParameters = ((org.eclipse.ocl.pivot.Class)referencedType).basicGetOwnedTemplateParameters();
			if (templateParameters != null) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Return the specialized form of type analyzing actualExp to determine the formal to actual parameter mappings under the
	 * supervision of a metamodelManager and using selfType as the value of OclSelf.
	 *
	 * @since 7.0
	 */
	public static @NonNull Type specializeType(@NonNull Type type, @NonNull CallExp actualExp, @NonNull StandardLibrary standardLibrary, @Nullable Type selfType) {
		TemplateArgumentVisitor visitor = create(standardLibrary, actualExp, selfType);
		return visitor.specializeType(type);
	}

	/**
	 * @since 7.0
	 */
	public static org.eclipse.ocl.pivot.@NonNull Class specializeTypeToLowerBound(org.eclipse.ocl.pivot.@NonNull Class type, @NonNull StandardLibrary standardLibrary) {
		TemplateArgumentVisitor visitor = createVisitor(type, standardLibrary, null);
		if (visitor == null) {
			return type;
		}
		TemplateParameterization templateParameterization = visitor.getTemplateParameterization();
		for (@NonNull TemplateParameter templateParameter : templateParameterization) {
			org.eclipse.ocl.pivot.Class lowerBound = PivotUtil.basicGetLowerBound(templateParameter);
			if (lowerBound == null) {
				lowerBound = standardLibrary.getOclAnyType();
			}
			visitor.put(templateParameter, lowerBound);
		}
		return (org.eclipse.ocl.pivot.Class) visitor.specializeType(type);
	}

	private final @NonNull StandardLibrary standardLibrary;
	private final @Nullable Type selfType;
	private @Nullable NamedElement excludedTarget = null;

	/**
	 * Internal variable used to pass the actual corresponding to the visited formal.
	 */
	private Type actual;

	private @Nullable BasicTemplateSpecialization templateSpecialization = null;		// XXX move to constructor

	/**
	 * @since 7.0
	 */
	public TemplateArgumentVisitor(@NonNull StandardLibrary standardLibrary, @Nullable Type selfType) {
		super(null);
		this.standardLibrary = standardLibrary;
		this.selfType = selfType;
	}

	/**
	 * @since 7.0
	 */
	public void analyzeType(@Nullable Type newFormal, @Nullable Type newActual) {
		if ((newFormal != null) && (newActual != null)) {
			Type oldActual = actual;
			try {
				actual = newActual;
				newFormal.accept(this);
			} finally {
				actual = oldActual;
			}
		}
	}

	/**
	 * @since 7.0
	 */
	protected void analyzeType(@Nullable Type newFormal, @Nullable TypedElement actualElement) {
		if (actualElement != null) {
			analyzeType(newFormal, actualElement.getType());
		}
	}

	protected void analyzeTypedElement(@Nullable TypedElement newFormal, @Nullable TypedElement newActual) {
		if ((newFormal != null) && (newActual != null) && (newActual != excludedTarget)) {
			Type oldActual = actual;
			try {
				Type actualTypeValue = null;
				if (newActual instanceof OCLExpression) {
					actualTypeValue = ((OCLExpression)newActual).getTypeValue();
				}
				if (actualTypeValue != null) {
					actual = actualTypeValue;
				}
				else {
					actual = newActual.getType();
				}
				newFormal.accept(this);
			} finally {
				actual = oldActual;
			}
		}
	}

	protected void analyzeTypedElements(@NonNull List<? extends TypedElement> formalElements, @Nullable List<? extends TypedElement> actualElements) {
		if (actualElements != null) {
			int iMax = Math.min(formalElements.size(), actualElements.size());
			for (int i = 0; i < iMax; i++) {
				TypedElement formalElement = formalElements.get(i);
				TypedElement actualElement = actualElements.get(i);
				analyzeTypedElement(formalElement, actualElement);
			}
		}
	}

	protected void analyzeTypes(@NonNull List<? extends Type> formalElements, @NonNull List<? extends Type> actualElements) {
		int iMax = Math.min(formalElements.size(), actualElements.size());
		for (int i = 0; i < iMax; i++) {
			analyzeType(formalElements.get(i), actualElements.get(i));
		}
	}

	/**
	 * Exclude the current typed element which may have a stale type.
	 */
	private void exclude(@NonNull NamedElement typedElement) {
		assert excludedTarget == null;
		excludedTarget = typedElement;
	}

	@Override
	public @Nullable Type get(@Nullable TemplateParameter templateParameter) {
		if (templateParameter == null) {
			return null;
		}
		return getTemplateSpecialization().get(templateParameter);
	}

	/**
	 * @since 7.0
	 */
	public @NonNull Type getNormalizedType(@NonNull Type asType) {
		if ((asType instanceof TemplateParameter) && !(asType instanceof NormalizedTemplateParameter)) {
			TemplateParameter asTemplateParameter = (TemplateParameter)asType;
			if (asTemplateParameter.getConstrainingClasses().isEmpty()) {
			//	assert false;
				org.eclipse.ocl.pivot.Package orphanage = standardLibrary.getOrphanage();
				return Orphanage.getNormalizedTemplateParameter(orphanage, asTemplateParameter);
			}
		}
		return asType;
	}

	protected @NonNull TupleType getSpecializedTupleType(@NonNull TupleType type) {
		TupleType specializedTupleType = type;
		Map<String, Type> resolutions =  null;
		List<Property> parts = specializedTupleType.getOwnedProperties();
		for (Property part : parts) {
			if (part != null) {
				Type propertyType = PivotUtil.getTypeInternal(part);
				Type resolvedPropertyType = specializeType(propertyType);
				if (resolvedPropertyType != propertyType) {
					if (resolutions == null) {
						resolutions = new HashMap<>();
					}
					resolutions.put(NameUtil.getSafeName(part), resolvedPropertyType);
				}
			}
		}
		if (resolutions != null) {
			List<@NonNull PartId> partIds = new ArrayList<>(parts.size());
			Collections.sort(partIds);
			for (int i = 0; i < parts.size(); i++) {
				@SuppressWarnings("null") @NonNull Property part = parts.get(i);
				String partName = NameUtil.getSafeName(part);
				Type resolvedPropertyType = resolutions.get(partName);
				TypeId partTypeId = resolvedPropertyType != null ? resolvedPropertyType.getTypeId() : part.getTypeId();
				PartId partId = IdManager.getPartId(i, partName, partTypeId, part.isIsRequired());			// XXX
				partIds.add(partId);
			}
			specializedTupleType = standardLibrary.getTupleType(null, partIds);
			return specializedTupleType;
		}
		else {
			List<@NonNull PartId> partList = new ArrayList<>();
			for (TypedElement part : type.getOwnedProperties()) {
				Type type1 = part.getType();
				if (type1 != null) {
					Type type2 = standardLibrary.getPrimaryType(type1);
					Type type3 = specializeType(type2);
					partList.add(IdManager.getPartId(-1, PivotUtil.getName(part), type3.getTypeId(), part.isIsRequired()));
				}
			}
			return standardLibrary.getTupleType(null, partList);
		}
	}

	/**
	 * @since 7.0
	 */
	public @NonNull TemplateParameterization getTemplateParameterization() {
		return getTemplateSpecialization().getTemplateParameterization();
	}

	private @NonNull BasicTemplateSpecialization getTemplateSpecialization() {
		return ClassUtil.requireNonNull(templateSpecialization);
	}

	@Override
	public boolean isEmpty() {
		return getTemplateSpecialization().isEmpty();
	}

	@Override
	public @NonNull Type put(@NonNull TemplateParameter formalTemplateParameter, @NonNull Type actualType) {
		if (formalTemplateParameter instanceof NormalizedTemplateParameter) {
			formalTemplateParameter = getTemplateParameterization().get(((NormalizedTemplateParameter)formalTemplateParameter).getIndex());
		}
	/*	else {
			TemplateableElement templateableElement = formalTemplateParameter.getOwningTemplateableElement();
			if (templateableElement instanceof org.eclipse.ocl.pivot.Class) {
				CompleteClass completeClass = standardLibrary.getCompleteModel().getCompleteClass((org.eclipse.ocl.pivot.Class)templateableElement);
				for (org.eclipse.ocl.pivot.Class partialClass : completeClass.getPartialClasses()) {
					List<TemplateParameter> asTemplateParameters = partialClass.getOwnedTemplateParameters();
					for (TemplateParameter asTemplateParameter : asTemplateParameters) {
						getClass();	// XXX
					}
				}
			}
		} */
		BasicTemplateSpecialization templateSpecialization2 = getTemplateSpecialization();
		Type oldType = templateSpecialization2.get(formalTemplateParameter);
		if (oldType == actualType) {
			return actualType;
		}
		else if (oldType != null) {
			Type commonType = standardLibrary.getCommonType(oldType, actualType);	// FIXME casts
			Type bestType = standardLibrary.getPrimaryType(commonType);
			if (bestType != oldType) {
				templateSpecialization2.put(formalTemplateParameter, bestType);
			}
			return bestType;
		}
		else {
			templateSpecialization2.put(formalTemplateParameter, actualType);
			return actualType;
		}
	}

	private void setTemplateSpecialization(@Nullable BasicTemplateSpecialization templateSpecialization) {
		assert this.templateSpecialization == null;
		this.templateSpecialization = templateSpecialization;
	}

	private @NonNull TypedElement specializeLambdaParameter(@NonNull LambdaParameter lambdaParameter) {
		String name = PivotUtil.getName(lambdaParameter);
		Type specializedType = specializeType(PivotUtil.getType(lambdaParameter));
		boolean isRequired = lambdaParameter.isIsRequired();
		return LambdaTypeManager.createCandidateLambdaParameter(name, specializedType, isRequired);
	}

	public @NonNull Type specializeType(@NonNull Type type) {
		if (type instanceof NormalizedTemplateParameter) {
			Type actualType = getTemplateSpecialization().get(((NormalizedTemplateParameter)type).getIndex());
			if (!(actualType instanceof NormalizedTemplateParameter) && (actualType instanceof TemplateParameter) && ((TemplateParameter)actualType).getConstrainingClasses().isEmpty()) {
				return type;
			}
			return actualType;
		}
		else if (type instanceof TemplateParameter) {
			Type actualType = getTemplateSpecialization().get((TemplateParameter)type);
			if (actualType == null) {
				actualType = type;
			}
			assert !(actualType instanceof NormalizedTemplateParameter);
			if (actualType instanceof TemplateParameter) {
				TemplateParameter asTemplateParameter = (TemplateParameter)actualType;
				if (asTemplateParameter.getConstrainingClasses().isEmpty()) {
					org.eclipse.ocl.pivot.Package orphanage = standardLibrary.getOrphanage();
					return Orphanage.getNormalizedTemplateParameter(orphanage, asTemplateParameter);
				}
			}
			return actualType;
		}
		else if (type instanceof SelfType) {
			return selfType != null ? selfType : type;
		}
		else if (type instanceof CollectionType) {
			CollectionType collectionType = (CollectionType)type;
			Type elementType = PivotUtil.getElementType(collectionType);
			Type specializedElementType = specializeType(elementType);
			CollectionType unspecializedCollectionType = PivotUtil.getGenericElement(collectionType);
			return standardLibrary.getCollectionType(unspecializedCollectionType, specializedElementType, collectionType.isIsNullFree(), collectionType.getLowerValue(), collectionType.getUpperValue());
		}
		else if (type instanceof MapType) {
			MapType mapType = (MapType)type;
			Type keyType = PivotUtil.getKeyType(mapType);
			boolean keysAreNullFree = mapType.isKeysAreNullFree();
			Type valueType = PivotUtil.getValueType(mapType);
			boolean valuesAreNullFree = mapType.isValuesAreNullFree();
			Type specializedKeyType = specializeType(keyType);
			Type specializedValueType = specializeType(valueType);
			MapType unspecializedMapType = PivotUtil.getGenericElement(mapType);
			assert unspecializedMapType == standardLibrary.getMapType();
			// Ignore the entryClass.
			MapTypeArguments typeArguments =  standardLibrary.createMapTypeArguments(specializedKeyType, keysAreNullFree, specializedValueType, valuesAreNullFree, null);
			return standardLibrary.getMapType(typeArguments);
		}
		else if (type instanceof PrimitiveType) {
			return type;
		}
		else if (type instanceof TupleType) {
			return getSpecializedTupleType((TupleType) type);
		}
		else if (type instanceof LambdaType) {
			LambdaType lambdaType = (LambdaType)type;
			TypedElement specializedContext = specializeLambdaParameter(PivotUtil.getOwnedContext(lambdaType));
			List<@NonNull TypedElement> specializedParameters = new ArrayList<>();
			for (LambdaParameter parameter : PivotUtil.getOwnedParameters(lambdaType)) {
				specializedParameters.add(specializeLambdaParameter(parameter));
			}
			TypedElement specializedResult = specializeLambdaParameter(PivotUtil.getOwnedResult(lambdaType));
			return standardLibrary.getLambdaType(specializedContext, specializedParameters, specializedResult, null);
		}
		else if (templateSpecialization == null) {	// type instanceof Class
			return type;
		}
		else {	// type instanceof Class
			//
			//	Get the bindings of the type.
			//
			BasicTemplateSpecialization templateSpecialization2 = templateSpecialization;
			assert templateSpecialization2 != null;
			org.eclipse.ocl.pivot.Class partiallySpecializedType = (org.eclipse.ocl.pivot.Class)type;
			org.eclipse.ocl.pivot.Class genericType = PivotUtil.getGenericElement(partiallySpecializedType);
			if (partiallySpecializedType != templateSpecialization2.getSpecializedElement()) {
				templateSpecialization2 = TemplateSpecialization.basicGetTemplateSpecialization(partiallySpecializedType);
			}
			if (templateSpecialization2 == null) {
				return genericType;
			}
			List<@NonNull Type> templateArguments = new ArrayList<>();
			for (int i = 0; i < templateSpecialization2.size(); i++) {
				Type actualType = templateSpecialization2.get(i);
				actualType = specializeType(actualType);
				templateArguments.add(actualType);

			}
			return standardLibrary.getSpecializedType(genericType, templateArguments);
		}
	}

	@Override
	public String toString() {
		return templateSpecialization != null ? templateSpecialization.toString() : NameUtil.debugSimpleName(this);
	}

	@Override
	public String visiting(@NonNull Visitable visitable) {
		throw new UnsupportedOperationException("Unsupported " + getClass().getSimpleName() + " " + visitable.getClass().getSimpleName());
	}

	@Override
	public @Nullable Object visitClass(org.eclipse.ocl.pivot.@NonNull Class object) {
		List<@NonNull TemplateParameter> formalParameters = object.basicGetOwnedTemplateParameters();
		if (formalParameters != null) {
			assert object.basicGetOwnedTemplateArguments() == null;
			if (actual instanceof org.eclipse.ocl.pivot.Class) {
				org.eclipse.ocl.pivot.Class actualClass = (org.eclipse.ocl.pivot.Class)actual;
				List<@NonNull TemplateParameter> actualParameters = actualClass.basicGetOwnedTemplateParameters();
				if (actualParameters != null) {
					int iMax = actualParameters.size();
					assert iMax == formalParameters.size();
					for (int i = 0; i < iMax; i++) {
						@NonNull TemplateParameter formalParameter = formalParameters.get(i);
						@NonNull TemplateParameter actualParameter = actualParameters.get(i);
						analyzeType(formalParameter, actualParameter);				// normalize actual
					}
				}
				else {
					List<@NonNull TemplateArgument> actualArguments = PivotUtil.getOwnedTemplateArgumentsList(actualClass);
					int iMax = actualArguments.size();
					assert iMax == formalParameters.size();
					for (int i = 0; i < iMax; i++) {
						@NonNull TemplateParameter formalParameter = formalParameters.get(i);
						@NonNull TemplateArgument actualArgument = actualArguments.get(i);
						Type actualActual = actualArgument.getActual();
						analyzeType(formalParameter, actualActual);
					}
				}
			}
		}
		else {
			BasicTemplateSpecialization templateSpecialization = TemplateSpecialization.basicGetTemplateSpecialization(object);
			if (templateSpecialization != null) {
				for (@NonNull Type actualType : templateSpecialization) {
					safeVisit(actualType);
				}
			}
		}
		return null;
	}

	@Override
	public @Nullable Object visitCollectionType(@NonNull CollectionType object) {
		if (actual instanceof CollectionType) {
			Type formalElementType = object.getElementType();
			Type actualElementType = ((CollectionType)actual).getElementType();
			analyzeType(formalElementType, actualElementType);
		}
		return null;
	}

	@Override
	public @Nullable Object visitIterateExp(@NonNull IterateExp object) {
		Iteration referredIteration = object.getReferredIteration();
		analyzeTypedElement(referredIteration, object);
		analyzeType(referredIteration.getOwningClass(), object.getOwnedSource());
		analyzeTypedElements(referredIteration.getOwnedIterators(), object.getOwnedIterators());
		//		analyzeTypedElements(referredIteration.getOwnedCoIterators(), object.getOwnedCoIterators());
		analyzeTypedElement(referredIteration.getOwnedAccumulator(), object.getOwnedResult());
		analyzeTypedElements(referredIteration.getOwnedParameters(), object.getOwnedBodies());
		return null;
	}

	@Override
	public @Nullable Object visitIteratorExp(@NonNull IteratorExp object) {
		Iteration referredIteration = object.getReferredIteration();
		analyzeTypedElement(referredIteration, object);
		analyzeType(referredIteration.getOwningClass(), object.getOwnedSource());
		analyzeTypedElements(referredIteration.getOwnedIterators(), object.getOwnedIterators());
		//		analyzeTypedElements(referredIteration.getOwnedCoIterators(), object.getOwnedCoIterators());
		List<Parameter> formalElements = referredIteration.getOwnedParameters();
		if (formalElements.size() > 0) {
			OCLExpression actualElement = object.getOwnedBody();
			Type actualType = actualElement.getType();
			EnvironmentFactory environmentFactory = PivotUtil.getEnvironmentFactory(object);
			LibraryIterationOrOperation implementation = environmentFactory.getIterationOrOperationImplementation(referredIteration);
		//	if (implementation != null) {		// Library classes have implementations, Complete OCL classes may be recursive
				actualType = implementation.resolveBodyType(standardLibrary, object, actualType);
		//	}
			analyzeType(formalElements.get(0).getType(), actualType);
		}
		return null;
	}

	@Override
	public @Nullable Object visitLambdaType(@NonNull LambdaType object) {
		if (actual instanceof LambdaType) {
			LambdaType actualLambdaType = (LambdaType)actual;
			analyzeType(PivotUtil.getContextType(object), PivotUtil.getContextType(actualLambdaType));
			analyzeType(PivotUtil.getResultType(object), PivotUtil.getContextType(actualLambdaType));
			List<LambdaParameter> formalParameters = object.getOwnedParameters();
			List<LambdaParameter> actualParameters = actualLambdaType.getOwnedParameters();
			int iMax = formalParameters.size();
			assert iMax == actualParameters.size();
			for (int i = 0; i < iMax; i++) {
				LambdaParameter formalParameter = formalParameters.get(i);
				LambdaParameter actualParameter = actualParameters.get(i);
				analyzeType(formalParameter.getType(), actualParameter.getType());
			}
		}
		else {
			analyzeType(PivotUtil.getResultType(object), actual);
		}
		return null;
	}

	@Override
	public @Nullable Object visitMapType(@NonNull MapType object) {
		if (actual instanceof MapType) {
			Type formalKeyType = object.getKeyType();
			Type formalValueType = object.getValueType();
			MapType mapType = (MapType)actual;
			Type actualKeyType = mapType.getKeyType();
			Type actualValueType = mapType.getValueType();
			analyzeType(formalKeyType, actualKeyType);
			analyzeType(formalValueType, actualValueType);
		}
		return null;
	}

	@Override
	public @Nullable Object visitNormalizedTemplateParameter(org.eclipse.ocl.pivot.@NonNull NormalizedTemplateParameter object) {
		TemplateParameterization templateParameterization = getTemplateParameterization();
		if (!templateParameterization.isEmpty()) {
			return visitTemplateParameter(templateParameterization.get(object.getIndex()));
		}
		else {
			assert actual != null;
			put(object, actual);
			return null;
		}
	}

	@Override
	public @Nullable Object visitOperationCallExp(@NonNull OperationCallExp object) {
		Operation referredOperation = object.getReferredOperation();
		//		visit(referredOperation, object);
		analyzeTypedElement(referredOperation, object);
		OCLExpression source = object.getOwnedSource();
		analyzeType(referredOperation.getOwningClass(), source);
		analyzeTypedElements(referredOperation.getOwnedParameters(), object.getOwnedArguments());
		//
		//	FIXME More general processing for T2 < T1
		//
		EnvironmentFactory environmentFactory = PivotUtil.getEnvironmentFactory(object);
		LibraryIterationOrOperation implementation = environmentFactory.getIterationOrOperationImplementation(referredOperation);
	//	if (implementation != null) {		// Library classes have implementations, Complete OCL classes may be recursive
			implementation.resolveUnmodeledTemplateArguments(this, object);
	//	}
		return null;
	}

	@Override
	public @Nullable Object visitOppositePropertyCallExp(@NonNull OppositePropertyCallExp object) {
		Property referredOppositeProperty = object.getReferredProperty();
		if (referredOppositeProperty != null) {
			Property referredProperty = referredOppositeProperty.getOpposite();
			if (referredProperty != null) {
				analyzeType(referredProperty.getOwningClass(), object.getOwnedSource());
				analyzeTypedElement(referredProperty, object);
			}
		}
		return null;
	}

	@Override
	public @Nullable Object visitParameter(@NonNull Parameter object) {
		if ((object.isIsTypeof()) && actual instanceof OCLExpression) {
			analyzeType(object.getType(), ((OCLExpression)actual).getTypeValue());
		}
		else {
			super.visitParameter(object);
		}
		return null;
	}

	@Override
	public @Nullable Object visitPrimitiveType(@NonNull PrimitiveType object) {
		return null;
	}

//	@Override
//	public @Nullable Object visitProperty(@NonNull Property object) {
//		analyzeType(object.getOwningClass(), actual);
//		analyzeTypedElement(object, object);
//		return null;
//	}

	@Override
	public @Nullable Object visitPropertyCallExp(@NonNull PropertyCallExp object) {
		Property referredProperty = object.getReferredProperty();
		if (referredProperty != null) {
			analyzeType(referredProperty.getOwningClass(), object.getOwnedSource());
			analyzeTypedElement(referredProperty, object);
		}
		return null;
	}

	@Override
	public @Nullable Object visitSelfType(@NonNull SelfType object) {
		analyzeType(/*selfIsTypeof ? metamodelManager.getClassType() :*/ selfType, actual);
		return null;
	}

	@Override
	public @Nullable Object visitTemplateParameter(@NonNull TemplateParameter object) {
		assert actual != null;
		put(object, actual);
		return null;
	}

	@Override
	public @Nullable Object visitTupleType(@NonNull TupleType object) {
		if (actual instanceof TupleType) {
			analyzeTypedElements(object.getOwnedProperties(), ((TupleType)actual).getOwnedProperties());
		}
		return null;
	}

	@Override
	public @Nullable Object visitTypedElement(@NonNull TypedElement object) {
	//	if (actual instanceof TypedElement) {
	//		analyzeType(object.getType(), ((TypedElement)actual).getType());
	//	}
		analyzeType(object.getType(), actual);
		return null;
	}

//	@Override
//	public @Nullable Object visitVariableExp(@NonNull VariableExp object) {
//		if (actual instanceof TypedElement) {
//			analyzeType(object.getType(), ((TypedElement)actual).getType());
//		}
//		return null;
//	}
}
