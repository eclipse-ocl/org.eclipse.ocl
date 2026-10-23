/**
 * Copyright (c) 2025 Willink Transformations and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v2.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/epl-v20.html
 *
 * Contributors:
 *   E.D.Willink - Initial API and implementation
 */
package org.eclipse.ocl.pivot.internal.library;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EOperation;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.jdt.annotation.NonNull;
import org.eclipse.jdt.annotation.Nullable;
import org.eclipse.ocl.pivot.AnyType;
import org.eclipse.ocl.pivot.AssociativityKind;
import org.eclipse.ocl.pivot.BagType;
import org.eclipse.ocl.pivot.BooleanType;
import org.eclipse.ocl.pivot.CollectionType;
import org.eclipse.ocl.pivot.Constraint;
import org.eclipse.ocl.pivot.DataType;
import org.eclipse.ocl.pivot.EntryType;
import org.eclipse.ocl.pivot.Enumeration;
import org.eclipse.ocl.pivot.EnumerationLiteral;
import org.eclipse.ocl.pivot.ExpressionInOCL;
import org.eclipse.ocl.pivot.InvalidType;
import org.eclipse.ocl.pivot.Iteration;
import org.eclipse.ocl.pivot.LambdaParameter;
import org.eclipse.ocl.pivot.LambdaType;
import org.eclipse.ocl.pivot.Library;
import org.eclipse.ocl.pivot.MapType;
import org.eclipse.ocl.pivot.Model;
import org.eclipse.ocl.pivot.NormalizedTemplateParameter;
import org.eclipse.ocl.pivot.Operation;
import org.eclipse.ocl.pivot.OrderedSetType;
import org.eclipse.ocl.pivot.Parameter;
import org.eclipse.ocl.pivot.ParameterDescriptor;
import org.eclipse.ocl.pivot.ParameterTypes;
import org.eclipse.ocl.pivot.PivotFactory;
import org.eclipse.ocl.pivot.Precedence;
import org.eclipse.ocl.pivot.PrimitiveType;
import org.eclipse.ocl.pivot.Property;
import org.eclipse.ocl.pivot.SequenceType;
import org.eclipse.ocl.pivot.SetType;
import org.eclipse.ocl.pivot.StandardLibrary;
import org.eclipse.ocl.pivot.StringLiteralExp;
import org.eclipse.ocl.pivot.TemplateArgument;
import org.eclipse.ocl.pivot.TemplateParameter;
import org.eclipse.ocl.pivot.TemplateableElement;
import org.eclipse.ocl.pivot.TupleType;
import org.eclipse.ocl.pivot.Type;
import org.eclipse.ocl.pivot.TypedElement;
import org.eclipse.ocl.pivot.VoidType;
import org.eclipse.ocl.pivot.evaluation.Executor;
import org.eclipse.ocl.pivot.flat.EcoreFlatModel;
import org.eclipse.ocl.pivot.flat.FlatClass;
import org.eclipse.ocl.pivot.flat.FlatFragment;
import org.eclipse.ocl.pivot.flat.FlatModel;
import org.eclipse.ocl.pivot.ids.CollectionTypeId;
import org.eclipse.ocl.pivot.ids.IdResolver;
import org.eclipse.ocl.pivot.ids.PackageId;
import org.eclipse.ocl.pivot.ids.TemplateParameterId;
import org.eclipse.ocl.pivot.ids.TypeId;
import org.eclipse.ocl.pivot.internal.ClassImpl;
import org.eclipse.ocl.pivot.internal.ConstraintImpl;
import org.eclipse.ocl.pivot.internal.EnumerationImpl;
import org.eclipse.ocl.pivot.internal.EnumerationLiteralImpl;
import org.eclipse.ocl.pivot.internal.IterationImpl;
import org.eclipse.ocl.pivot.internal.NormalizedTemplateParameterImpl;
import org.eclipse.ocl.pivot.internal.OperationImpl;
import org.eclipse.ocl.pivot.internal.PackageImpl;
import org.eclipse.ocl.pivot.internal.PropertyImpl;
import org.eclipse.ocl.pivot.internal.manager.AbstractCollectionTypeManager;
import org.eclipse.ocl.pivot.internal.manager.AbstractEntryTypeManager;
import org.eclipse.ocl.pivot.internal.manager.AbstractJavaTypeManager;
import org.eclipse.ocl.pivot.internal.manager.AbstractLambdaTypeManager;
import org.eclipse.ocl.pivot.internal.manager.AbstractMapTypeManager;
import org.eclipse.ocl.pivot.internal.manager.AbstractSpecializedTypeManager;
import org.eclipse.ocl.pivot.internal.manager.AbstractTupleTypeManager;
import org.eclipse.ocl.pivot.internal.manager.BasicTemplateSpecialization;
import org.eclipse.ocl.pivot.internal.manager.TemplateParameterization;
import org.eclipse.ocl.pivot.internal.resource.BuiltInASResourceFactory;
import org.eclipse.ocl.pivot.library.LibraryFeature;
import org.eclipse.ocl.pivot.library.LibraryIteration;
import org.eclipse.ocl.pivot.library.LibraryProperty;
import org.eclipse.ocl.pivot.manager.CollectionTypeManager;
import org.eclipse.ocl.pivot.manager.EntryTypeManager;
import org.eclipse.ocl.pivot.manager.JavaTypeManager;
import org.eclipse.ocl.pivot.manager.LambdaTypeManager;
import org.eclipse.ocl.pivot.manager.MapTypeManager;
import org.eclipse.ocl.pivot.manager.SpecializedTypeManager;
import org.eclipse.ocl.pivot.manager.TupleTypeManager;
import org.eclipse.ocl.pivot.oclstdlib.OCLstdlibTables;
import org.eclipse.ocl.pivot.resource.ASResource;
import org.eclipse.ocl.pivot.types.TemplateParameters;
import org.eclipse.ocl.pivot.utilities.AbstractTables;
import org.eclipse.ocl.pivot.utilities.AbstractTables.BuiltInModel;
import org.eclipse.ocl.pivot.utilities.ClassUtil;
import org.eclipse.ocl.pivot.utilities.EnvironmentFactory;
import org.eclipse.ocl.pivot.utilities.PivotConstants;
import org.eclipse.ocl.pivot.utilities.PivotUtil;
import org.eclipse.ocl.pivot.utilities.ThreadLocalExecutor;
import org.eclipse.ocl.pivot.values.CollectionTypeArguments;
import org.eclipse.ocl.pivot.values.EntryTypeArguments;
import org.eclipse.ocl.pivot.values.MapTypeArguments;
import org.eclipse.ocl.pivot.values.TemplateArguments;

/**
 * @since 7.0
 */
