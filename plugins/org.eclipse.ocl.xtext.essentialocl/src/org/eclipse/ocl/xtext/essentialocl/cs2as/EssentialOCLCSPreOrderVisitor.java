/*******************************************************************************
 * Copyright (c) 2010, 2019 Willink Transformations and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v2.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/epl-v20.html
 *
 * Contributors:
 *     E.D.Willink - initial API and implementation
 *******************************************************************************/
package org.eclipse.ocl.xtext.essentialocl.cs2as;

import org.eclipse.jdt.annotation.NonNull;
import org.eclipse.ocl.pivot.Annotation;
import org.eclipse.ocl.pivot.Element;
import org.eclipse.ocl.pivot.EntryType;
import org.eclipse.ocl.pivot.MapType;
import org.eclipse.ocl.pivot.Precedence;
import org.eclipse.ocl.pivot.Type;
import org.eclipse.ocl.pivot.TypedElement;
import org.eclipse.ocl.pivot.ids.CollectionTypeId;
import org.eclipse.ocl.pivot.ids.IdManager;
import org.eclipse.ocl.pivot.ids.TypeId;
import org.eclipse.ocl.pivot.internal.library.CompleteStandardLibrary;
import org.eclipse.ocl.pivot.internal.manager.PrecedenceManager;
import org.eclipse.ocl.pivot.utilities.EnvironmentFactory;
import org.eclipse.ocl.pivot.utilities.PivotConstants;
import org.eclipse.ocl.pivot.utilities.PivotUtil;
import org.eclipse.ocl.pivot.utilities.ValueUtil;
import org.eclipse.ocl.pivot.values.CollectionTypeArguments;
import org.eclipse.ocl.pivot.values.IntegerValue;
import org.eclipse.ocl.pivot.values.MapTypeArguments;
import org.eclipse.ocl.pivot.values.UnlimitedNaturalValue;
import org.eclipse.ocl.xtext.base.cs2as.BasicContinuation;
import org.eclipse.ocl.xtext.base.cs2as.CS2AS;
import org.eclipse.ocl.xtext.base.cs2as.CS2ASConversion;
import org.eclipse.ocl.xtext.base.cs2as.Continuation;
import org.eclipse.ocl.xtext.base.cs2as.SingleContinuation;
import org.eclipse.ocl.xtext.basecs.ContextLessElementCS;
import org.eclipse.ocl.xtext.basecs.MultiplicityCS;
import org.eclipse.ocl.xtext.basecs.TypedElementCS;
import org.eclipse.ocl.xtext.basecs.TypedRefCS;
import org.eclipse.ocl.xtext.basecs.TypedTypeRefCS;
import org.eclipse.ocl.xtext.essentialocl.attributes.NavigationUtil;
import org.eclipse.ocl.xtext.essentialoclcs.CollectionTypeCS;
import org.eclipse.ocl.xtext.essentialoclcs.ContextCS;
import org.eclipse.ocl.xtext.essentialoclcs.ExpCS;
import org.eclipse.ocl.xtext.essentialoclcs.InfixExpCS;
import org.eclipse.ocl.xtext.essentialoclcs.MapTypeCS;
import org.eclipse.ocl.xtext.essentialoclcs.NameExpCS;
import org.eclipse.ocl.xtext.essentialoclcs.NavigatingArgCS;
import org.eclipse.ocl.xtext.essentialoclcs.PrefixExpCS;
import org.eclipse.ocl.xtext.essentialoclcs.TypeNameExpCS;
import org.eclipse.ocl.xtext.essentialoclcs.VariableCS;
import org.eclipse.ocl.xtext.essentialoclcs.util.AbstractEssentialOCLCSPreOrderVisitor;

public class EssentialOCLCSPreOrderVisitor extends AbstractEssentialOCLCSPreOrderVisitor
{
	protected static class CollectionTypeContinuation extends SingleContinuation<CollectionTypeCS>
	{
		public CollectionTypeContinuation(@NonNull CS2ASConversion context, @NonNull CollectionTypeCS csElement) {
			super(context, null, null, csElement);
		}

		@Override
		public boolean canExecute() {
			if (!super.canExecute()) {
				return false;
			}
			TypedRefCS csType = csElement.getOwnedType();
			if (csType == null) {
				return true;
			}
			return isReady(csType);
		}