public class PartialStandardLibrary extends ConcreteStandardLibrary
{
/*	public static class ReadOnly extends PartialStandardLibrary
	{
		public ReadOnly(org.eclipse.ocl.pivot.@NonNull Package... execPackages) {
			//	OCLstdlibTables.PACKAGE.getClass();
			for (org.eclipse.ocl.pivot.@NonNull Package execPackage : execPackages) {
				assert execPackage != null;
				addPackage(execPackage, null);
			}
		//	System.out.println("ctor " + NameUtil.debugSimpleName(this));		// XXX
		}

		@Override
		public @NonNull FlatClass getFlatClass(org.eclipse.ocl.pivot.@NonNull Class type) {
			return ((ClassImpl)type).getFlatClass();
		}

		@Override
		public void createOpposite(@NonNull String name, @NonNull Property asProperty) {
			installImplicitOppositeProperty(asProperty, name);
		}
	} */

/*	public static class Mutable extends PartialStandardLibrary
	{
		public Mutable(@NonNull ReadOnly readonlyStandardLibrary) {
			for (WeakReference<org.eclipse.ocl.pivot.@NonNull Package> execPackageRef : ((PartialStandardLibrary)readonlyStandardLibrary).ePackageMap.values()) {
				assert execPackageRef != null;
				org.eclipse.ocl.pivot.Package execPackage = execPackageRef.get();
				if (execPackage != null) {
					addPackage(execPackage, null);
				}
			}
			for (Map.Entry<org.eclipse.ocl.pivot.@NonNull Package, @NonNull List<org.eclipse.ocl.pivot.@NonNull Package>> entry : ((PartialStandardLibrary)readonlyStandardLibrary).extensions.entrySet()) {
				org.eclipse.ocl.pivot.@NonNull Package basePackage = entry.getKey();
				for (org.eclipse.ocl.pivot.@NonNull Package extensionPackage : entry.getValue()) {
					addExtension(basePackage, extensionPackage);
				}
			}
		//	System.out.println("ctor " + NameUtil.debugSimpleName(this));		// XXX
		}

		@Override
		public @NonNull FlatClass getFlatClass(org.eclipse.ocl.pivot.@NonNull Class type) {
			ClassImpl asClass = (ClassImpl)type;
			FlatClass flatClass = null;//asClass.basicGetFlatClass();
//			if (flatClass == null) {
//				flatClass = type.getFlatClass(this);
				if (asClass.getESObject() == null) {
					//
					//	If loading from oclas, there are no EObjects, infer from built-in models.
					//		e.g.	testValidate_OCL_2_5_oclas
					//
					org.eclipse.ocl.pivot.Class asImmutableClass = getImmutableClass(asClass);
					if (asImmutableClass != null) {
						EObject esObject = asImmutableClass.getESObject();
						assert esObject != null;
						asClass.setESObject(esObject);
					}
				}
			//	asClass.setTypeId(asImmutableClass.getTypeId());
			//	asClass.setIsAbstract(asImmutableClass.isIsAbstract());
			//	initTemplateParameters(asClass, typeParameters);
				EcoreFlatModel flatModel = getFlatModel();
				flatClass = flatModel.getEcoreFlatClass(asClass);
		/*	}
			else {
				assert flatClass.getStandardLibrary() != this;		// e.g populating mutable partial library wrt immutable
				org.eclipse.ocl.pivot.Class asImmutableClass = getImmutableClass(asClass);
				assert asImmutableClass == null;
//				flatClass = type.getFlatClass(this);
			//	String name = asClass.getName();
			//	org.eclipse.ocl.pivot.Class asImmutableClass = NameUtil.getNameable(OCLstdlibTables.PACKAGE.getOwnedClasses(), name);
			//	if (asImmutableClass == null) {
			//		asImmutableClass = NameUtil.getNameable(PivotTables.PACKAGE.getOwnedClasses(), name);
			//	}
			//	assert asImmutableClass != null;
			//	asClass.setESObject(asImmutableClass.getESObject());
			//	asClass.setTypeId(asImmutableClass.getTypeId());
			//	asClass.setIsAbstract(asImmutableClass.isIsAbstract());
			//	initTemplateParameters(asClass, typeParameters);
				EcoreFlatModel flatModel = getFlatModel();
				flatClass = flatModel.getEcoreFlatClass(asClass);
			} * /
			return flatClass;
		}

		private org.eclipse.ocl.pivot.@Nullable Class getImmutableClass(org.eclipse.ocl.pivot.@NonNull Class asClass) {
			org.eclipse.ocl.pivot.Package asPackage = PivotUtil.getContainingPackage(asClass);
			String packageURI = asPackage.getURI();
			if (packageURI != null) {			// QVT roots may be blank
				CompletePackageId completePackageId = CompletePackageIdRegistryReader.basicGetCompletePackageId(packageURI);
				if (completePackageId == PivotConstants.METAMODEL_ID) {
					String className = asClass.getName();
					if (asPackage.getOwnedClass("Collection") != null) {
						return NameUtil.getNameable(OCLstdlibTables.PACKAGE.getOwnedClasses(), className);
					}
					else {
						return NameUtil.getNameable(PivotTables.PACKAGE.getOwnedClasses(), className);
					}
				}
			}
			return null;
		}
	} */

	public static class PartialCollectionTypeManager extends AbstractCollectionTypeManager
	{
		public PartialCollectionTypeManager(@NonNull StandardLibrary standardLibrary) {
			super(standardLibrary);
		}
	}

	public static class PartialEntryTypeManager extends AbstractEntryTypeManager
	{
		public PartialEntryTypeManager(@NonNull StandardLibrary standardLibrary) {
			super(standardLibrary);
		}
	}

	public static class PartialJavaTypeManager extends AbstractJavaTypeManager
	{
		public PartialJavaTypeManager(@NonNull StandardLibrary standardLibrary) {
			super(standardLibrary);
		}
	}

	/**
	 * PartialLambdaTypeManager encapsulates the knowledge about known lambda types.
	 */
	public static class PartialLambdaTypeManager extends AbstractLambdaTypeManager
	{
		public PartialLambdaTypeManager(@NonNull StandardLibrary standardLibrary) {
			super(standardLibrary);
		}
	}

	public static class PartialMapTypeManager extends AbstractMapTypeManager
	{
		public PartialMapTypeManager(@NonNull StandardLibrary standardLibrary) {
			super(standardLibrary);
		}
	}

	public static class PartialSpecializedTypeManager extends AbstractSpecializedTypeManager
	{
		public PartialSpecializedTypeManager(@NonNull StandardLibrary standardLibrary) {
			super(standardLibrary);
		}
	}

	public static class PartialTupleTypeManager extends AbstractTupleTypeManager
	{
		public PartialTupleTypeManager(@NonNull StandardLibrary standardLibrary) {
			super(standardLibrary);
		}
	}

	private @NonNull Map<@NonNull String, @NonNull WeakReference<org.eclipse.ocl.pivot.@NonNull Package>> ePackageMap = new WeakHashMap<>();		// Keys are interned // XXX Unify with CompleteModel
	// private Map<org.eclipse.ocl.pivot.@NonNull Package, @NonNull WeakReference<org.eclipse.ocl.pivot.@NonNull Package>> asPackageMap = null;
	private /*@LazyNonNull*/ Map<org.eclipse.ocl.pivot.@NonNull Package, @NonNull List<org.eclipse.ocl.pivot.@NonNull Package>> extensions = null;
	private /*@LazyNonNull*/ org.eclipse.ocl.pivot.Class classType = null;
	private /*@LazyNonNull*/ org.eclipse.ocl.pivot.Class enumerationType = null;

	private org.eclipse.ocl.pivot.@Nullable Package orphanage = null;

	private boolean libraryLoadInProgress = false;			// true to lock out dynamic resolveSuperClasses

	/**
	 * @since 7.0
	 */
	public void addExtension(org.eclipse.ocl.pivot.@NonNull Package basePackage, org.eclipse.ocl.pivot.@NonNull Package extensionPackage) {
		Map<org.eclipse.ocl.pivot.@NonNull Package, @NonNull List<org.eclipse.ocl.pivot.@NonNull Package>> extensions2 = extensions;
		if (extensions2 == null) {
			extensions = extensions2 = new HashMap<>();
		}
		List<org.eclipse.ocl.pivot.@NonNull Package> list = extensions2.get(basePackage);
		if (list == null) {
			list = new ArrayList<>();
			extensions2.put(basePackage, list);
		}
		list.add(extensionPackage);
	}

	@Override
	public void addOrphanClass(org.eclipse.ocl.pivot.@NonNull Class pivotElement) {		// XXX promote
		assert pivotElement.eContainer() == null;
		if (pivotElement.getGeneric() != null) {
			assert pivotElement.getGeneric().getGeneric() == null;
		}
		else {
			assert (pivotElement instanceof LambdaType)
			|| (pivotElement instanceof TupleType);
		}
		org.eclipse.ocl.pivot.@NonNull Package orphanage = getOrphanage();
		pivotElement.setOwningPackage(orphanage);
	}

	/**
	 * @since 7.0
	 */
	public synchronized void addPackage(org.eclipse.ocl.pivot.@NonNull Package execPackage, org.eclipse.ocl.pivot.@Nullable Package extendedPackage) {
		String uri = execPackage.getURI();
		assert uri != null;
		String internedURI = uri.intern();
		@SuppressWarnings("unused")
		WeakReference<org.eclipse.ocl.pivot.@NonNull Package> oldExecPackage = ePackageMap.put(internedURI, new WeakReference<>(execPackage));
		//		if ((oldExecPackage != null) && (oldExecPackage != execPackage)) {
		//			Iterable<ExecutorType> newTypes = execPackage.getOwnedType();
		//			for (DomainType oldType : oldExecPackage.getOwnedType()) {
		//				-- check for type compatibility
		//			}
		//		}
	}

	@Override
	public @Nullable Type basicGetBehavioralType(@NonNull Type type) {
		if (type instanceof DataType) {
			return ((DataType)type).getBehavioralClass();
		}
		return null;
	}

	@Override
	public org.eclipse.ocl.pivot.@Nullable Class basicGetLibraryClass(@NonNull String className) {
		Map<org.eclipse.ocl.pivot.@NonNull Package, @NonNull List<org.eclipse.ocl.pivot.@NonNull Package>> extensions2 = extensions;
		if (extensions2 != null) {
			for (@NonNull List<org.eclipse.ocl.pivot.@NonNull Package> packages : extensions2.values()) {
				for (org.eclipse.ocl.pivot.@NonNull Package extensionPackage : packages) {
					org.eclipse.ocl.pivot.Class executorType = extensionPackage.getOwnedClass(className);
					if (executorType != null) {
						return executorType;
					}
				}
			}
		}
		return null;
	}

	@Override
	public org.eclipse.ocl.pivot.@Nullable Package basicGetOrphanage() {
		return orphanage;
	}

	public org.eclipse.ocl.pivot.@NonNull Class createClass(@NonNull NormalizedTemplateParameter... typeParameters) {
			ClassImpl asClass = (ClassImpl)PivotFactory.eINSTANCE.createClass();
	//		initClass(asClass, eClassifier, typeId, flags, typeParameters);
	//		asClass.setESObject(eClassifier);
			asClass.setName(PivotConstants.ORPHANAGE_NAME);
		//	if (typeId != null) {
		//		asClass.setTypeId(typeId);
		//	}
			asClass.setIsAbstract(true);
			initTemplateParameters(asClass, typeParameters);
		//	/*Ecore*/FlatModel flatModel = getFlatModel();					// XXX Migrate to initFragments
		//	FlatClass flatClass = flatModel./*Ecore*/getFlatClass(asClass);
		//	asClass.setFlatClass(flatClass);
		//	PACKAGE.get
			return asClass;
		}

	/**
	 * @since 7.0
	 */
	@Deprecated
	public org.eclipse.ocl.pivot.@NonNull Class createClass(/*@NonNull*/ EClass eMetaClass, /*@NonNull*/ EClassifier eClassifier,
			@Nullable TypeId typeId, int flags, @NonNull TemplateParameter @Nullable ... typeParameters) {
		return createClass(eMetaClass, eClassifier, null, typeId, flags, typeParameters);
	}

	/**
	 * @since 7.0
	 */
	public org.eclipse.ocl.pivot.@NonNull Class createClass(/*@NonNull*/ EClass eMetaClass, /*@NonNull*/ EClassifier eClassifier,
			@Nullable String instanceClassName, @Nullable TypeId typeId, int flags, @NonNull TemplateParameter @Nullable ... typeParameters) {
		assert eMetaClass != null;
		assert eClassifier != null;
		ClassImpl asClass = (ClassImpl)PivotFactory.eINSTANCE.create(eMetaClass);
		initClass(asClass, eClassifier, instanceClassName, typeId, flags, typeParameters);
		return asClass;
	}

	@Override
	protected @NonNull CollectionTypeManager createCollectionTypeManager() {
		return new PartialCollectionTypeManager(this);
	}

	/**
	 * @since 7.0
	 */
	public @NonNull Constraint createConstraint(org.eclipse.ocl.pivot.@NonNull Class asClass, /*@NonNull*/ EOperation eOperation, @NonNull String name, @NonNull String body) {
		assert eOperation != null;
		ConstraintImpl constraint = (ConstraintImpl)PivotFactory.eINSTANCE.createConstraint();
		ExpressionInOCL expressionInOCL = PivotFactory.eINSTANCE.createExpressionInOCL();
		StringLiteralExp stringLiteral = PivotFactory.eINSTANCE.createStringLiteralExp();
		stringLiteral.setStringSymbol(body);
		stringLiteral.setType(getStringType());
		expressionInOCL.setOwnedBody(stringLiteral);
		expressionInOCL.setType(getBooleanType());
		constraint.setName(name);
		constraint.setIsCallable(true);
		constraint.setOwnedSpecification(expressionInOCL);
		constraint.setESObject(eOperation);
		asClass.getOwnedInvariants().add(constraint);
		return constraint;
	}

	@Override
	protected @NonNull EntryTypeManager createEntryTypeManager() {
		return new PartialEntryTypeManager(this);
	}

	/**
	 * @since 7.0
	 */
	public @NonNull Enumeration createEnumeration(/*@NonNull*/ EEnum eEnum) {
		assert eEnum != null;
		EnumerationImpl asClass = (EnumerationImpl)PivotFactory.eINSTANCE.createEnumeration();
		initClass(asClass, eEnum, null, null, 0);
		return asClass;
	}

	/**
	 * @since 7.0
	 */
	public @NonNull EnumerationLiteral createEnumerationLiteral(/*@NonNull*/ EEnumLiteral eEnumLiteral, @NonNull Enumeration asEnumeration, int ordinal) {
		assert eEnumLiteral != null;
		EnumerationLiteralImpl asEnumerationLiteral = (EnumerationLiteralImpl)PivotFactory.eINSTANCE.createEnumerationLiteral();
		asEnumerationLiteral.setName(eEnumLiteral.getName());
		asEnumerationLiteral.setESObject(eEnumLiteral);
	//	asEnumerationLiteral.setOrdinal(ordinal);
	//	asEnumeration.getOwnedLiterals().add(asEnumerationLiteral);
		return asEnumerationLiteral;
	}

	@Override
	protected @NonNull EcoreFlatModel createFlatModel() {
		return new EcoreFlatModel(this);
	}

	/**
	 * @since 7.0
	 */
	public @NonNull FlatFragment createFragment(org.eclipse.ocl.pivot.@NonNull Class derivedClass, org.eclipse.ocl.pivot.@NonNull Class baseClass) {
		return new FlatFragment(derivedClass.getFlatClass(this), baseClass.getFlatClass(this));
	}

	@Override
	protected @NonNull IdResolver createIdResolver() {
		Executor executor = ThreadLocalExecutor.basicGetExecutor();
		if (executor != null) {
			return executor.getIdResolver();
		}
		EnvironmentFactory environmentFactory = ThreadLocalExecutor.basicGetEnvironmentFactory();
		if (environmentFactory != null) {
			return environmentFactory.getIdResolver();
		}
		assert executor != null;			// XXX ok ThreadLocalExecutor.getEnvironmentFactory() should have come first
		return executor.getIdResolver();
	}

	/**
	 * Create an iteration. asType may be null for a self-dependent templating that is set later.
	 * @since 7.0
	 *
	public @NonNull Iteration createIteration(org.eclipse.ocl.pivot.@NonNull Class asClass, @NonNull EOperation eOperation, @NonNull ParameterDescriptor @NonNull [] iteratorDescriptors, @NonNull ParameterDescriptor @NonNull [] parameterDescriptors, @NonNull Type asType,
			int operationFlagsAndIndex, @NonNull TemplateParameters typeParameters, @Nullable LibraryFeature implementation) {
		return createIteration(asClass, eOperation.getName(), iteratorDescriptors, parameterDescriptors, asType,
			operationFlagsAndIndex, typeParameters, implementation);
	} */

	/**
	 * Create an iteration. asType may be null for a self-dependent templating that is set later.
	 * @since 7.0
	 */
	public @NonNull Iteration createIteration(org.eclipse.ocl.pivot.@NonNull Class asClass, @NonNull EOperation eOperation, @NonNull ParameterDescriptor @NonNull [] iteratorDescriptors, @NonNull ParameterDescriptor @NonNull [] parameterDescriptors, @NonNull Type asType,
			int operationFlagsAndIndex, @NonNull TemplateParameters typeParameters, @Nullable LibraryFeature implementation) {
		return createIteration(asClass, eOperation.getName(), iteratorDescriptors, parameterDescriptors, asType,
			operationFlagsAndIndex, typeParameters, implementation);
	}

	/**
	 * Create an iteration. asType may be null for a self-dependent templating that is set later.
	 * @since 7.0
	 */
	public @NonNull Iteration createIteration(org.eclipse.ocl.pivot.@NonNull Class asClass, @NonNull String name, @NonNull ParameterDescriptor @NonNull [] iteratorDescriptors, @NonNull ParameterDescriptor @NonNull [] parameterDescriptors, @NonNull Type asType,
			int operationFlagsAndIndex, @NonNull TemplateParameters typeParameters, @Nullable LibraryFeature implementation) {
	//	return new ExecutorOperation(name, parameterDescriptors, asClass, index, typeParameters, implementation);
		Iteration asIteration = PivotFactory.eINSTANCE.createIteration();
		asIteration.setName(name);
		asIteration.setType(asType);		// OclInvalid if set later for nested specialization
	//	asIteration.setESObject(eOperation);
	//	asIteration.setIndex(index);
		asIteration.setImplementation(implementation);
	//	XXX iterators
		int n = 0;
		if (typeParameters.parametersSize() > 0) {
			List<@NonNull TemplateParameter> asTemplateParameters = PivotUtil.getOwnedTemplateParametersList(asIteration, true);
			for (int i = 0; i < typeParameters.parametersSize(); i++) {
			//	Type type = typeParameters.get(i);		// XXX
				TemplateParameter asTemplateParameter = PivotFactory.eINSTANCE.createTemplateParameter();
				asTemplateParameter.setName("_" + n++);
			//	asTemplateParameter.setType(type);
			//	asTemplateParameter.setTemplateParameterId(templateParameter.getTemplateParameterId());
				asTemplateParameters.add(asTemplateParameter);
			}
		}
		if (iteratorDescriptors != null) {
			for (int i = 0; i < iteratorDescriptors.length; i++) {
				@NonNull Type iteratorType = iteratorDescriptors[i].getType();
				Parameter asIterator = PivotFactory.eINSTANCE.createParameter();
				asIterator.setName("_" + n++);
				asIterator.setType(iteratorType);
				if ((i == iteratorDescriptors.length-1) && ((operationFlagsAndIndex & AbstractTables.HasAccumulator) != 0)) {
					asIteration.setOwnedAccumulator(asIterator);
				}
				else {
					asIteration.getOwnedIterators().add(asIterator);
				}
			}
		}
		if (parameterDescriptors != null) {
			for (int i = 0; i < parameterDescriptors.length; i++) {
				@NonNull Type parameterType = parameterDescriptors[i].getType();
				Parameter asParameter = PivotFactory.eINSTANCE.createParameter();
				asParameter.setName("_" + n++);
				asParameter.setType(parameterType);
				asIteration.getOwnedParameters().add(asParameter);
			}
		}
		setOperationFlagsAndIndex(asIteration, operationFlagsAndIndex);
		asClass.getOwnedOperations().add(asIteration);
		return asIteration;
	}