		@Override
		public BasicContinuation<?> execute() {
			CompleteStandardLibrary standardLibrary = context.getStandardLibrary();
			TypedRefCS csElementType = csElement.getOwnedType();
			Type type = null;
			String name = csElement.getName();
			assert name != null;
			if (csElementType != null) {
				Type elementType = PivotUtil.basicGetPivot(Type.class, csElementType);
				if (elementType != null) {
					boolean isNullFree;
					IntegerValue lowerValue;
					UnlimitedNaturalValue upperValue;
					MultiplicityCS csCollectionMultiplicity = csElement.getOwnedCollectionMultiplicity();
					if (csCollectionMultiplicity != null) {
						isNullFree = csCollectionMultiplicity.isIsNullFree();
						lowerValue = ValueUtil.integerValueOf(csCollectionMultiplicity.getLower());
						int upper = csCollectionMultiplicity.getUpper();
						upperValue = upper != -1 ? ValueUtil.unlimitedNaturalValueOf(upper) : ValueUtil.UNLIMITED_VALUE;
					}
					else {
						isNullFree = PivotConstants.DEFAULT_IS_NULL_FREE;
						lowerValue = PivotConstants.DEFAULT_LOWER_BOUND;
						upperValue = PivotConstants.DEFAULT_UPPER_BOUND;
					}
					CollectionTypeId genericTypeId = IdManager.getCollectionTypeId(name);
					CollectionTypeArguments typeArguments = standardLibrary.createCollectionTypeArguments(genericTypeId, elementType, isNullFree, lowerValue, upperValue);
					type = standardLibrary.getCollectionType(typeArguments);
					MultiplicityCS csMultiplicity = csElement.getOwnedMultiplicity();
					if (csMultiplicity != null) {
						int upper = csMultiplicity.getUpper();
						if ((upper <= -1) || (2 <= upper)) {
							isNullFree = csMultiplicity.isIsNullFree();
							lowerValue = ValueUtil.integerValueOf(csMultiplicity.getLower());
							upperValue = upper != -1 ? ValueUtil.unlimitedNaturalValueOf(upper) : ValueUtil.UNLIMITED_VALUE;
							typeArguments = standardLibrary.createCollectionTypeArguments(TypeId.SET, type, isNullFree, lowerValue, upperValue);
							type = standardLibrary.getCollectionType(typeArguments);
						}
					}
				}
			}
			if (type == null) {
				type = standardLibrary.basicGetLibraryClass(name);
			}
			csElement.setPivot(type);
			return null;
		}
	}

	protected static class InfixExpContinuation extends OperatorExpContinuation<InfixExpCS>
	{
		public InfixExpContinuation(@NonNull CS2ASConversion context, @NonNull InfixExpCS csElement) {
			super(context, csElement);
		}

		@Override
		public BasicContinuation<?> execute() {
			EnvironmentFactory environmentFactory = context.getEnvironmentFactory();
			String operatorName = csElement.getName();
			Precedence precedence = operatorName != null ? environmentFactory.getPrecedenceManager().getInfixPrecedence(operatorName) : null;
			//			csElement.setPrecedence(precedence);
			if (precedence != null) {
				csElement.setPrecedence(precedence, environmentFactory.getPrecedenceManager().getOrder(precedence));
			}
			else {
				csElement.setPrecedence(null, PrecedenceManager.NULL_PRECEDENCE_ORDER);
			}
			return super.execute();
		}
	}

	protected static class MapTypeContinuation extends SingleContinuation<MapTypeCS>
	{
		public MapTypeContinuation(@NonNull CS2ASConversion context, @NonNull MapTypeCS csElement) {
			super(context, null, null, csElement);
		}

		@Override
		public boolean canExecute() {
			if (!super.canExecute()) {
				return false;
			}
			TypedRefCS csKeyType = csElement.getOwnedKeyType();
			if (csKeyType == null) {
				return true;							// Map
			}
			if (!isReady(csKeyType)) {
				return false;
			}
			TypedRefCS csValueType = csElement.getOwnedValueType();
			if (csValueType != null) {					// Map(K,V)
				return isReady(csValueType);
			}
			else {
				EntryType entryType = PivotUtil.basicGetPivot(EntryType.class, csKeyType);
				if (entryType == null) {
					return false;
				}
				return (entryType.getKeyType() != null) && (entryType.getValueType() != null);			// Map(Entry)
			}
		}