	public @NonNull Iteration createIteration(org.eclipse.ocl.pivot.@NonNull Class asClass, /*@NonNull*/ EOperation eOperation,
			@NonNull ParameterTypes iteratorParameterTypes, @NonNull ParameterTypes parameterTypes,
			@NonNull Type asType, int operationFlagsAndIndex, @NonNull TemplateParameters typeParameters, @NonNull LibraryIteration implementation) {
		String name = eOperation.getName();
		assert name != null;
		// iteratorParameterTypes
		return createIteration(asClass, eOperation, name, parameterTypes, asType, operationFlagsAndIndex, typeParameters, implementation);
	}

	private @NonNull Iteration createIteration(org.eclipse.ocl.pivot.@NonNull Class asClass, @Nullable EOperation eOperation, @NonNull String name, @NonNull ParameterTypes parameterTypes, @NonNull Type asType,
			int operationFlagsAndIndex, @NonNull TemplateParameters typeParameters, @Nullable LibraryIteration implementation) {
		Iteration asIteration = PivotFactory.eINSTANCE.createIteration();
		asIteration.setName(name);
		asIteration.setType(asType);		// OclInvalid if set later for nested specialization
		if (eOperation != null) {
			((IterationImpl)asIteration).setESObject(eOperation);
		}
	//	asOperation.setIndex(index);
		asIteration.setImplementation(implementation);
		int n = 0;
		if (typeParameters.parametersSize() > 0) {
			List<@NonNull TemplateParameter> asTemplateParameters = PivotUtil.getOwnedTemplateParametersList(asIteration, true);
			for (int i = 0; i < typeParameters.parametersSize(); i++) {
				TemplateParameter asTemplateParameter = typeParameters.get(i);
				asTemplateParameters.add(asTemplateParameter);
			}
		}
		// iteratorParameterTypes
	//	if (parameterTypes != null) {
			for (int i = 0; i < parameterTypes.size(); i++) {
				@NonNull Type parameterType = parameterTypes.getType(i);
				Parameter asParameter = PivotFactory.eINSTANCE.createParameter();
				asParameter.setName("_" + n++);
				asParameter.setType(parameterType);
				asIteration.getOwnedParameters().add(asParameter);
			}
	//	}
		setOperationFlagsAndIndex(asIteration, operationFlagsAndIndex);
		asClass.getOwnedOperations().add(asIteration);
		return asIteration;
	}

	@Override
	protected @NonNull JavaTypeManager createJavaTypeManager() {
		return new PartialJavaTypeManager(this);
	}

	/**
	 * @since 7.0
	 */
	public @NonNull TypedElement createLambdaParameter(@NonNull String name, @NonNull Type type, boolean isRequired) {
		return LambdaTypeManager.createCandidateLambdaParameter(name, type, isRequired);
	}

	@Override
	protected @NonNull LambdaTypeManager createLambdaTypeManager() {
		return new PartialLambdaTypeManager(this);
	}

	@Override
	protected @NonNull MapTypeManager createMapTypeManager() {
		return new PartialMapTypeManager(this);
	}

	/**
	 * @since 7.0
	 */
	public @NonNull BuiltInModel createModel(org.eclipse.ocl.pivot.@NonNull Package asPackage) {
		return new BuiltInModel(this, asPackage);
	}

	/**
	 * @since 7.0
	 */
	public @NonNull NormalizedTemplateParameter createNormalizedTemplateParameter(int index, @NonNull String name) {
		NormalizedTemplateParameterImpl asTemplateParameter = (NormalizedTemplateParameterImpl)PivotFactory.eINSTANCE.createNormalizedTemplateParameter();
		asTemplateParameter.setName(name);
		return asTemplateParameter;
	}

	/**
	 * Create an operation. asType may be null for a self-dependent templating that is set later.
	 * @since 7.0
	 */
	public @NonNull Operation createOperation(org.eclipse.ocl.pivot.@NonNull Class asClass, @NonNull String name, @Nullable Precedence precedence, @NonNull ParameterDescriptor @NonNull [] parameterDescriptors, @NonNull Type asType,
			int operationFlagsAndIndex, @NonNull TemplateParameters typeParameters, @Nullable LibraryFeature implementation) {
		return createOperation(asClass, null, name, precedence, parameterDescriptors, asType, operationFlagsAndIndex, typeParameters, implementation);
	}

	/**
	 * Create an operation. asType may be null for a self-dependent templating that is set later.
	 * @since 7.0
	 */
	public @NonNull Operation createOperation(org.eclipse.ocl.pivot.@NonNull Class asClass, /*@NonNull*/ EOperation eOperation, @NonNull ParameterDescriptor @Nullable [] parameterDescriptors, @NonNull Type asType,
			int operationFlagsAndIndex, @NonNull TemplateParameters typeParameters, @Nullable LibraryFeature implementation) {
		String name = eOperation.getName();
		assert name != null;
		return createOperation(asClass, eOperation, name, null, parameterDescriptors, asType, operationFlagsAndIndex, typeParameters, implementation);
	}

	private @NonNull Operation createOperation(org.eclipse.ocl.pivot.@NonNull Class asClass, @Nullable EOperation eOperation, @NonNull String name, @Nullable Precedence precedence, @NonNull ParameterDescriptor @Nullable [] parameterDescriptors, @NonNull Type asType,
			int operationFlagsAndIndex, @NonNull TemplateParameters typeParameters, @Nullable LibraryFeature implementation) {
		Operation asOperation = PivotFactory.eINSTANCE.createOperation();
		asOperation.setName(name);
		asOperation.setType(asType);		// OclInvalid if set later for nested specialization
		if (eOperation != null) {
			((OperationImpl)asOperation).setESObject(eOperation);
		}
	//	asOperation.setIndex(index);
		asOperation.setImplementation(implementation);
		asOperation.setPrecedence(precedence);
	//	if ((operationFlagsAndIndex & AbstractTables.LeftAssociative) != 0) {
	//		asOperation.setPrecedence(getPrecedence(asClass, AssociativityKind.LEFT));
	//	}
	//	if ((operationFlagsAndIndex & AbstractTables.RightAssociative) != 0) {
	//		asOperation.setPrecedence(getPrecedence(asClass, AssociativityKind.RIGHT));
	//	}
		int n = 0;
		if (typeParameters.parametersSize() > 0) {
			List<@NonNull TemplateParameter> asTemplateParameters = PivotUtil.getOwnedTemplateParametersList(asOperation, true);
			for (int i = 0; i < typeParameters.parametersSize(); i++) {
				TemplateParameter asTemplateParameter = typeParameters.get(i);
				asTemplateParameters.add(asTemplateParameter);
			}
		}
		if (parameterDescriptors != null) {
			for (int i = 0; i < parameterDescriptors.length; i++) {
				@NonNull Type parameterType = parameterDescriptors[i].getType();
				Parameter asParameter = PivotFactory.eINSTANCE.createParameter();
				asParameter.setName("_" + n++);
				asParameter.setType(parameterType);
				asOperation.getOwnedParameters().add(asParameter);
			}
		}
		setOperationFlagsAndIndex(asOperation, operationFlagsAndIndex);
		asClass.getOwnedOperations().add(asOperation);
		return asOperation;
	}

	public void createOpposite(@NonNull String name, @NonNull Property asProperty) {
		installImplicitOppositeProperty(asProperty, name);
	}

	public void setParameters(@NonNull Operation asOperation, @NonNull Type @NonNull ... parameterDescriptors) {
		List<@NonNull Parameter> asParameters = PivotUtil.getOwnedParametersList(asOperation);
		List<@NonNull TemplateParameter> asTemplateParameters = asOperation.basicGetOwnedTemplateParameters();
		int n = asTemplateParameters != null ? asTemplateParameters.size() : 0;
		for (@NonNull Type parameterType : parameterDescriptors) {
			Parameter asParameter = PivotFactory.eINSTANCE.createParameter();
			asParameter.setName("_" + n++);
			asParameter.setType(parameterType);
			asParameters.add(asParameter);
		}
	}

	/**
	 * @since 7.0
	 */
	@Deprecated
	public @NonNull Property createOppositeProperty(org.eclipse.ocl.pivot.@NonNull Class asClass, @NonNull String name, org.eclipse.ocl.pivot.@NonNull Class asType, int propertyFlagsAndIndex, /*@NonNull*/ EStructuralFeature zzeFeature) {
		assert zzeFeature != null;
		return createOppositeProperty(asClass, name, asType, propertyFlagsAndIndex);
	}

	/**
	 * @since 7.0
	 */
	public @NonNull Property createOppositeProperty(org.eclipse.ocl.pivot.@NonNull Class asClass, @NonNull String name, org.eclipse.ocl.pivot.@NonNull Class asType, int propertyFlagsAndIndex) {
	//	EcoreLibraryOppositeProperty oppositeProperty = new EcoreLibraryOppositeProperty(eFeature);
	//	return new ExecutorPropertyWithImplementation(name, executorType, propertyIndex, oppositeProperty);
		Property asProperty = PivotFactory.eINSTANCE.createProperty();
		asProperty.setName(name);
		asProperty.setType(asType);
	//	asProperty.setIndex(propertyIndex);
	//	asProperty.setImplementation(implementation);
		setPropertyFlagsAndIndex(asProperty, propertyFlagsAndIndex);
		asClass.getOwnedProperties().add(asProperty);
		return asProperty;
	}

	/**
	 * @since 7.0
	 */
	@Deprecated
	public org.eclipse.ocl.pivot.@NonNull Package createPackage(/*@NonNull*/ EPackage ePackage, @Nullable PackageId zzpackageId) {
		return createPackage(ePackage);
	}

	/**
	 * @since 7.0
	 */
	public org.eclipse.ocl.pivot.@NonNull Package createPackage(/*@NonNull*/ EPackage ePackage) {
		// XXX ?? if ePackage.eResource() is a LazyXMIidAssigningResource configure its Tables
		assert ePackage != null;
		org.eclipse.ocl.pivot.Package asPackage;
		if (PivotUtil.isLibrary(ePackage)) {
			asPackage = PivotFactory.eINSTANCE.createLibrary();
		}
		else {
			asPackage = PivotFactory.eINSTANCE.createPackage();
		}
		asPackage.setName(ePackage.getName());
		asPackage.setNsPrefix(ePackage.getNsPrefix());
		asPackage.setURI(ePackage.getNsURI());
	//	asPackage.setPackageId(packageId != null ? packageId : IdManager.getPackageId(ePackage));
		((PackageImpl)asPackage).setESObject(ePackage);
		asPackage.getPackageId();			// XXX
		return asPackage;
	}

	/**
	 * @param asLibrary
	 * @since 7.0
	 */
	public @NonNull Precedence createPrecedence(org.eclipse.ocl.pivot.@NonNull Package asLibrary, @NonNull String name, @NonNull AssociativityKind kind) {
		Precedence asPrecedence = PivotUtil.createPrecedence(name, kind);
		((Library)asLibrary).getOwnedPrecedences().add(asPrecedence);
		return asPrecedence;
	}

	/**
	 * @since 7.0
	 */
	public @NonNull Property createProperty(org.eclipse.ocl.pivot.@NonNull Class asClass, @NonNull String name, @NonNull Type asType, int propertyFlagsAndIndex, @NonNull LibraryProperty implementation) {
	//	return new ExecutorPropertyWithImplementation(name, asClass, propertyIndex, implementation);
		PropertyImpl asProperty = (PropertyImpl)PivotFactory.eINSTANCE.createProperty();
		asProperty.setName(name);
		asProperty.setType(asType);
		asProperty.setImplementation(implementation);
		setPropertyFlagsAndIndex(asProperty, propertyFlagsAndIndex);
		asClass.getOwnedProperties().add(asProperty);
		return asProperty;
	}

	/**
	 * @since 7.0
	 */
	public @NonNull Property createProperty(org.eclipse.ocl.pivot.@NonNull Class asClass, /*@NonNull*/ EStructuralFeature eFeature, @NonNull Type asType, int propertyFlagsAndIndex) {
		assert eFeature != null;
		PropertyImpl asProperty = (PropertyImpl)PivotFactory.eINSTANCE.createProperty();
		asProperty.setESObject(eFeature);
		asProperty.setName(eFeature.getName());
		asProperty.setType(asType);
	//	asProperty.setImplementation(implementation);
		setPropertyFlagsAndIndex(asProperty, propertyFlagsAndIndex);
		asClass.getOwnedProperties().add(asProperty);
		return asProperty;
	}

	public @NonNull Resource createResource(@NonNull Model model) {
		URI uri = URI.createURI(model.getExternalURI() + PivotConstants.DOT_OCL_AS_FILE_EXTENSION);
		Resource resource = BuiltInASResourceFactory.INSTANCE.createResource(uri);
		resource.getContents().add(model);						// and invoke setLoaded()
		return resource;
	}

	@Override
	protected @NonNull SpecializedTypeManager createSpecializedTypeManager() {
		return new PartialSpecializedTypeManager(this);
	}

	/**
	 * @since 7.0
	 */
	public @NonNull TemplateParameter createTemplateParameter(@NonNull String name) {
		return PivotUtil.createTemplateParameter(name);
	}

	/**
	 * @since 7.0
	 */
	@Deprecated
	public @NonNull NormalizedTemplateParameter createTemplateParameter(int index, @NonNull String name) {
		return createNormalizedTemplateParameter(index, name);
	}

	@Override
	protected @NonNull TupleTypeManager createTupleTypeManager() {
		return new PartialTupleTypeManager(this);
	}

/*	protected void debugCheckSuperClasses(org.eclipse.ocl.pivot.@NonNull Class specializedClass) {
		UniqueList<String> names = new UniqueList<>();
		for (org.eclipse.ocl.pivot.@NonNull Class superClass : PivotUtil.getSuperClasses(specializedClass)) {
			boolean added = names.add(superClass.getName());
			assert added;		// XXX Set(String) inherits UniqueCollection(T), UniqueCollection(String)
		}
	} */

	public void freeze(@NonNull Resource resource) {
		libraryLoadInProgress  = false;
		((ASResource)resource).setSaveable(false);
	}

	@Override
	public @NonNull BagType getBagType() {
		return (BagType) OCLstdlibTables.Types._Bag;
	}

	@Override
	public @NonNull BooleanType getBooleanType() {
		return (BooleanType) OCLstdlibTables.Types._Boolean;
	}

	@Override
	public org.eclipse.ocl.pivot.@NonNull Class getClassType() {
		Map<org.eclipse.ocl.pivot.@NonNull Package, @NonNull List<org.eclipse.ocl.pivot.@NonNull Package>> extensions2 = extensions;
		if (extensions2 == null) {
			throw new IllegalStateException("No extension package registered to define Class type"); //$NON-NLS-1$
		}
		if (classType != null) {
			return classType;
		}
		classType = basicGetLibraryClass(TypeId.CLASS_NAME);
		if (classType != null) {
			return classType;
		}
		throw new IllegalStateException("No extension package defines Class type"); //$NON-NLS-1$
	}

	/**
	 * @since 7.0
	 */
	@Override
	public @NonNull CollectionType getCollectionType() {
		return (CollectionType) OCLstdlibTables.Types._Collection;
	}

	protected org.eclipse.ocl.pivot.@NonNull Class getCommonTupleType(@NonNull TupleType thisType, @NonNull Type thatType) {
		if (thisType != thatType) {
			return getOclAnyType();
		}
		return thisType;				// XXX missing code
	}

	@Override
	public @NonNull EntryType getEntryType() {
	//	return (EntryType) OCLstdlibTables.Types._Entry;
		throw new UnsupportedOperationException();
	}

	@Override
	public org.eclipse.ocl.pivot.@NonNull Class getEnumerationType() {
		Map<org.eclipse.ocl.pivot.@NonNull Package, @NonNull List<org.eclipse.ocl.pivot.@NonNull Package>> extensions2 = extensions;
		if (extensions2 == null) {
			throw new IllegalStateException("No extension package registered to define Enumeration type"); //$NON-NLS-1$
		}
		if (enumerationType != null) {
			return enumerationType;
		}
		enumerationType = basicGetLibraryClass(TypeId.ENUMERATION_NAME);
		if (enumerationType != null) {
			return enumerationType;
		}
		throw new IllegalStateException("No extension package defines Enumeration type"); //$NON-NLS-1$
	}