		@Override
		public BasicContinuation<?> execute() {
			CompleteStandardLibrary standardLibrary = context.getStandardLibrary();
			TypedRefCS csKeyType = csElement.getOwnedKeyType();
			TypedRefCS csValueType = csElement.getOwnedValueType();
			Type type = null;
			String name = csElement.getName();
			assert name != null;
			if (csKeyType != null) {
				Boolean keysAreNullFree = context.isRequired(csKeyType);
				Type keyType = PivotUtil.basicGetPivot(Type.class, csKeyType);
				keyType = context.getNormalizedType(keyType);
				if (keyType != null) {
					if (keyType.eIsProxy()) {
						type = standardLibrary.getOclInvalidType();
					}
					else if (csValueType != null) {			// Map(Key,Value)
						Boolean valuesAreNullFree = context.isRequired(csValueType);
						Type valueType = PivotUtil.basicGetPivot(Type.class, csValueType);
						valueType = context.getNormalizedType(valueType);
						if (valueType != null) {
							if (valueType.eIsProxy()) {
								type = standardLibrary.getOclInvalidType();
							}
							else {
								MapTypeArguments typeArguments = standardLibrary.createMapTypeArguments(keyType, keysAreNullFree != Boolean.FALSE, valueType, valuesAreNullFree != Boolean.FALSE);
								type = standardLibrary.getMapType(typeArguments);
							}
						}
					}
					else if (keyType instanceof EntryType) {	// Map(EntryType)
						type = standardLibrary.getMapOfEntryType((EntryType)keyType);
					}
				}
			}
			if (type == null) {
				type = standardLibrary.basicGetLibraryClass(name);
			}
			context.installPivotTypeWithMultiplicity(type, csElement);
			return null;
		}
	}

	protected static class PrefixExpContinuation extends OperatorExpContinuation<PrefixExpCS>
	{
		public PrefixExpContinuation(@NonNull CS2ASConversion context, @NonNull PrefixExpCS csElement) {
			super(context, csElement);
		}

		@Override
		public BasicContinuation<?> execute() {
			EnvironmentFactory environmentFactory = context.getEnvironmentFactory();
			String operatorName = csElement.getName();
			Precedence precedence = operatorName != null ? environmentFactory.getPrecedenceManager().getPrefixPrecedence(operatorName) : null;
			//			csElement.setPrecedence(precedence);
			if (precedence != null) {
				csElement.setPrecedence(precedence, environmentFactory.getPrecedenceManager().getOrder(precedence));
			}
			else {
				csElement.setPrecedence(null, PrecedenceManager.NULL_PRECEDENCE_ORDER);
			}
			return super.execute();
		}
	}

	protected static class TypeNameExpContinuation extends SingleContinuation<TypeNameExpCS>
	{
		public TypeNameExpContinuation(@NonNull CS2ASConversion context, @NonNull TypeNameExpCS csElement) {
			super(context, null, null, csElement, context.getOperatorsHavePrecedenceInterDependency());
		}

		@Override
		public BasicContinuation<?> execute() {
			Type element = csElement.getElement();
			//			if ((element == null) || element.eIsProxy() || (element instanceof InvalidType)) {
			//				String boundMessage = context.bind(csElement, PivotMessagesInternal.UnresolvedType_ERROR_, "", csElement.toString());
			//				context.addDiagnostic(csElement, boundMessage);
			//				element = context.getStandardLibrary().getOclInvalidType();	// FIXME with reason
			//			}
			context.installPivotTypeWithMultiplicity(element, csElement);
			return null;
		}
	}

	protected static boolean isReady(@NonNull TypedRefCS csTypedRef) {
		if (csTypedRef instanceof TypedTypeRefCS) {
			Element unspecializedPivotElement = CS2AS.basicGetType((TypedTypeRefCS)csTypedRef);
			if (unspecializedPivotElement == null) {
				return false;
			}
			//			if (unspecializedPivotElement.eIsProxy()) {
			//				return false;
			//			}
		}
		if (csTypedRef.getPivot() == null) {
			return false;
		}
		return true;
	}