	@Override
	public @NonNull FlatClass getFlatClass(org.eclipse.ocl.pivot.@NonNull Class type) {
		return ((ClassImpl)type).getFlatClass();
	}

	@Override
	public @NonNull EcoreFlatModel getFlatModel() {
		return (EcoreFlatModel)super.getFlatModel();
	}

	@Override
	public @NonNull PrimitiveType getIntegerType() {
		return (PrimitiveType) OCLstdlibTables.Types._Integer;
	}

	@Override
	public @NonNull MapType getMapType() {
		return (MapType) OCLstdlibTables.Types._Map;
	}

/*	@Override
	public org.eclipse.ocl.pivot.@Nullable Class getNestedType(org.eclipse.ocl.pivot.@NonNull Package parentPackage, @NonNull String name) {
		org.eclipse.ocl.pivot.Class nestedType = NameUtil.getNameable(parentPackage.getOwnedClasses(), name);
		if (nestedType != null) {
			return nestedType;
		}
		nestedType = getPivotType(name);
		return nestedType;
	} */

	@Override
	public org.eclipse.ocl.pivot.Package getNsURIPackage(@NonNull String nsURI) {
		WeakReference<org.eclipse.ocl.pivot.@NonNull Package> weakReference = ePackageMap.get(nsURI.intern());
		if (weakReference == null) {
			return null;
		}
		return weakReference.get();
	}

	/**
	 * @since 1.14
	 */
	@Override
	public @NonNull Set<@NonNull String> getNsURIs() {
		return ePackageMap.keySet();
	}

	@Override
	public @NonNull AnyType getOclAnyType() {
		return (AnyType) OCLstdlibTables.Types._OclAny;
	}

	@Override
	public org.eclipse.ocl.pivot.@NonNull Class getOclComparableType() {
		return OCLstdlibTables.Types._OclComparable;
	}

	@Override
	public org.eclipse.ocl.pivot.@NonNull Class getOclElementType() {
		return OCLstdlibTables.Types._OclElement;
	}

	/**
	 * @since 1.1
	 */
	@Override
	public org.eclipse.ocl.pivot.@NonNull Class getOclEnumerationType() {
		return OCLstdlibTables.Types._OclEnumeration;
	}

	@Override
	public @NonNull Operation getOclInvalidOperation() {
		throw new UnsupportedOperationException();
	}

	/**
	 * @since 1.4
	 */
	@Override
	public @NonNull Property getOclInvalidProperty() {
		throw new UnsupportedOperationException();
	}

	@Override
	public @NonNull InvalidType getOclInvalidType() {
		return (InvalidType) OCLstdlibTables.Types._OclInvalid;
	}

	@Override
	public org.eclipse.ocl.pivot.@NonNull Class getOclLambdaType() {
		return OCLstdlibTables.Types._OclLambda;
	}

	@Override
	public org.eclipse.ocl.pivot.@NonNull Class getOclMessageType() {
		return OCLstdlibTables.Types._OclMessage;
	}

	@Override
	public org.eclipse.ocl.pivot.@NonNull Class getOclSelfType() {
		return OCLstdlibTables.Types._OclSelf;
	}

	/**
	 * @since 1.1
	 */
	@Override
	public org.eclipse.ocl.pivot.@NonNull Class getOclStereotypeType() {
		return OCLstdlibTables.Types._OclStereotype;
	}

	@Override
	public org.eclipse.ocl.pivot.@NonNull Class getOclSummableType() {
		return OCLstdlibTables.Types._OclSummable;
	}

	@Override
	public org.eclipse.ocl.pivot.@NonNull Class getOclTupleType() {
		return OCLstdlibTables.Types._OclTuple;
	}

	@Override
	public org.eclipse.ocl.pivot.@NonNull Class getOclTypeType() {
		return OCLstdlibTables.Types._OclType;
	}

	@Override
	public @NonNull VoidType getOclVoidType() {
		return (VoidType) OCLstdlibTables.Types._OclVoid;
	}

	@Override
	public @NonNull CollectionType getOrderedCollectionType() {
		return (CollectionType) OCLstdlibTables.Types._OrderedCollection;
	}

	@Override
	public @NonNull OrderedSetType getOrderedSetType() {
		return (OrderedSetType) OCLstdlibTables.Types._OrderedSet;
	}

	@Override
	public org.eclipse.ocl.pivot.@NonNull Package getOrphanage() {
		return ClassUtil.requireNonNull(orphanage);
	}

/*	@Override
	public org.eclipse.ocl.pivot.@NonNull Package getOrphanage() {
		org.eclipse.ocl.pivot.Package orphanage2 = orphanage;
		if (orphanage2 == null) {
		//	Model asModel = PivotUtil.getContainingModel(asPackage);
		//	org.eclipse.ocl.pivot.@NonNull Package orphanage2 = Orphanage.getLocalOrphanPackage(asModel);
			orphanage = orphanage2 = new Orphanage(PivotConstants.ORPHANAGE_NAME, PivotConstants.ORPHANAGE_PREFIX, PivotConstants.ORPHANAGE_URI);
		}
		return orphanage2;
	} */

/*	@Override
	public org.eclipse.ocl.pivot.@NonNull Package getOrphanage() {			// XXX promote ??
		org.eclipse.ocl.pivot.Package orphanage2 = orphanage;
		assert orphanage2 != null;
/ *		if (orphanage2 == null) {
			throw new UnsupportedOperationException();
			orphanage2 = orphanage = environmentFactory.getMetamodelManager().createOrphanage();
			@SuppressWarnings("unused") CompletePackage completePackage = completeModel.getCompletePackage(orphanage2);
		//	OrphanCompletePackageImpl orphanCompletePackage2 = getOrphanCompletePackage();
		//	package2completePackage.put(orphanage2, orphanCompletePackage2);
		//	packageURI2completePackage.put(PivotConstants.ORPHANAGE_URI, orphanCompletePackage2);
			Model orphanModel = PivotUtil.getContainingModel(orphanage2);
			//	didAddPartialModel(orphanModel);
			assert completeModel.getPartialModels().contains(orphanModel);
		//	PartialPackages partialPackages = getOrphanCompletePackage().getPartialPackages();
		//	orphanage2.addPackageListener(partialPackages);
		//	for (org.eclipse.ocl.pivot.@NonNull Package asPackage : PivotUtil.getOwnedPackages(orphanage2)) {
		//		didAddPackage(asPackage);
		//	}
		} * /
		return orphanage2;
	} */

	@Override
	public org.eclipse.ocl.pivot.@NonNull Package getPackage() {
		return OCLstdlibTables.PACKAGE;
	}

//	@Override
	public synchronized org.eclipse.ocl.pivot.@Nullable Package getPackage(@NonNull EPackage ePackage) {
		String nsURI = ePackage.getNsURI();
		return nsURI != null ? weakGet(ePackageMap, nsURI.intern()) : null;
	}

	private Precedence getPrecedence(org.eclipse.ocl.pivot.@NonNull Class asClass, @NonNull AssociativityKind kind) {
		Library asLibrary = (Library)asClass.getOwningPackage();
		for (Precedence precedence : asLibrary.getOwnedPrecedences()) {
			if (precedence.getAssociativity() == kind) {
				return precedence;
			}
		}
		return null;
	}

	@Override
	public org.eclipse.ocl.pivot.@NonNull Class getPrimaryClass(org.eclipse.ocl.pivot.@NonNull Class asClass) {
		return asClass;
	}

	@Override
	public @NonNull Type getPrimaryType(@NonNull Type asType) {
		return asType;
	}

	@Override
	public @NonNull PrimitiveType getRealType() {
		return (PrimitiveType) OCLstdlibTables.Types._Real;
	}

	@Override
	public @NonNull SequenceType getSequenceType() {
		return (SequenceType) OCLstdlibTables.Types._Sequence;
	}

	@Override
	public @NonNull SetType getSetType() {
		return (SetType) OCLstdlibTables.Types._Set;
	}

	@Override
	public @NonNull Type getSpecializedType(@NonNull Type type, @Nullable TemplateArguments substitutions) {
		if ((substitutions == null) || substitutions.isEmpty()) {
			return type;
		}
		TemplateParameter asTemplateParameter = type.isTemplateParameter();
		if ((asTemplateParameter instanceof NormalizedTemplateParameter) && (substitutions instanceof BasicTemplateSpecialization)) {
			int index = ((NormalizedTemplateParameter)asTemplateParameter).getIndex();
			BasicTemplateSpecialization templateSpecialization = (BasicTemplateSpecialization)substitutions;
			Type boundType = templateSpecialization.basicGet(index);
			if (boundType == null) {
				TemplateParameterization templateParameterization = templateSpecialization.getTemplateParameterization();
				boundType = templateParameterization.get(index);
			}
			return boundType;
		}
		else if (asTemplateParameter != null) {
			Type boundType = substitutions.get(asTemplateParameter);
			org.eclipse.ocl.pivot.Class asClass = boundType != null ? boundType.isClass() : null;
			return asClass != null ? asClass : type;
		}
		else if (type instanceof CollectionType) {
			CollectionType collectionType = (CollectionType)type;
			CollectionType genericType = PivotUtil.getGenericElement(collectionType);
			Type elementType = getSpecializedType(ClassUtil.requireNonNull(collectionType.getElementType()), substitutions);
			return getCollectionType(genericType, elementType, collectionType.isIsNullFree(), collectionType.getLowerValue(), collectionType.getUpperValue());
		}
		else if (type instanceof EntryType) {
			EntryType entryType = (EntryType)type;
			Type keyType = getSpecializedType(ClassUtil.requireNonNull(entryType.getKeyType()), substitutions);
			Type valueType = getSpecializedType(ClassUtil.requireNonNull(entryType.getValueType()), substitutions);
			EntryTypeArguments typeArguments = createEntryTypeArguments(keyType, entryType.isKeysAreNullFree(), valueType, entryType.isValuesAreNullFree());
			return getEntryType(typeArguments);
		}
		else if (type instanceof MapType) {
			MapType mapType = (MapType)type;
			Type keyType = getSpecializedType(ClassUtil.requireNonNull(mapType.getKeyType()), substitutions);
			Type valueType = getSpecializedType(ClassUtil.requireNonNull(mapType.getValueType()), substitutions);
			MapTypeArguments mapTypeArguments = createMapTypeArguments(keyType, mapType.isKeysAreNullFree(), valueType, mapType.isValuesAreNullFree(), null);
			return getMapType(mapTypeArguments);
		}
		else if (type instanceof TupleType) {
			return getTupleTypeManager().getTupleType((TupleType) type, substitutions);
		}
		else if (type instanceof LambdaType) {
			LambdaType lambdaType = (LambdaType)type;
			LambdaParameter context = PivotUtil.getOwnedContext(lambdaType);
			List<@NonNull LambdaParameter> parameters = PivotUtil.getOwnedParametersList(lambdaType);
			LambdaParameter result = PivotUtil.getOwnedResult(lambdaType);
			return getLambdaType(context, parameters, result, substitutions);
		}
		else if (type instanceof org.eclipse.ocl.pivot.Class) {
			//
			//	Get the bindings of the type.
			//
			org.eclipse.ocl.pivot.Class genericType = PivotUtil.getGenericElement((org.eclipse.ocl.pivot.Class)type);
			//
			//	Prepare the template argument list, one template argument per template parameter.
			//
			List<@NonNull TemplateParameter> asTemplateParameters = genericType.basicGetOwnedTemplateParameters();
			if (asTemplateParameters != null) {
				List<@NonNull Type> templateArguments = new ArrayList<@NonNull Type>(asTemplateParameters.size());
				for (@NonNull TemplateParameter templateParameter : asTemplateParameters) {
					Type templateArgument = substitutions.get(templateParameter);
					templateArguments.add(templateArgument != null ? templateArgument : templateParameter);
				}
				return getSpecializedType(genericType, templateArguments);
			}
		}
		return type;
	}

	/**
	 * @since 7.0
	 */
//	@Override
	@Override
	public org.eclipse.ocl.pivot.@NonNull Class getSpecializedType(org.eclipse.ocl.pivot.@NonNull Class genericClass,
			@NonNull List<@NonNull ? extends Type> templateArguments) {
		assert genericClass == getPrimaryType(genericClass);			// Conforms that OCLmetamodel has been loaded
		return getSpecializedTypeManager().getSpecializedType(genericClass, templateArguments);
	}

	@Override
	public @NonNull PrimitiveType getStringType() {
		return (PrimitiveType) OCLstdlibTables.Types._String;
	}

	public @NonNull Type getTemplateParameter(@NonNull TypedElement asTypedElement, @NonNull TemplateParameter asTemplateParameter) {
		TemplateParameterization templateParameterization = TemplateParameterization.getTemplateParameterization(asTypedElement);
		return templateParameterization.get(asTemplateParameter.getTemplateParameterId().getIndex());
	}

	public @NonNull Property getTuplePart(@NonNull String name, @NonNull Type type, boolean isRequired) {
		Property asPart = PivotUtil.createProperty(name, type);
		asPart.setIsRequired(isRequired);
		return asPart;
	}

	@Override
	public @NonNull CollectionType getUniqueCollectionType() {
		return (CollectionType) OCLstdlibTables.Types._UniqueCollection;
	}

	@Override
	public @NonNull PrimitiveType getUnlimitedNaturalType() {
		return (PrimitiveType) OCLstdlibTables.Types._UnlimitedNatural;
	}

	private void initClass(@NonNull ClassImpl asClass, @NonNull EClassifier eClassifier, @Nullable String instanceClassName, @Nullable TypeId typeId, int flags, @NonNull TemplateParameter @Nullable... typeParameters) {
		asClass.setESObject(eClassifier);
		asClass.setName(eClassifier.getName());
		if (typeId != null) {
			asClass.setTypeId(typeId);
		}
		asClass.setInstanceClassName(instanceClassName);
		asClass.setIsAbstract((flags & FlatClass.ABSTRACT) != 0);
		initTemplateParameters(asClass, typeParameters);
		/*Ecore*/FlatModel flatModel = getFlatModel();					// XXX Migrate to initFragments
		FlatClass flatClass = flatModel./*Ecore*/getFlatClass(asClass);
		asClass.setFlatClass(flatClass);
	}

	/**
	 * @since 7.0
	 */
	public void initLiterals(@NonNull Enumeration asEnumeration, @NonNull EnumerationLiteral @NonNull [] asEnumerationLiterals) {
		List<EnumerationLiteral> asLiterals = asEnumeration.getOwnedLiterals();
		for (@NonNull EnumerationLiteral asEnumerationLiteral : asEnumerationLiterals) {
			asLiterals.add(asEnumerationLiteral);
		}
	}

	/**
	 * @since 7.0
	 */
	@Deprecated
	public void initPackage(org.eclipse.ocl.pivot.@NonNull Package asPackage, org.eclipse.ocl.pivot./*@NonNull*/ Class @NonNull [] asClasses, @NonNull NormalizedTemplateParameter... typeParameters) {
		BuiltInModel asModel = (BuiltInModel) PivotUtil.getContainingModel(asPackage);
		initPackage(asModel, asPackage, asClasses, typeParameters);
	}

	/**
	 * @since 7.0
	 */
	public void initPackage(@NonNull BuiltInModel asModel, org.eclipse.ocl.pivot.@NonNull Package asPackage, org.eclipse.ocl.pivot.@Nullable Class @NonNull [] asClasses, @NonNull NormalizedTemplateParameter... typeParameters) {
		// FIXME commented @NonNull worksaround https://github.com/eclipse-jdt/eclipse.jdt.core/issues/4448
		libraryLoadInProgress = true;
		setOrphanage(asModel.getOrphanage());
		if ((typeParameters != null) && (typeParameters.length > 0)) {
			ClassImpl asOrphanClass = (ClassImpl)PivotFactory.eINSTANCE.createClass();			// XXX common up with Orphanage
			asOrphanClass.setName(PivotConstants.ORPHANAGE_NAME);
			asOrphanClass.setIsAbstract(true);
			initTemplateParameters(asOrphanClass, typeParameters);
			assert orphanage != null;
			PivotUtil.getOwnedClassesList(orphanage).add(asOrphanClass);
		}
		EObject ePackage = asPackage.getESObject();
		List<org.eclipse.ocl.pivot.@NonNull Class> ownedClasses = PivotUtil.getOwnedClassesList(asPackage);
		for (org.eclipse.ocl.pivot.Class asClass : asClasses) {
			if (asClass != null) {			// null for synthetic Entry tables classes
				EObject eClass = asClass.getESObject();
				if (eClass.eContainer() == ePackage) {
					ownedClasses.add(asClass);
				}
			}
		}
		addPackage(asPackage, null);
	}

	private <T extends CollectionType> void initTemplateParameters(@NonNull TemplateableElement pivotType, @NonNull TemplateParameter @Nullable... templateParameters) {
		if ((templateParameters != null) && (templateParameters.length > 0)) {
			List<@NonNull TemplateParameter> asTemplateParameters = PivotUtil.getOwnedTemplateParametersList(pivotType, true);
			for (@NonNull TemplateParameter templateParameter : templateParameters) {
				asTemplateParameters.add(templateParameter);
			}
		}
	}