	public EssentialOCLCSPreOrderVisitor(@NonNull CS2ASConversion context) {
		super(context);
	}

	@Override
	protected Type refreshRequiredType(@NonNull TypedElement asTypedElement, @NonNull TypedElementCS csTypedElement) {
		Annotation asAnnotation = null;
		Type asType = super.refreshRequiredType(asTypedElement, csTypedElement);
		if (asType instanceof MapType) {
			TypedRefCS csType = csTypedElement.getOwnedType();
			if (!(csType instanceof MapTypeCS)) { // The Ecore Map idiom not using the Map keyword
				asAnnotation = PivotUtil.basicGetAnnotation(asTypedElement, PivotConstants.COLLECTION_ANNOTATION_SOURCE);
				if (asAnnotation == null) {
					asAnnotation = PivotUtil.createAnnotation(PivotConstants.COLLECTION_ANNOTATION_SOURCE);
				}
				PivotUtil.addDetail(asAnnotation, PivotConstants.AGGREGATE_MAP_OF_ENTRY, Boolean.FALSE.toString());
			}
			else {
				MultiplicityCS csMultiplicity = csType.getOwnedMultiplicity();
				if ((csMultiplicity != null) && (csMultiplicity.getLower() == 0)) {
					asAnnotation = PivotUtil.basicGetAnnotation(asTypedElement, PivotConstants.COLLECTION_ANNOTATION_SOURCE);
					if (asAnnotation == null) {
						asAnnotation = PivotUtil.createAnnotation(PivotConstants.COLLECTION_ANNOTATION_SOURCE);
					}
					PivotUtil.addDetail(asAnnotation, PivotConstants.AGGREGATE_MAP_OF_ENTRY, Boolean.TRUE.toString());
				}
			}
		}
		if (asAnnotation != null) {
			context.addAnnotation(asTypedElement, asAnnotation);
		}
		else {
			PivotUtil.removeDetail(asTypedElement, PivotConstants.COLLECTION_ANNOTATION_SOURCE, PivotConstants.AGGREGATE_MAP_OF_ENTRY);
		}
		return asType;
	}

	@Override
	public Continuation<?> visitCollectionTypeCS(@NonNull CollectionTypeCS csCollectionType) {
		// Must at least wait till library types defined
		return new CollectionTypeContinuation(context, csCollectionType);
	}

	@Override
	public Continuation<?> visitContextCS(@NonNull ContextCS csContext) {
		return null;
	}

	@Override
	public Continuation<?> visitContextLessElementCS(@NonNull ContextLessElementCS csElement) {
		return null;
	}

	@Override
	public Continuation<?> visitExpCS(@NonNull ExpCS csExp) {
		return null;
	}

	@Override
	public Continuation<?> visitInfixExpCS(@NonNull InfixExpCS csElement) {
		if (NavigationUtil.isNavigationInfixExp(csElement)) {
			csElement.setPrecedence(PrecedenceManager.NAVIGATION_PRECEDENCE, PrecedenceManager.NAVIGATION_PRECEDENCE_ORDER);
			return null;
		}
		else {
			// Defer setting precedence until all OCLstdlib-defined operations using precedence are available
			return new InfixExpContinuation(context, csElement);
		}
	}

	@Override
	public Continuation<?> visitMapTypeCS(@NonNull MapTypeCS csMapType) {
		// Must at least wait till library types defined
		return new MapTypeContinuation(context, csMapType);
	}

	@Override
	public Continuation<?> visitNameExpCS(@NonNull NameExpCS csNameExp) {
		return null;
	}

	@Override
	public Continuation<?> visitNavigatingArgCS(@NonNull NavigatingArgCS csNavigatingArg) {
		return null;
	}

	@Override
	public Continuation<?> visitPrefixExpCS(@NonNull PrefixExpCS csElement) {
		// Defer setting precedence until all OCLstdlib-defined operations using precedence are available
		return new PrefixExpContinuation(context, csElement);
	}

	@Override
	public Continuation<?> visitTypeNameExpCS(@NonNull TypeNameExpCS csTypeNameExp) {
		return new TypeNameExpContinuation(context, csTypeNameExp);
	}

	@Override
	public Continuation<?> visitVariableCS(@NonNull VariableCS csVariable) {
		return null;
	}
}