	@Override
	public void resolveSuperClasses(org.eclipse.ocl.pivot.@NonNull Class specializedClass, org.eclipse.ocl.pivot.@NonNull Class unspecializedClass) {
		if (!libraryLoadInProgress) {		// Static xxxTables has static superClasses() init
			List<@NonNull TemplateArgument> specializedTemplateArguments = specializedClass.basicGetOwnedTemplateArguments();
			for (org.eclipse.ocl.pivot.@NonNull Class superClass : PivotUtil.getSuperClasses(unspecializedClass)) {
				List<@NonNull TemplateArgument> superTemplateArguments = superClass.basicGetOwnedTemplateArguments();
				if (superTemplateArguments != null) {
					List<@NonNull TemplateArgument> superSpecializedTemplateArguments = new ArrayList<>();
					for (@NonNull TemplateArgument superTemplateArgument : superTemplateArguments) {
						TemplateArgument superSpecializedTemplateArgument = null;
						Type superActual = PivotUtil.getActual(superTemplateArgument);
						if (specializedTemplateArguments != null) {
							for (@NonNull TemplateArgument specializedTemplateArgument : specializedTemplateArguments) {
								TemplateParameter specializedFormal = PivotUtil.getFormal(specializedTemplateArgument);
								TemplateParameterId specializedTemplateParameterId = specializedFormal.getTemplateParameterId();
								int specializedIndex = specializedTemplateParameterId.getIndex();
								if (specializedFormal == superActual) {
									Type specializedActual = PivotUtil.getActual(specializedTemplateArgument);
									superSpecializedTemplateArgument = PivotUtil.createTemplateArgument(specializedActual, false);
									break;
								}
								else if (superActual instanceof NormalizedTemplateParameter) {
									int superIndex = ((NormalizedTemplateParameter)superActual).getIndex();
									if (specializedIndex == superIndex) {
										Type specializedActual = PivotUtil.getActual(specializedTemplateArgument);
										superSpecializedTemplateArgument = PivotUtil.createTemplateArgument(specializedActual, false);
										break;
									}
								}
							}
						}
						if (superSpecializedTemplateArgument != null) {
							superSpecializedTemplateArguments.add(superSpecializedTemplateArgument);
						}
					}
					org.eclipse.ocl.pivot.@NonNull Class genericSuperClass = PivotUtil.getGenericElement(superClass);
					if (genericSuperClass instanceof CollectionType) {
						CollectionType specializedCollection = (CollectionType)specializedClass;
						if (superSpecializedTemplateArguments.size() == 1) {
							Type templateArgument = superSpecializedTemplateArguments.get(0).getActual();
							if (templateArgument != null) {
								CollectionTypeArguments typeArguments = createCollectionTypeArguments((CollectionTypeId) genericSuperClass.getTypeId(), templateArgument,
									specializedCollection.isIsNullFree(), specializedCollection.getLowerValue(), specializedCollection.getUpperValue());
								org.eclipse.ocl.pivot.Class specializedSuperClass = getCollectionType(typeArguments);
								specializedClass.getSuperClasses().add(specializedSuperClass);
							}
						}
					}
					else if (genericSuperClass instanceof EntryType) {
						EntryType specializedEntry = (EntryType)specializedClass;
						if (superSpecializedTemplateArguments.size() == 2) {
							Type keyArgument = superSpecializedTemplateArguments.get(0).getActual();
							Type valueArgument = superSpecializedTemplateArguments.get(1).getActual();
							if ((keyArgument != null) && (valueArgument != null)) {
								EntryTypeArguments typeArguments = createEntryTypeArguments(keyArgument, specializedEntry.isKeysAreNullFree(), valueArgument, specializedEntry.isValuesAreNullFree());
								org.eclipse.ocl.pivot.Class specializedSuperClass = getEntryType(typeArguments);
								specializedClass.getSuperClasses().add(specializedSuperClass);
							}
						}
					}
					else if (genericSuperClass instanceof MapType) {
						MapType specializedMap = (MapType)specializedClass;
						if (superSpecializedTemplateArguments.size() == 2) {
							Type keyArgument = superSpecializedTemplateArguments.get(0).getActual();
							Type valueArgument = superSpecializedTemplateArguments.get(1).getActual();
							if ((keyArgument != null) && (valueArgument != null)) {
								MapTypeArguments typeArguments = createMapTypeArguments(keyArgument, specializedMap.isKeysAreNullFree(), valueArgument, specializedMap.isValuesAreNullFree(), null);
								org.eclipse.ocl.pivot.Class specializedSuperClass = getMapType(typeArguments);
								specializedClass.getSuperClasses().add(specializedSuperClass);
							}
						}
					}
					else {
						List<@NonNull Type> superTemplateArgumentList = new ArrayList<>(superSpecializedTemplateArguments.size());
						for (TemplateArgument superSpecializedTemplateArgument : superSpecializedTemplateArguments) {
							Type actual = superSpecializedTemplateArgument.getActual();
							if (actual != null) {
								superTemplateArgumentList.add(actual);
							}
						}
						org.eclipse.ocl.pivot.Class specializedSuperType = getSpecializedType(genericSuperClass, superTemplateArgumentList);
						specializedClass.getSuperClasses().add(specializedSuperType);
					}
				}
				else {
					org.eclipse.ocl.pivot.@NonNull Class primarySuperClass = getPrimaryClass(superClass);
					specializedClass.getSuperClasses().add(primarySuperClass);
				}
			}
		//	debugCheckSuperClasses(specializedClass);
		}
	}

	private void setOperationFlagsAndIndex(@NonNull Operation asOperation, int operationFlagsAndIndex) {
		//	asOperation.setIndex(operationFlagsAndIndex & AbstractTables.IndexMask);
		if ((operationFlagsAndIndex & AbstractTables.IsInvalidating) != 0) {
			asOperation.setIsInvalidating(true);
		}
		if ((operationFlagsAndIndex & AbstractTables.IsRequired) != 0) {
			asOperation.setIsRequired(true);
		}
		if ((operationFlagsAndIndex & AbstractTables.IsStatic) != 0) {
			asOperation.setIsStatic(true);
		}
		if ((operationFlagsAndIndex & AbstractTables.IsTransient) != 0) {
			asOperation.setIsTransient(true);
		}
		if ((operationFlagsAndIndex & AbstractTables.IsTypeof) != 0) {
			asOperation.setIsTypeof(true);
		}
		if ((operationFlagsAndIndex & AbstractTables.IsValidating) != 0) {
			asOperation.setIsValidating(true);
		}
	}

	protected void setOrphanage(org.eclipse.ocl.pivot.@NonNull Package orphanage) {
	//	assert this.orphanage == null;
		this.orphanage = orphanage;
	}

	private void setPropertyFlagsAndIndex(@NonNull Property asProperty, int propertyFlagsAndIndex) {
		//	asProperty.setIndex(propertyFlagsAndIndex & AbstractTables.IndexMask);
		if ((propertyFlagsAndIndex & AbstractTables.IsComposite) != 0) {
			asProperty.setIsComposite(true);
		}
		if ((propertyFlagsAndIndex & AbstractTables.IsDerived) != 0) {
			asProperty.setIsDerived(true);
		}
		if ((propertyFlagsAndIndex & AbstractTables.IsID) != 0) {
			asProperty.setIsID(true);
		}
		if ((propertyFlagsAndIndex & AbstractTables.IsImplicit) != 0) {
			asProperty.setIsImplicit(true);
		}
		if ((propertyFlagsAndIndex & AbstractTables.IsReadOnly) != 0) {
			asProperty.setIsReadOnly(true);
		}
		if ((propertyFlagsAndIndex & AbstractTables.IsRequired) != 0) {
			asProperty.setIsRequired(true);
		}
		if ((propertyFlagsAndIndex & AbstractTables.IsResolveProxies) != 0) {
			asProperty.setIsResolveProxies(true);
		}
		if ((propertyFlagsAndIndex & AbstractTables.IsStatic) != 0) {
			asProperty.setIsStatic(true);
		}
		if ((propertyFlagsAndIndex & AbstractTables.IsTransient) != 0) {
			asProperty.setIsTransient(true);
		}
		if ((propertyFlagsAndIndex & AbstractTables.IsUnsettable) != 0) {
			asProperty.setIsUnsettable(true);
		}
		if ((propertyFlagsAndIndex & AbstractTables.IsVolatile) != 0) {
			asProperty.setIsVolatile(true);
		}
	}

	/**
	 * Return the map.get(key).get() entry if there is one or null if not, removing any stale
	 * entry that may be encountered.
	 */
	private <K, V> @Nullable V weakGet(@NonNull Map<K, @NonNull WeakReference<V>> map, @NonNull K key) {
		WeakReference<V> ref = map.get(key);
		if (ref == null) {
			return null;
		}
		@Nullable V value = ref.get();
		if (value == null) {
			map.remove(key);
		}
		return value;
	}
}
