/*******************************************************************************
 * Copyright (c) 2010, 2026 Willink Transformations and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v2.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/epl-v20.html
 *
 * Contributors:
 *   E.D.Willink - initial API and implementation
 * 	 E.D.Willink (Obeo) - Bug 416287 - tuple-valued constraints
 * 	 E.D.Willink (CEA LIST) - Bug 425799 - validity view
 *******************************************************************************/
package org.eclipse.ocl.pivot.utilities;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.apache.log4j.Logger;
import org.eclipse.emf.common.notify.Notifier;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.EList;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EFactory;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EOperation;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.ETypeParameter;
import org.eclipse.emf.ecore.impl.DynamicEObjectImpl;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.resource.impl.ResourceImpl;
import org.eclipse.emf.ecore.util.EObjectContainmentEList;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.ecore.xmi.XMLResource;
import org.eclipse.jdt.annotation.NonNull;
import org.eclipse.jdt.annotation.Nullable;
import org.eclipse.ocl.common.OCLCommon;
import org.eclipse.ocl.pivot.Annotation;
import org.eclipse.ocl.pivot.AnyType;
import org.eclipse.ocl.pivot.AssociativityKind;
import org.eclipse.ocl.pivot.BagType;
import org.eclipse.ocl.pivot.CallExp;
import org.eclipse.ocl.pivot.CollectionItem;
import org.eclipse.ocl.pivot.CollectionKind;
import org.eclipse.ocl.pivot.CollectionLiteralExp;
import org.eclipse.ocl.pivot.CollectionLiteralPart;
import org.eclipse.ocl.pivot.CollectionRange;
import org.eclipse.ocl.pivot.CollectionType;
import org.eclipse.ocl.pivot.Comment;
import org.eclipse.ocl.pivot.CompleteClass;
import org.eclipse.ocl.pivot.CompleteModel;
import org.eclipse.ocl.pivot.CompletePackage;
import org.eclipse.ocl.pivot.Constraint;
import org.eclipse.ocl.pivot.DataType;
import org.eclipse.ocl.pivot.Detail;
import org.eclipse.ocl.pivot.Element;
import org.eclipse.ocl.pivot.ElementExtension;
import org.eclipse.ocl.pivot.EntryType;
import org.eclipse.ocl.pivot.EnumLiteralExp;
import org.eclipse.ocl.pivot.Enumeration;
import org.eclipse.ocl.pivot.EnumerationLiteral;
import org.eclipse.ocl.pivot.ExpressionInOCL;
import org.eclipse.ocl.pivot.Feature;
import org.eclipse.ocl.pivot.IfExp;
import org.eclipse.ocl.pivot.Import;
import org.eclipse.ocl.pivot.InvalidType;
import org.eclipse.ocl.pivot.IterableType;
import org.eclipse.ocl.pivot.IterateExp;
import org.eclipse.ocl.pivot.Iteration;
import org.eclipse.ocl.pivot.IteratorExp;
import org.eclipse.ocl.pivot.IteratorVariable;
import org.eclipse.ocl.pivot.KeyValueType;
import org.eclipse.ocl.pivot.LambdaParameter;
import org.eclipse.ocl.pivot.LambdaType;
import org.eclipse.ocl.pivot.LanguageExpression;
import org.eclipse.ocl.pivot.LetExp;
import org.eclipse.ocl.pivot.LetVariable;
import org.eclipse.ocl.pivot.LoopExp;
import org.eclipse.ocl.pivot.MapLiteralExp;
import org.eclipse.ocl.pivot.MapLiteralPart;
import org.eclipse.ocl.pivot.MapType;
import org.eclipse.ocl.pivot.Model;
import org.eclipse.ocl.pivot.NamedElement;
import org.eclipse.ocl.pivot.Namespace;
import org.eclipse.ocl.pivot.NavigationCallExp;
import org.eclipse.ocl.pivot.NormalizedTemplateParameter;
import org.eclipse.ocl.pivot.OCLExpression;
import org.eclipse.ocl.pivot.Operation;
import org.eclipse.ocl.pivot.OperationCallExp;
import org.eclipse.ocl.pivot.OppositePropertyCallExp;
import org.eclipse.ocl.pivot.OrderedSetType;
import org.eclipse.ocl.pivot.Package;
import org.eclipse.ocl.pivot.Parameter;
import org.eclipse.ocl.pivot.ParameterVariable;
import org.eclipse.ocl.pivot.PivotFactory;
import org.eclipse.ocl.pivot.PivotPackage;
import org.eclipse.ocl.pivot.PivotTables;
import org.eclipse.ocl.pivot.Precedence;
import org.eclipse.ocl.pivot.PrimitiveType;
import org.eclipse.ocl.pivot.Property;
import org.eclipse.ocl.pivot.PropertyCallExp;
import org.eclipse.ocl.pivot.ResultVariable;
import org.eclipse.ocl.pivot.SelfType;
import org.eclipse.ocl.pivot.SequenceType;
import org.eclipse.ocl.pivot.SetType;
import org.eclipse.ocl.pivot.ShadowExp;
import org.eclipse.ocl.pivot.ShadowPart;
import org.eclipse.ocl.pivot.StandardLibrary;
import org.eclipse.ocl.pivot.Stereotype;
import org.eclipse.ocl.pivot.StereotypeExtender;
import org.eclipse.ocl.pivot.StringLiteralExp;
import org.eclipse.ocl.pivot.TemplateArgument;
import org.eclipse.ocl.pivot.TemplateParameter;
import org.eclipse.ocl.pivot.TemplateableElement;
import org.eclipse.ocl.pivot.TupleLiteralExp;
import org.eclipse.ocl.pivot.TupleLiteralPart;
import org.eclipse.ocl.pivot.TupleType;
import org.eclipse.ocl.pivot.Type;
import org.eclipse.ocl.pivot.TypeExp;
import org.eclipse.ocl.pivot.TypedElement;
import org.eclipse.ocl.pivot.Variable;
import org.eclipse.ocl.pivot.VariableDeclaration;
import org.eclipse.ocl.pivot.VariableExp;
import org.eclipse.ocl.pivot.VoidType;
import org.eclipse.ocl.pivot.evaluation.Executor;
import org.eclipse.ocl.pivot.ids.OperationId;
import org.eclipse.ocl.pivot.ids.PackageId;
import org.eclipse.ocl.pivot.ids.TypeId;
import org.eclipse.ocl.pivot.internal.ClassImpl;
import org.eclipse.ocl.pivot.internal.TypedElementImpl;
import org.eclipse.ocl.pivot.internal.library.PartialStandardLibrary;
import org.eclipse.ocl.pivot.internal.library.ecore.EcoreExecutorManager;
import org.eclipse.ocl.pivot.internal.manager.Orphanage;
import org.eclipse.ocl.pivot.internal.manager.PivotExecutorManager;
import org.eclipse.ocl.pivot.internal.resource.ASResourceFactoryRegistry;
import org.eclipse.ocl.pivot.internal.resource.BuiltInASResourceFactory;
import org.eclipse.ocl.pivot.internal.resource.ProjectMap;
import org.eclipse.ocl.pivot.internal.scoping.EnvironmentView.DiagnosticWrappedException;
import org.eclipse.ocl.pivot.internal.utilities.AS2Moniker;
import org.eclipse.ocl.pivot.internal.utilities.External2AS;
import org.eclipse.ocl.pivot.internal.utilities.PivotConstantsInternal;
import org.eclipse.ocl.pivot.internal.utilities.PivotObjectImpl;
import org.eclipse.ocl.pivot.library.LibraryFeature;
import org.eclipse.ocl.pivot.messages.StatusCodes.Severity;
import org.eclipse.ocl.pivot.options.PivotValidationOptions;
import org.eclipse.ocl.pivot.resource.ProjectManager;
import org.eclipse.ocl.pivot.util.PivotPlugin;
import org.eclipse.ocl.pivot.utilities.AbstractTables.BuiltInModel;
import org.eclipse.ocl.pivot.values.IntegerValue;
import org.eclipse.ocl.pivot.values.InvalidValueException;
import org.eclipse.ocl.pivot.values.Unlimited;
import org.eclipse.ocl.pivot.values.UnlimitedNaturalValue;

import com.google.common.collect.Iterables;

/**
 * @since 7.0
 */
public class PivotUtil implements PivotConstants
{
	private static final Logger logger = Logger.getLogger(PivotUtil.class);

	/**
	 * If DEBUG_DEPRECATIONS is set active debugDeprecation() returns false causing debugged deprecations
	 * to fail their assertions.
	 *
	 * @since 7.0
	 */
	public static final TracingOption DEBUG_DEPRECATIONS = new TracingOption(PivotPlugin.PLUGIN_ID, "debug/deprecation"); //$NON-NLS-1$

	/**
	 * Prefix to be emitted by errPrintln. Initially null, set non-null at the start of some context such as a test. Set
	 * null again once emitted as a prefix.
	 * @since 7.0
	 */
	public static @Nullable String contextLine = "No-context";	// Typically unused init to suppress first blank line

	/**
	 * Set false to allow debug messages to be emitted to System.err.
	 *
	 * @since 7.0
	 */
	public static boolean noDebug = true;

	/**
	 * The start time of a test as updated by debugReset().
	 */
	private static long startTime = System.currentTimeMillis();

	/**
	 * The unresolvedConstrainingClasses Class instance is installed as the TemplateParameter.constrainingClasses
	 * during parsing until their pivots are resolved.
	 */
	private static org.eclipse.ocl.pivot.@Nullable Class unresolvedConstrainingClasses = null;

	/**
	 * @since 7.0
	 */
	@SuppressWarnings("serial")
	public static class ContainmentArrayList<T> extends ArrayList<T> {}


	/**
	 * In TemplateParameter order.
	 *
	 * @since 7.0
	 *
	public static class TemplateArgumentComparator implements Comparator<@NonNull TemplateArgument>
	{
		public static Comparator<@NonNull TemplateArgument> INSTANCE = new TemplateArgumentComparator();

		@Override
		public int compare(@NonNull TemplateArgument o1, @NonNull TemplateArgument o2) {	// XXX simplify ? obsolete
			TemplateParameter f1 = o1.getFormal();
			TemplateParameter f2 = o2.getFormal();
			int i1 = f1.getOwningTemplateableElement().getOwnedTemplateParameters().indexOf(f1);
			int i2 = f2.getOwningTemplateableElement().getOwnedTemplateParameters().indexOf(f2);
			return i1 - i2;
		}
	} */

	/**
	 * @since 7.0
	 */
	public static void addDetail(@NonNull Element asElement, @NonNull String annotationName, @NonNull String detailName, String value) {
		Annotation asAnnotation = getAnnotation(asElement, annotationName);
		addDetail(asAnnotation, detailName, value);
	}

	/**
	 * @since 7.0
	 */
	public static void addDetail(@NonNull Annotation asAnnotation, @NonNull String detailName, String value) {
		List<@NonNull Detail> asDetails = getOwnedDetails(asAnnotation);
		Detail asDetail = NameUtil.getNameable(asDetails, detailName);
		if (asDetail == null) {
			asDetail = createDetail(detailName, value);
			asDetails.add(asDetail);
		}
		List<String> values = asDetail.getValues();
		values.clear();
		values.add(value);
	}


	/**
	 * @since 7.0
	 */
	public static @NonNull URI appendASExtensionSuffix(@NonNull URI uri) {
		String fileExtension = uri.fileExtension();
		assert !fileExtension.endsWith(AS_EXTENSION_SUFFIX);
		return uri.trimFileExtension().appendFileExtension(fileExtension + AS_EXTENSION_SUFFIX);
	}

	/**
	 * @since 7.0
	 */
	@Deprecated
	public static boolean assertIsNormalizedType(/*@NonNull*/ Type asType) {
		if (asType instanceof NormalizedTemplateParameter) {
			return true;
		}
		if (!(asType instanceof TemplateParameter)) {
			return true;
		}
		if (!(asType.getESObject() instanceof ETypeParameter)) {
			return true;
		}
		System.out.println("assertIsNormalizedType " + ((ETypeParameter)asType.getESObject()).getEBounds().size());
		if (!((ETypeParameter)asType.getESObject()).getEBounds().isEmpty()) {
			return true;
		}
		if (!((asType instanceof NormalizedTemplateParameter) || !(asType instanceof TemplateParameter) || !(asType.getESObject() instanceof ETypeParameter) || !((ETypeParameter)asType.getESObject()).getEBounds().isEmpty())) {
			System.out.println("assertIsNormalizedType " + NameUtil.debugSimpleName(asType) + " " + asType);
		}
		assert (asType instanceof NormalizedTemplateParameter) || !(asType instanceof TemplateParameter) || !(asType.getESObject() instanceof ETypeParameter) || !((ETypeParameter)asType.getESObject()).getEBounds().isEmpty();
		return true;
	}

	/**
	 * @since 7.0
	 */
	public static boolean assertIsNormalizedType(@NonNull StandardLibrary standardLibrary, @NonNull Type asType) {
		if (asType instanceof NormalizedTemplateParameter) {
			EObject eContainer1 = asType.eContainer();
			EObject eContainer2 = eContainer1 != null ? eContainer1.eContainer() : null;
			org.eclipse.ocl.pivot.Package orphanage = standardLibrary.basicGetOrphanage();
			assert eContainer2 == orphanage : "NormalizedTemplateParameter '" + asType + "' is from wrong standard library";
			return true;
		}
		else if (asType instanceof TemplateParameter) {
			Type asContainingType = PivotUtil.getContainingType(((TemplateParameter)asType).getOwningTemplateableElement());
			Type asPrimaryContainingType = standardLibrary.getPrimaryType(asContainingType);
			if (asPrimaryContainingType != asContainingType) {
				asPrimaryContainingType = standardLibrary.getPrimaryType(asContainingType);
				asContainingType = standardLibrary.getPrimaryType(asContainingType);
			}
			assert asPrimaryContainingType == asContainingType : "TemplateParameter '" + asType + "' is not a primary TemplateParameter";
			return true;
		}
		else {
			Type asPrimaryType = standardLibrary.getPrimaryType(asType);
			if (asPrimaryType != asType) {
				asPrimaryType = standardLibrary.getPrimaryType(asType);
			}
			assert asPrimaryType == asType : asType.eClass().getName() + " '" + asType + "' is not a primary type";
			return true;
		}
	/*	if (!(asType instanceof TemplateParameter)) {
			return true;
		}
		if (!(asType.getESObject() instanceof ETypeParameter)) {
			return true;
		}
		System.out.println("assertIsNormalizedType " + ((ETypeParameter)asType.getESObject()).getEBounds().size());
		if (!((ETypeParameter)asType.getESObject()).getEBounds().isEmpty()) {
			return true;
		}
		if (!((asType instanceof NormalizedTemplateParameter) || !(asType instanceof TemplateParameter) || !(asType.getESObject() instanceof ETypeParameter) || !((ETypeParameter)asType.getESObject()).getEBounds().isEmpty())) {
			System.out.println("assertIsNormalizedType " + NameUtil.debugSimpleName(asType) + " " + asType);
		}
		assert (asType instanceof NormalizedTemplateParameter) || !(asType instanceof TemplateParameter) || !(asType.getESObject() instanceof ETypeParameter) || !((ETypeParameter)asType.getESObject()).getEBounds().isEmpty();
		return true; */
	}

	/**
	 * @since 7.0
	 */
	public static @Nullable Annotation basicGetAnnotation(@NonNull Element asElement, @NonNull String annotationName) {
		for (Element element : asElement.getOwnedAnnotations()) {
			if (element instanceof Annotation) {
				Annotation asAnnotation = (Annotation)element;
				if (annotationName.equals(asAnnotation.getName())) {
					return asAnnotation;
				}
			}
		}
		return null;
	}

	/**
	 * @since 7.0
	 */
	public static org.eclipse.ocl.pivot.@Nullable Class basicGetBehavioralClass(@NonNull StandardLibrary standardLibrary, @NonNull Class<?> instanceClass) {
		if (instanceClass == boolean.class) {
			return standardLibrary.getBooleanType();
		}
		if (instanceClass == byte.class) {
			return standardLibrary.getIntegerType();
		}
		if (instanceClass == char.class) {
			return standardLibrary.getIntegerType();
		}
		if (instanceClass == double.class) {
			return standardLibrary.getRealType();
		}
		if (instanceClass == float.class) {
			return standardLibrary.getRealType();
		}
		if (instanceClass == int.class) {
			return standardLibrary.getIntegerType();
		}
		if (instanceClass == long.class) {
			return standardLibrary.getIntegerType();
		}
		if (instanceClass == short.class) {
			return standardLibrary.getIntegerType();
		}
		if (instanceClass == BigDecimal.class) {
			return standardLibrary.getRealType();
		}
		if (instanceClass == BigInteger.class) {
			return standardLibrary.getIntegerType();
		}
		if (instanceClass == Boolean.class) {
			return standardLibrary.getBooleanType();
		}
		if (instanceClass == Byte.class) {
			return standardLibrary.getIntegerType();
		}
		if (instanceClass == Character.class) {
			return standardLibrary.getIntegerType();
		}
		if (instanceClass == Double.class) {
			return standardLibrary.getRealType();
		}
		if (instanceClass == Float.class) {
			return standardLibrary.getRealType();
		}
		if (instanceClass == Integer.class) {
			return standardLibrary.getIntegerType();
		}
		if (instanceClass == Long.class) {
			return standardLibrary.getIntegerType();
		}
		if (instanceClass == Short.class) {
			return standardLibrary.getIntegerType();
		}
		if (instanceClass == String.class) {
			return standardLibrary.getStringType();
		}
		return null;
	}

	/**
	 * @since 7.0
	 */
	public static org.eclipse.ocl.pivot.@Nullable Class basicGetContainingClass(@Nullable Element element) {
		for (EObject eObject = element; eObject != null; eObject = eObject.eContainer()) {
			if (eObject instanceof org.eclipse.ocl.pivot.Class) {
				return (org.eclipse.ocl.pivot.Class)eObject;
			}
		}
		return null;
	}

	/**
	 * @since 7.0
	 */
	public static @Nullable Constraint basicGetContainingConstraint(@Nullable Element element) {
		for (EObject eObject = element; eObject != null; eObject = eObject.eContainer()) {
			if (eObject instanceof Constraint) {
				return (Constraint)eObject;
			}
		}
		return null;
	}

	/**
	 * @since 7.0
	 */
	public static @Nullable ExpressionInOCL basicGetContainingExpressionInOCL(@Nullable Element element) {
		for (EObject eObject = element; eObject != null; eObject = eObject.eContainer()) {
			if (eObject instanceof ExpressionInOCL) {
				return (ExpressionInOCL)eObject;
			}
		}
		return null;
	}

	/**
	 * @since 7.0
	 */
	public static @Nullable Model basicGetContainingModel(@NonNull EObject element) {
		for (EObject eObject = element; eObject != null; eObject = eObject.eContainer()) {
			if (eObject instanceof Model) {
				return (Model)eObject;
			}
		}
		return null;
	}

	/**
	 * @since 7.0
	 */
	public static @Nullable Namespace basicGetContainingNamespace(@NonNull EObject element) {
		for (EObject eObject = element; eObject != null; eObject = eObject.eContainer()) {
			if (eObject instanceof Namespace) {
				return (Namespace)eObject;
			}
		}
		return null;
	}

	/**
	 * @since 7.0
	 */
	public static @Nullable Operation basicGetContainingOperation(@Nullable EObject element) {
		for (EObject eObject = element; eObject != null; eObject = eObject.eContainer()) {
			if (eObject instanceof Operation) {
				return (Operation)eObject;
			}
		}
		return null;
	}

	/**
	 * @since 7.0
	 */
	public static org.eclipse.ocl.pivot.@Nullable Package basicGetContainingPackage(@Nullable EObject element) {
		for (EObject eObject = element; eObject != null; eObject = eObject.eContainer()) {
			if (eObject instanceof org.eclipse.ocl.pivot.Package) {
				return (org.eclipse.ocl.pivot.Package)eObject;
			}
		}
		return null;
	}

	/**
	 * @since 7.0
	 */
	public static @Nullable TemplateableElement basicGetContainingTemplateableElement(@NonNull EObject element) {
		for (EObject eObject = element; eObject != null; eObject = eObject.eContainer()) {
			if (eObject instanceof TemplateableElement) {
				return (TemplateableElement)eObject;
			}
		}
		return null;
	}

	/**
	 * @since 7.0
	 */
	public static @Nullable Type basicGetContainingType(@Nullable EObject element) {
		if (element != null) {
			EObject eObject = element;
			while (true) {
				if (eObject instanceof Type) {
					return (Type)eObject;
				}
				EObject eContainer = eObject.eContainer();
				if (eContainer == null) {
					if (eObject instanceof ExpressionInOCL) {
						return ((ExpressionInOCL)eObject).getOwnedContext().getType();
					}
					break;
				}
				eObject = eContainer;
			}
		}
		return null;
	}

	/**
	 * @since 7.0
	 */
	public static @Nullable Detail basicGetDetail(@NonNull Element asElement, @NonNull String annotationName, @NonNull String detailName) {
		Annotation asAnnotation = basicGetAnnotation(asElement, annotationName);
		if (asAnnotation == null) {
			return null;
		}
		for (@NonNull Detail asDetail : getOwnedDetails(asAnnotation)) {
			if (detailName.equals(asDetail.getName())) {
				return asDetail;
			}
		}
		return null;
	}

	/**
	 * Return the Java Class used by Ecore for elements of asProperty, or null if not known.
	 * @since 7.0
	 */
	public static @Nullable Class<?> basicGetEcoreInstanceClass(@Nullable Property asProperty) {
		Class<?> instanceClass = null;
		if (asProperty != null) {
			EObject eTarget = asProperty.getESObject();
			if (eTarget instanceof EStructuralFeature) {
				EClassifier eType = ((EStructuralFeature)eTarget).getEType();
				if (eType != null) {
					instanceClass = eType.getInstanceClass();
				}
			}
		}
		return instanceClass;
	}

	/**
	 * @since 7.0
	 */
	public static @Nullable EnvironmentFactory basicGetEnvironmentFactory(@Nullable Object object) {
		EnvironmentFactory environmentFactory = ThreadLocalExecutor.basicGetEnvironmentFactory();
		return environmentFactory;
	}

	/**
	 * @since 7.0
	 */
	public static @Nullable LibraryFeature basicGetImplementation(@NonNull Operation localOperation) {
		LibraryFeature libraryFeature = localOperation.getImplementation();
		if (libraryFeature != null) {
			return libraryFeature;
		}
		String implementationClassName = localOperation.getImplementationClass();
		if (implementationClassName != null) {
			ClassLoader classLoader = localOperation.getClass().getClassLoader();
			if (classLoader != null) {
				try {
					Class<?> theClass = classLoader.loadClass(implementationClassName);
					if (theClass != null) {
						Field field = theClass.getField("INSTANCE");
						return (LibraryFeature) field.get(null);
					}
				} catch (Exception e) {
				}
			}
		}
		return null;
	}

	/**
	 * @since 1.7
	 */
	public static org.eclipse.ocl.pivot.@Nullable Class basicGetLowerBound(@NonNull TemplateParameter templateParameter) {
		List<org.eclipse.ocl.pivot.@NonNull Class> asConstrainingClasses = templateParameter.basicGetConstrainingClasses();
		return asConstrainingClasses != null ? asConstrainingClasses.get(0): null;
	}

	/**
	 * @since 7.0
	 */
	public static @Nullable Namespace basicGetNamespace(@Nullable EObject element) {
		for (EObject eObject = element; eObject != null; eObject = eObject.eContainer()) {
			if (eObject instanceof Model) {
				return null;
			}
			if (eObject instanceof Type) {
				return (Namespace) eObject;
			}
			if (eObject instanceof org.eclipse.ocl.pivot.Package) {
				return (Namespace) eObject;
			}
		}
		return null;
	}

	/**
	 * @since 7.0
	 */
	public static org.eclipse.ocl.pivot.@Nullable Package basicGetPackage(@NonNull EObject object) {
		for (EObject eObject = object; eObject != null; eObject = eObject.eContainer()) {
			if (eObject instanceof org.eclipse.ocl.pivot.Package) {
				return (org.eclipse.ocl.pivot.Package)eObject;
			}
		}
		return null;
	}

	/**
	 * @since 7.0
	 */
	public static @Nullable <T extends Element> T basicGetPivot(@NonNull Class<T> pivotClass, @Nullable Pivotable pivotableElement) {
		if (pivotableElement == null) {
			return null;
		}
		Element pivotElement = pivotableElement.getPivot();
		if (pivotElement == null) {
			return null;
		}
		return pivotClass.cast(pivotElement);
	}

	/**
	 * @since 7.0
	 */
	public static @Nullable Feature basicGetReferredFeature(@NonNull CallExp callExp) {
		Feature feature = null;
		if (callExp instanceof LoopExp) {
			feature = ((LoopExp)callExp).getReferredIteration();
		}
		else if (callExp instanceof OperationCallExp) {
			feature = ((OperationCallExp)callExp).getReferredOperation();
		}
		else if (callExp instanceof OppositePropertyCallExp) {
			Property referredOppositeProperty = ((OppositePropertyCallExp)callExp).getReferredProperty();
			feature = referredOppositeProperty != null ? referredOppositeProperty.getOpposite() : null;
		}
		else if (callExp instanceof PropertyCallExp) {
			feature = ((PropertyCallExp)callExp).getReferredProperty();
		}
		return feature;
	}

	/**
	 * @since 7.0
	 */
	public static @Nullable Operation basicGetReferredOperation(@NonNull CallExp callExp) {
		if (callExp instanceof LoopExp) {
			return ((LoopExp)callExp).getReferredIteration();
		}
		else if (callExp instanceof OperationCallExp) {
			return ((OperationCallExp)callExp).getReferredOperation();
		}
		else {
			return null;
		}
	}

	/**
	 * @since 7.0
	 */
	public static @Nullable ResourceSet basicGetResourceSet(@Nullable Object object) {
		if (object instanceof EObject) {
			Resource resource = ((EObject)object).eResource();
			return resource != null ? resource.getResourceSet() : null;
		}
		else if (object instanceof Resource) {
			return ((Resource)object).getResourceSet();
		}
		else if (object instanceof ResourceSet) {
			return (ResourceSet)object;
		}
		else {
			return null;
		}
	}

	/**
	 * @since 7.0
	 */
	public static @Nullable Property basicGetStatusTupleTypeStatusPart(@NonNull TupleType tupleType) {
		Property statusPart = NameUtil.getNameable(tupleType.getOwnedProperties(), STATUS_PART_NAME);
		if (statusPart == null) {
			return null;
		}
		return statusPart.getTypeId() == TypeId.BOOLEAN ? statusPart : null;
	}

	/**
	 * Check that expressionInOCL was successfully compiled. Throws an InvalidValueException explaining the problem
	 * if expressionInOCL has no contextVariable and has a StringLiteralExp bodyExpression.
	 */
	public static void checkExpression(@NonNull ExpressionInOCL expressionInOCL) {
		VariableDeclaration contextVariable = expressionInOCL.getOwnedContext();
		if (contextVariable == null) {
			OCLExpression bodyExpression = expressionInOCL.getOwnedBody();
			if (bodyExpression instanceof StringLiteralExp) {
				throw new InvalidValueException(((StringLiteralExp)bodyExpression).getStringSymbol());
			}
		}
	}

	public static void checkResourceErrors(@NonNull String message, @NonNull Resource resource) throws ParserException {
		List<Resource.@NonNull Diagnostic> errors = ClassUtil.requireNonNull(resource.getErrors());
		if (errors.size() > 0) {
			throw new SemanticException(formatResourceDiagnostics(errors, message, "\n"));
		}
	}

	/**
	 * @since 1.4
	 */
	public static void checkResourceWarnings(@NonNull String message, @NonNull Resource resource) throws ParserException {
		List<Resource.@NonNull Diagnostic> warnings = ClassUtil.requireNonNull(resource.getWarnings());
		if (warnings.size() > 0) {
			throw new SemanticException(formatResourceDiagnostics(warnings, message, "\n"));
		}
	}

	public static boolean conformsTo(@Nullable EClassifier targetType, @NonNull EClassifier contentType) {
		if (targetType == contentType) {
			return true;
		}
		if (!(targetType instanceof EClass)) {
			return false;
		}
		if (!(contentType instanceof EClass)) {
			return false;
		}
		return ((EClass) targetType).isSuperTypeOf((EClass) contentType);
	}

	public static boolean conformsTo(@Nullable EStructuralFeature eStructuralFeature, @NonNull EClassifier contentType) {
		if (eStructuralFeature == null) {			// Wildcard match all
			return true;
		}
		EClassifier targetType = eStructuralFeature.getEType();
		if (targetType == contentType) {
			return true;
		}
		if (!(targetType instanceof EClass)) {
			return false;
		}
		if (!(contentType instanceof EClass)) {
			return false;
		}
		return conformsTo(targetType, contentType);
	}

	public static @NonNull AnyType createAnyType(@NonNull String name) {
		AnyType pivotType = PivotFactory.eINSTANCE.createAnyType();
		pivotType.setName(name);
		return pivotType;
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull Annotation createAnnotation(@NonNull String annotationName) {
		Annotation asAnnotation = PivotFactory.eINSTANCE.createAnnotation();
		asAnnotation.setName(annotationName);
		return asAnnotation;
	}

	/**
	 * @since 1.3
	 */
	public static @NonNull AnyType createAnyType(/*@NonNull*/ EClass eClass) {
		AnyType pivotType = PivotFactory.eINSTANCE.createAnyType();
		pivotType.setName(eClass.getName());
		((PivotObjectImpl)pivotType).setESObject(eClass);
		return pivotType;
	}

	public static org.eclipse.ocl.pivot.@NonNull Class createClass(/*@NonNull*/ EClass eClass) {
		org.eclipse.ocl.pivot.Class pivotType = PivotFactory.eINSTANCE.createClass();
		pivotType.setName(eClass.getName());
		((PivotObjectImpl)pivotType).setESObject(eClass);
		return pivotType;
	}

	public static org.eclipse.ocl.pivot.@NonNull Class createClass(@NonNull String name) {
		org.eclipse.ocl.pivot.Class pivotType = PivotFactory.eINSTANCE.createClass();
		pivotType.setName(name);
		return pivotType;
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull CollectionItem createCollectionItem(@NonNull OCLExpression asItem) {
		CollectionItem collectionItem = PivotFactory.eINSTANCE.createCollectionItem();
		collectionItem.setOwnedItem(asItem);
		collectionItem.setType(asItem.getType());
		collectionItem.setIsRequired(asItem.isIsRequired());
		return collectionItem;
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull CollectionLiteralExp createCollectionLiteralExp(@NonNull CollectionType asType, @NonNull Iterable<CollectionLiteralPart> asParts) {
		CollectionLiteralExp collectionLiteralExp = PivotFactory.eINSTANCE.createCollectionLiteralExp();
		Iterables.addAll(collectionLiteralExp.getOwnedParts(), asParts);
		collectionLiteralExp.setType(asType);
		collectionLiteralExp.setKind(getCollectionKind(asType));
		collectionLiteralExp.setIsRequired(true);
		return collectionLiteralExp;
	}

	/**
	 * @since 7.0
	 */
	public static <T extends CollectionType> @NonNull T createCollectionType(@NonNull T genericCollectionType, @NonNull Type elementType,
			boolean isNullFree, @NonNull IntegerValue lower, @NonNull UnlimitedNaturalValue upper) {
		//
		assert genericCollectionType.getGeneric() == null;
//		assert genericCollectionType.getOwnedSignature() != null;
		assert genericCollectionType.getOwnedTemplateParameters().size() == 1;
		assert genericCollectionType.getOwnedTemplateParameters().get(0).eClass() == PivotPackage.Literals.TEMPLATE_PARAMETER;
		assert getGenericElement(genericCollectionType) == genericCollectionType;
		//
		EClass eClass = genericCollectionType.eClass();
		EFactory eFactoryInstance = eClass.getEPackage().getEFactoryInstance();
		@SuppressWarnings("unchecked") T specializedCollectionType = (T) eFactoryInstance.create(eClass);
		specializedCollectionType.setName(genericCollectionType.getName());
		specializedCollectionType.setGeneric(genericCollectionType);
		TemplateArgument templateArgument = createTemplateArgument(elementType, isNullFree);
		specializedCollectionType.getOwnedTemplateArguments().add(templateArgument);
		assert specializedCollectionType.getElementType() == elementType;
		specializedCollectionType.setLowerValue(lower);
		specializedCollectionType.setUpperValue(upper);
		// NB no superClasses
		return specializedCollectionType;
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull Comment createComment(@NonNull String comment) {
		Comment asComment = PivotFactory.eINSTANCE.createComment();
		asComment.setBody(comment);
		return asComment;
	}

	public static @NonNull DataType createDataType(/*@NonNull*/ EDataType eDataType) {
		DataType pivotType = PivotFactory.eINSTANCE.createDataType();
		pivotType.setName(eDataType.getName());
		((PivotObjectImpl)pivotType).setESObject(eDataType);
		return pivotType;
	}

	public static @NonNull DataType createDataType(@NonNull String name) {
		DataType pivotType = PivotFactory.eINSTANCE.createDataType();
		pivotType.setName(name);
		return pivotType;
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull Detail createDetail(@NonNull String name, String value) {
		Detail asDetail = PivotFactory.eINSTANCE.createDetail();
		asDetail.setName(name);
		asDetail.getValues().add(value);
		return asDetail;
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull EntryType createEntryType(@NonNull EntryType genericEntryType, @NonNull Type keyType, boolean keysAreNullFree, @NonNull Type valueType, boolean valuesAreNullFree) {
		assert getGenericElement(genericEntryType) == genericEntryType;
		//
		EntryType specializedEntryType = PivotFactory.eINSTANCE.createEntryType();
		specializedEntryType.setName(genericEntryType.getName());
		specializedEntryType.setGeneric(genericEntryType);
		List<@NonNull TemplateArgument> templateArguments = getOwnedTemplateArgumentsList(specializedEntryType, true);
		templateArguments.add(createTemplateArgument(keyType, keysAreNullFree));
		templateArguments.add(createTemplateArgument(valueType, valuesAreNullFree));
		assert specializedEntryType.getKeyType() == keyType;
		assert specializedEntryType.getValueType() == valueType;
		// NB no superClasses
		return specializedEntryType;
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull EnumLiteralExp createEnumLiteralExp(@NonNull EnumerationLiteral value) {
		EnumLiteralExp asEnumLiteralExp = PivotFactory.eINSTANCE.createEnumLiteralExp();
		asEnumLiteralExp.setReferredLiteral(value);
		asEnumLiteralExp.setType(value.getOwningEnumeration());
		asEnumLiteralExp.setIsRequired(true);
		return asEnumLiteralExp;
	}

	public static @NonNull Enumeration createEnumeration(/*@NonNull*/ EEnum eEnum) {
		Enumeration pivotType = PivotFactory.eINSTANCE.createEnumeration();
		pivotType.setName(eEnum.getName());
		((PivotObjectImpl)pivotType).setESObject(eEnum);
		return pivotType;
	}

	public static @NonNull Enumeration createEnumeration(@NonNull String name) {
		Enumeration pivotType = PivotFactory.eINSTANCE.createEnumeration();
		pivotType.setName(name);
		return pivotType;
	}

	public static @NonNull EnumerationLiteral createEnumerationLiteral(/*@NonNull*/ EEnumLiteral eEnumLiteral) {
		EnumerationLiteral pivotEnumerationLiteral = PivotFactory.eINSTANCE.createEnumerationLiteral();
		pivotEnumerationLiteral.setName(eEnumLiteral.getName());
		((PivotObjectImpl)pivotEnumerationLiteral).setESObject(eEnumLiteral);
		return pivotEnumerationLiteral;
	}

	public static @NonNull EnumerationLiteral createEnumerationLiteral(@NonNull String name) {
		EnumerationLiteral pivotEnumerationLiteral = PivotFactory.eINSTANCE.createEnumerationLiteral();
		pivotEnumerationLiteral.setName(name);
		return pivotEnumerationLiteral;
	}

	public static @NonNull ExpressionInOCL createExpressionInOCL(@Nullable Variable asContextVariable, @NonNull OCLExpression asExpression, /*@NonNull*/ Variable... asParameterVariables) {
		ExpressionInOCL asExpressionInOCL = PivotFactory.eINSTANCE.createExpressionInOCL();
		asExpressionInOCL.setOwnedContext(asContextVariable);
		if (asParameterVariables != null) {
			for (Variable asParameterVariable : asParameterVariables) {
				asExpressionInOCL.getOwnedParameters().add(asParameterVariable);
			}
		}
		asExpressionInOCL.setOwnedBody(asExpression);
		asExpressionInOCL.setType(asExpression.getType());
		asExpressionInOCL.setIsRequired(asExpression.isIsRequired());
		return asExpressionInOCL;
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull ExpressionInOCL createExpressionInOCLError(@NonNull String string) {
		ExpressionInOCL expressionInOCL = PivotFactory.eINSTANCE.createExpressionInOCL();
		StringLiteralExp stringLiteral = PivotFactory.eINSTANCE.createStringLiteralExp();
		stringLiteral.setStringSymbol(string); //createTupleValuedConstraint("false", null, string));
		expressionInOCL.setOwnedBody(stringLiteral);
		expressionInOCL.setType(stringLiteral.getType());
		return expressionInOCL;
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull Import createImport(@Nullable String name, @NonNull Namespace namespace) {
		Import asImport = PivotFactory.eINSTANCE.createImport();
		asImport.setName(name);
		asImport.setImportedNamespace(namespace);
		asImport.setXmiidVersion(PivotConstants.XMIIDS_CURRENT);
		return asImport;
	}

	public static @NonNull InvalidType createInvalidType(@NonNull String name) {
		InvalidType pivotType = PivotFactory.eINSTANCE.createInvalidType();
		pivotType.setName(name);
		return pivotType;
	}

	/**
	 * @since 1.3
	 */
	public static @NonNull InvalidType createInvalidType(/*@NonNull*/ EClass eClass) {
		InvalidType pivotType = PivotFactory.eINSTANCE.createInvalidType();
		pivotType.setName(eClass.getName());
		((PivotObjectImpl)pivotType).setESObject(eClass);
		return pivotType;
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull Iteration createIteration(@NonNull String name, @NonNull Type type, @Nullable String implementationClass, @NonNull LibraryFeature implementation) {
		Iteration pivotIteration = PivotFactory.eINSTANCE.createIteration();
		pivotIteration.setName(name);
		pivotIteration.setType(type);
		pivotIteration.setImplementationClass(implementationClass);
		pivotIteration.setImplementation(implementation);
		return pivotIteration;
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull IteratorVariable createIteratorVariable(@NonNull String name, @NonNull Type asType, boolean isRequired) {
		IteratorVariable asVariable = PivotFactory.eINSTANCE.createIteratorVariable();
		asVariable.setName(name);
		asVariable.setType(asType);
		asVariable.setIsRequired(isRequired);
		return asVariable;
	}

	public static @NonNull LambdaType createLambdaType(@NonNull String name) {
		LambdaType pivotType = PivotFactory.eINSTANCE.createLambdaType();
		pivotType.setName(name);
		return pivotType;
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull LetExp createLetExp(@NonNull Variable asVariable, @NonNull OCLExpression asIn) {
		LetExp asLetExp = PivotFactory.eINSTANCE.createLetExp();
		asLetExp.setOwnedIn(asIn);
		asLetExp.setType(asIn.getType());
		asLetExp.setIsRequired(asIn.isIsRequired());
		asLetExp.setOwnedVariable(asVariable);
		return asLetExp;
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull LetVariable createLetVariable(@NonNull String name, @NonNull OCLExpression asInitExpression) {
		LetVariable asVariable = PivotFactory.eINSTANCE.createLetVariable();
		asVariable.setName(name);
		asVariable.setType(asInitExpression.getType());
		asVariable.setIsRequired(asInitExpression.isIsRequired());
		asVariable.setOwnedInit(asInitExpression);
		return asVariable;
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull LetVariable createLetVariable(@NonNull String name, @NonNull Type asType, boolean isRequired) {
		LetVariable asVariable = PivotFactory.eINSTANCE.createLetVariable();
		asVariable.setName(name);
		asVariable.setType(asType);
		asVariable.setIsRequired(isRequired);
		return asVariable;
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull LetVariable createLetVariable(@NonNull String name, @NonNull Type asType, boolean isRequired, @NonNull OCLExpression asInitExpression) {
		LetVariable asVariable = PivotFactory.eINSTANCE.createLetVariable();
		asVariable.setName(name);
		asVariable.setType(asType);
		asVariable.setIsRequired(isRequired);
		asVariable.setOwnedInit(asInitExpression);
		return asVariable;
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull OCLExpression createMapLiteralExp(@NonNull MapType asType, @NonNull Iterable<MapLiteralPart> asParts) {
		MapLiteralExp mapLiteralExp = PivotFactory.eINSTANCE.createMapLiteralExp();
		Iterables.addAll(mapLiteralExp.getOwnedParts(), asParts);
		mapLiteralExp.setType(asType);
		mapLiteralExp.setIsRequired(true);
		return mapLiteralExp;
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull MapLiteralPart createMapLiteralPart(@NonNull OCLExpression asKey, @NonNull OCLExpression asValue) {
		MapLiteralPart mapLiteralPart = PivotFactory.eINSTANCE.createMapLiteralPart();
		mapLiteralPart.setOwnedKey(asKey);
		mapLiteralPart.setOwnedValue(asValue);
		//		mapLiteralPart.setType(asItem.getType());
		//		mapLiteralPart.setIsRequired(true);
		return mapLiteralPart;
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull MapType createMapOfEntryType(@NonNull MapType genericMapType, @NonNull EntryType entryType) {
		assert genericMapType.getEntryType() == null;
		assert getGenericElement(genericMapType) == genericMapType;
		//
		Type keyType = PivotUtil.getKeyType(entryType);
		boolean keysAreNullFree = entryType.isKeysAreNullFree();
		Type valueType = PivotUtil.getValueType(entryType);
		boolean valuesAreNullFree = entryType.isValuesAreNullFree();
		//
		MapType specializedMapType = PivotFactory.eINSTANCE.createMapType();
		specializedMapType.setName(genericMapType.getName()/*TypeId.MAP_NAME*/);
		specializedMapType.setGeneric(genericMapType);
		specializedMapType.setEntryType(entryType);
		List<@NonNull TemplateArgument> templateArguments = getOwnedTemplateArgumentsList(specializedMapType, true);
		templateArguments.add(createTemplateArgument(keyType, keysAreNullFree));
		templateArguments.add(createTemplateArgument(valueType, valuesAreNullFree));
		// NB no superClasses
		return specializedMapType;
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull MapType createMapType(@NonNull MapType genericMapType, @NonNull Type keyType, boolean keysAreNullFree, @NonNull Type valueType, boolean valuesAreNullFree) {
		assert genericMapType.getEntryType() == null;
		assert getGenericElement(genericMapType) == genericMapType;
		//
		MapType specializedMapType = PivotFactory.eINSTANCE.createMapType();
		specializedMapType.setName(genericMapType.getName()/*TypeId.MAP_NAME*/);
		specializedMapType.setGeneric(genericMapType);
		List<@NonNull TemplateArgument> templateArguments = getOwnedTemplateArgumentsList(specializedMapType, true);
		templateArguments.add(createTemplateArgument(keyType, keysAreNullFree));
		templateArguments.add(createTemplateArgument(valueType, valuesAreNullFree));
		assert specializedMapType.getKeyType() == keyType;		// XXX redundant
		assert specializedMapType.getValueType() == valueType;	// XXX redundant
		// NB no superClasses
		return specializedMapType;
	}

	public static @NonNull Model createModel(String externalURI) {
		Model pivotModel = PivotFactory.eINSTANCE.createModel();
		pivotModel.setExternalURI(externalURI);
		return pivotModel;
	}

	public static @NonNull <T extends Model> T createModel(@NonNull Class<T> pivotClass, /*@NonNull*/ EClass pivotEClass, String externalURI) {
		assert pivotEClass != null;
		@SuppressWarnings("unchecked")
		T pivotModel = (T) pivotEClass.getEPackage().getEFactoryInstance().create(pivotEClass);
		pivotModel.setExternalURI(externalURI);
		return pivotModel;
	}

	/**
	 * @since 7.0
	 */
	public static <T extends NamedElement> @NonNull T createNamedElement(@NonNull T asNamedElement) {
		@SuppressWarnings("unchecked") T asClone = (T)PivotFactory.eINSTANCE.create(asNamedElement.eClass());
		asClone.setName(asNamedElement.getName());
		return asClone;
	}

	public static @NonNull Operation createOperation(@NonNull String name, @NonNull Type type, @Nullable String implementationClass, @Nullable LibraryFeature implementation) {
		Operation pivotOperation = PivotFactory.eINSTANCE.createOperation();
		pivotOperation.setName(name);
		pivotOperation.setType(type);
		pivotOperation.setImplementationClass(implementationClass);
		pivotOperation.setImplementation(implementation);
		return pivotOperation;
	}

	public static @NonNull Operation createOperation(/*@NonNull*/ EOperation eOperation, @NonNull Type type, @Nullable String implementationClass, @Nullable LibraryFeature implementation) {
		Operation pivotOperation = PivotFactory.eINSTANCE.createOperation();
		pivotOperation.setName(eOperation.getName());
		pivotOperation.setType(type);
		pivotOperation.setImplementationClass(implementationClass);
		pivotOperation.setImplementation(implementation);
		((PivotObjectImpl)pivotOperation).setESObject(eOperation);
		return pivotOperation;
	}

	public static @NonNull Operation createOperation(@NonNull String name, @NonNull ExpressionInOCL asExpressionInOCL) {
		Operation asOperation = PivotFactory.eINSTANCE.createOperation();
		asOperation.setName(name);
		initOperation(asOperation, asExpressionInOCL);
		return asOperation;
	}

	public static org.eclipse.ocl.pivot.@NonNull Package createOwnedPackage(@NonNull Model parentRoot, @NonNull String name) {
		@SuppressWarnings("null")
		org.eclipse.ocl.pivot.Package aPackage = createPackage(org.eclipse.ocl.pivot.Package.class, PivotPackage.Literals.PACKAGE, name, null, null);
		parentRoot.getOwnedPackages().add(aPackage);
		return aPackage;
	}

	/**
	 * @since 7.0
	 */
	public static org.eclipse.ocl.pivot.@NonNull Package createOwnedPackage(org.eclipse.ocl.pivot.@NonNull Package parentPackage, @NonNull String name) {
		@SuppressWarnings("null")
		org.eclipse.ocl.pivot.Package aPackage = createPackage(org.eclipse.ocl.pivot.Package.class, PivotPackage.Literals.PACKAGE, name, null, null);
		parentPackage.getOwnedPackages().add(aPackage);
		return aPackage;
	}

	/**
	 * @since 7.0
	 */
	public static org.eclipse.ocl.pivot.@NonNull Package createPackage(@NonNull String name, @Nullable String nsPrefix, @Nullable String nsURI) {
		Package asPackage = PivotFactory.eINSTANCE.createPackage();
		asPackage.setName(name);
		if (nsPrefix != null) {
			asPackage.setNsPrefix(nsPrefix);
		}
		if (nsURI != null) {
			asPackage.setURI(nsURI);
		}
		return asPackage;
	}

	public static org.eclipse.ocl.pivot.@NonNull Package createPackage(/*@NonNull*/ EPackage ePackage, @Nullable String nsPrefix, @NonNull String nsURI) {
		org.eclipse.ocl.pivot.Package pivotPackage = PivotFactory.eINSTANCE.createPackage();
		pivotPackage.setName(ePackage.getName());
		pivotPackage.setNsPrefix(nsPrefix);
		pivotPackage.setURI(nsURI);
		((PivotObjectImpl)pivotPackage).setESObject(ePackage);
		return pivotPackage;
	}

	public static org.eclipse.ocl.pivot.@NonNull Package createPackage(@NonNull String name, @Nullable String nsPrefix, @NonNull String nsURI, @Nullable PackageId zzpackageId) {
		org.eclipse.ocl.pivot.Package pivotPackage = PivotFactory.eINSTANCE.createPackage();
		pivotPackage.setName(name);
		pivotPackage.setNsPrefix(nsPrefix);
	//	if (packageId != null) {
	//		((PackageImpl)pivotPackage).setPackageId(packageId);  // FIXME Add to API
	//	}
		pivotPackage.setURI(nsURI);
		return pivotPackage;
	}

	public static @NonNull <T extends org.eclipse.ocl.pivot.Package> T createPackage(@NonNull Class<T> pivotClass,
			@NonNull EClass pivotEClass, @NonNull String name, @Nullable String nsURI, @Nullable PackageId packageId) {
		return createPackage(pivotClass, pivotEClass, name, nsURI, null, packageId);
	}

	/**
	 * @since 1.14
	 */
	public static @NonNull <T extends org.eclipse.ocl.pivot.Package> T createPackage(@NonNull Class<T> pivotClass,
			@NonNull EClass pivotEClass, @NonNull String name, @Nullable String nsURI, @Nullable String nsPrefix, @Nullable PackageId zzpackageId) {
		@SuppressWarnings("unchecked")
		T asPackage = (T) pivotEClass.getEPackage().getEFactoryInstance().create(pivotEClass);
		asPackage.setName(name);
	//	if (packageId != null) {
	//		((PackageImpl)asPackage).setPackageId(packageId);
	//	}
		asPackage.setNsPrefix(nsPrefix);		// Before setURI accesses it.
		asPackage.setURI(nsURI);
		return asPackage;
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull Parameter createParameter(@NonNull String name, @NonNull Type asType, boolean isRequired) {
		Parameter asParameter = PivotFactory.eINSTANCE.createParameter();
		asParameter.setName(name);
		asParameter.setType(asType);
		asParameter.setIsRequired(isRequired);
		return asParameter;
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull Parameter createParameter(@NonNull TypedElement typedElement) {
		String name = ClassUtil.requireNonNull(typedElement.getName());
		Type type = ClassUtil.requireNonNull(typedElement.getType());
		Parameter asParameter = createParameter(name, type, typedElement.isIsRequired());
		return asParameter;
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull ParameterVariable createParameterVariable(@NonNull String name, @NonNull Type asType, boolean isRequired) {
		ParameterVariable asVariable = PivotFactory.eINSTANCE.createParameterVariable();
		asVariable.setName(name);
		asVariable.setType(asType);
		asVariable.setIsRequired(isRequired);
		return asVariable;
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull ParameterVariable createParameterVariable(@NonNull Parameter asParameter) {
		ParameterVariable asParameterVariable = PivotFactory.eINSTANCE.createParameterVariable();
		asParameterVariable.setName(asParameter.getName());
		asParameterVariable.setType(asParameter.getType());
		asParameterVariable.setIsRequired(asParameter.isIsRequired());
		asParameterVariable.setRepresentedParameter(asParameter);
		return asParameterVariable;
	}

	public static @NonNull Precedence createPrecedence(@NonNull String name, /*@NonNull*/ AssociativityKind kind) {
		assert kind != null;
		Precedence pivotPrecedence = PivotFactory.eINSTANCE.createPrecedence();
		pivotPrecedence.setName(name);
		pivotPrecedence.setAssociativity(kind);
		return pivotPrecedence;
	}

	/**
	 * @since 1.16
	 */
	public static @NonNull PrimitiveType createPrimitiveType(/*@NonNull*/ EDataType eDataType) {
		assert eDataType != null;
		boolean isBoolean = eDataType.getInstanceClass() == Boolean.class;
		PrimitiveType pivotType = isBoolean ? PivotFactory.eINSTANCE.createBooleanType() : PivotFactory.eINSTANCE.createPrimitiveType();
		pivotType.setName(eDataType.getName());
		pivotType.setInstanceClassName(eDataType.getInstanceClassName());
		((PivotObjectImpl)pivotType).setESObject(eDataType);
		return pivotType;
	}

	public static @NonNull PrimitiveType createPrimitiveType(@NonNull String name) {
		PrimitiveType pivotType = PivotFactory.eINSTANCE.createPrimitiveType();
		pivotType.setName(name);
		return pivotType;
	}

	public static @NonNull Property createProperty(/*@NonNull*/ EStructuralFeature eFeature, @NonNull Type type) {
		Property pivotProperty = PivotFactory.eINSTANCE.createProperty();
		pivotProperty.setName(eFeature.getName());
		pivotProperty.setType(type);
		((PivotObjectImpl)pivotProperty).setESObject(eFeature);
		return pivotProperty;
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull Property createProperty(@NonNull String name, @NonNull Type type) {
		Property pivotProperty = PivotFactory.eINSTANCE.createProperty();
		pivotProperty.setName(name);
		pivotProperty.setType(type);
		return pivotProperty;
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull PropertyCallExp createPropertyCallExp(@NonNull OCLExpression asSource, @NonNull Property asProperty) {
		PropertyCallExp asChild = PivotFactory.eINSTANCE.createPropertyCallExp();
		asChild.setOwnedSource(asSource);
		asChild.setReferredProperty(asProperty);
		asChild.setType(asProperty.getType());
		asChild.setIsRequired(asProperty.isIsRequired());
		return asChild;
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull ResultVariable createResultVariable(@NonNull String name, @NonNull Type asType, boolean isRequired, @NonNull OCLExpression asInitExpression) {
		ResultVariable asVariable = PivotFactory.eINSTANCE.createResultVariable();
		asVariable.setName(name);
		asVariable.setType(asType);
		asVariable.setIsRequired(isRequired);
		asVariable.setOwnedInit(asInitExpression);
		return asVariable;
	}

	public static @NonNull SelfType createSelfType(@NonNull String name) {
		SelfType pivotType = PivotFactory.eINSTANCE.createSelfType();
		pivotType.setName(name);
		return pivotType;
	}

	/**
	 * @since 1.3
	 */
	public static @NonNull SelfType createSelfType(/*@NonNull*/ EClass eClass) {
		SelfType pivotType = PivotFactory.eINSTANCE.createSelfType();
		pivotType.setName(eClass.getName());
		((PivotObjectImpl)pivotType).setESObject(eClass);
		return pivotType;
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull OCLExpression createShadowExp(org.eclipse.ocl.pivot.@NonNull Class asClass, @NonNull Iterable<@NonNull ShadowPart> asParts) {
		ShadowExp shadowExp = PivotFactory.eINSTANCE.createShadowExp();
		Iterables.addAll(getOwnedPartsList(shadowExp), asParts);
		shadowExp.setType(asClass);
		shadowExp.setIsRequired(true);
		return shadowExp;
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull ShadowPart createShadowPart(@NonNull Property asProperty, @NonNull OCLExpression asValue) {
		ShadowPart shadowPart = PivotFactory.eINSTANCE.createShadowPart();
		shadowPart.setReferredProperty(asProperty);
		shadowPart.setType(asProperty.getType());
		shadowPart.setIsRequired(asProperty.isIsRequired());
		shadowPart.setOwnedInit(asValue);
		return shadowPart;
	}

	/**
	 * @param isRequired
	 * @since 7.0
	 */
	public static @NonNull TemplateArgument createTemplateArgument(@NonNull Type actual, boolean isRequired) {
		TemplateArgument asTemplateArgument = PivotFactory.eINSTANCE.createTemplateArgument();
		asTemplateArgument.setActual(actual);
		asTemplateArgument.setActualIsRequired(isRequired);
		return asTemplateArgument;
	}

	public static @NonNull TemplateParameter createTemplateParameter(@NonNull String name, org.eclipse.ocl.pivot.Class... lowerBounds) {
		TemplateParameter pivotTemplateParameter = PivotFactory.eINSTANCE.createTemplateParameter();
		pivotTemplateParameter.setName(name);
		if (lowerBounds != null) {
			List<org.eclipse.ocl.pivot.@NonNull Class> constrainingClasses = getConstrainingClassesList(pivotTemplateParameter);
			for (org.eclipse.ocl.pivot.Class lowerBound : lowerBounds) {
				assert lowerBound != null;
				constrainingClasses.add(lowerBound);
			}
		}
		return pivotTemplateParameter;
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull TupleLiteralExp createTupleLiteralExp(@NonNull TupleType asType, @NonNull Iterable<TupleLiteralPart> asParts) {
		TupleLiteralExp tupleLiteralExp = PivotFactory.eINSTANCE.createTupleLiteralExp();
		Iterables.addAll(tupleLiteralExp.getOwnedParts(), asParts);
		tupleLiteralExp.setType(asType);
		tupleLiteralExp.setIsRequired(true);
		return tupleLiteralExp;
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull TupleLiteralPart createTupleLiteralPart(@NonNull String name, @NonNull Type asType, boolean isRequired, @NonNull OCLExpression asValue) {
		TupleLiteralPart tupleLiteralPart = PivotFactory.eINSTANCE.createTupleLiteralPart();
		tupleLiteralPart.setName(name);
		tupleLiteralPart.setType(asType);
		tupleLiteralPart.setIsRequired(isRequired);
		tupleLiteralPart.setOwnedInit(asValue);
		return tupleLiteralPart;
	}

	public static @NonNull TupleType createTupleType(@NonNull String name, Property... properties) {
		TupleType pivotType = PivotFactory.eINSTANCE.createTupleType();
		pivotType.setName(name);
		List<Property> ownedProperties = pivotType.getOwnedProperties();
		for (Property property : properties) {
			ownedProperties.add(property);
		}
		return pivotType;
	}

	public static @NonNull String createTupleValuedConstraint(@NonNull String statusText, @Nullable Integer severity, @Nullable String messageText) {
		if ((severity == null) && (messageText == null)) {
			return statusText;
		}
		StringBuilder s = new StringBuilder();
		s.append("Tuple {");
		if (messageText != null) {
			s.append("\n\t" + MESSAGE_PART_NAME + " : String = " + messageText + ",");
		}
		if (severity != null) {
			s.append("\n\t" + SEVERITY_PART_NAME + " : Integer = " + severity + ",");
		}
		s.append("\n\t" + STATUS_PART_NAME + " : Boolean = " + statusText);		// NB parts in alphabetical order
		s.append("\n}."+ STATUS_PART_NAME);
		return s.toString();
	}

	/**
	 * Return a nullable type as a TypedElement.
	 *
	 * @since 7.0
	 */
	public static @NonNull TypedElement createTyping(@NonNull Type asType, boolean isNonNull) {
		TypedElement valueTyping = new TypedElementImpl()
		{
			@Override
			public String toString() {
				return asType.toString() + (isIsRequired() ? "[1]" : "[?]");
			}
		};
		valueTyping.setType(asType);
		valueTyping.setIsRequired(isNonNull);
		return valueTyping;
	}

	/**
	 * @since 1.3
	 */
	public static @NonNull VariableExp createVariableExp(@NonNull VariableDeclaration asVariable) {
		VariableExp asVariableExp = PivotFactory.eINSTANCE.createVariableExp();
		asVariableExp.setReferredVariable(asVariable);
		asVariableExp.setName(asVariable.getName());
		asVariableExp.setType(asVariable.getType());
		asVariableExp.setIsRequired(asVariable.isIsRequired());
		return asVariableExp;
	}

	public static @NonNull VoidType createVoidType(@NonNull String name) {
		VoidType pivotType = PivotFactory.eINSTANCE.createVoidType();
		pivotType.setName(name);
		return pivotType;
	}

	/**
	 * @since 1.3
	 */
	public static @NonNull VoidType createVoidType(/*@NonNull*/ EClass eClass) {
		VoidType pivotType = PivotFactory.eINSTANCE.createVoidType();
		pivotType.setName(eClass.getName());
		((PivotObjectImpl)pivotType).setESObject(eClass);
		return pivotType;
	}

	/**
	 * Emit string to System.out and return false if DEBUG_DEPRECATIONS active.
	 * This method is typically invoked as assert PivotUtil.debugDeprecation("className.methodName"); so
	 * that with -ea compilation an assertion failure occurs without imposing any costs when -ea not in use.
	 *
	 * @since 7.0
	 */
	public static boolean debugDeprecation(String string) {
		System.out.println("Deprecated method in use: " + string);
		return DEBUG_DEPRECATIONS.isActive() ? false : true; 		// False to crash
	}

	public static void debugObjectUsage(String prefix, EObject element) {
		StringBuilder s = new StringBuilder();
		s.append(prefix);
		if (element != null) {
			s.append(element.eClass().getName());
			s.append("@");
			s.append(Integer.toHexString(element.hashCode()));
			Resource eResource = element.eResource();
			if (eResource != null) {
				if (element instanceof Element) {
					s.append(" ");
					s.append(AS2Moniker.toString((Element) element));
				}
				s.append(" ");
				s.append(eResource.getURI());
			}
			else if (element instanceof NamedElement) {
				s.append(" ");
				s.append(String.valueOf(((NamedElement) element).getName()));
			}
		}
		else {
			s.append("null");
		}
		System.out.println(s.toString());
	}

	/**
	 * @since 7.0
	 */
	public static void debugPrintln(@Nullable Object string) {
		if (!noDebug) {
			if (contextLine != null) {
				System.out.println(contextLine);
				contextLine = null;
			}
			System.out.printf("%6.3f [%s] %s\n", 0.001 * (System.currentTimeMillis() - startTime), Thread.currentThread().getName(), String.valueOf(string));
		}
	}

	/**
	 * @since 7.0
	 */
	public static void debugReset() {
		startTime = System.currentTimeMillis();
		if (!noDebug && (contextLine == null)) {
			System.out.println("");
		}
	}

	public static boolean debugWellContainedness(Type type) {
		if (type.eResource() == null) {
			debugObjectUsage("Badly contained ", type);
			return false;
		}
		if (type instanceof CollectionType) {
			Type elementType = ((CollectionType)type).getElementType();
			if ((elementType != null) && !debugWellContainedness(elementType)) {
				debugObjectUsage("Badly contained ", type);
				return false;
			}
		}
		return true;
	}

	/**
	 * Convert element's name to ensure that it is suitable for use with Ecore and consequently Java without further mangling.
	 * <br>
	 * Special names such as "=" are converted to familiar equivalents such as "_lt_". The arity distinguishes between
	 * the two "-" alternatives.
	 *
	 * @since 7.0
	 */
	public static @NonNull String encodeNameForEcore(@NonNull NamedElement element) {
		String name = ClassUtil.requireNonNull(element.getName());
		int arity = 0;
		if (element instanceof Operation) {
			arity = ((Operation)element).getOwnedParameters().size();
		}
		return encodeNameForEcore(name, arity);
	}

	/**
	 * Convert name to ensure that it is suitable for use with Ecore and consequently Java without further mangling.
	 * <br>
	 * Special names such as "=" are converted to familiar equivalents such as "_lt_". The arity distinguishes between
	 * the two "-" alternatives.
	 *
	 * @since 7.0
	 */
	public static @NonNull String encodeNameForEcore(@NonNull String name, int arity) {
		assert name.trim().equals(name);
		if (name.length() == 0) {
			return name;
		}
		else if ("+".equals(name)) {
			return "_add_";
		}
		else if ("/".equals(name)) {
			return "_div_";
		}
		else if ("=".equals(name)) {
			return "_eq_";
		}
		else if (">=".equals(name)) {
			return "_ge_";
		}
		else if (">".equals(name)) {
			return "_gt_";
		}
		else if ("<=".equals(name)) {
			return "_le_";
		}
		else if ("<".equals(name)) {
			return "_lt_";
		}
		else if ("*".equals(name)) {
			return "_mul_";
		}
		else if ("<>".equals(name)) {
			return "_ne_";
		}
		else if ("-".equals(name)) {
			if (arity == 0) {
				return "_neg_";
			}
			else {
				return "_sub_";
			}
		}
		boolean isOk = Character.isJavaIdentifierStart(name.charAt(0));
		for (int i = 1; isOk && (i < name.length()); ++i) {
			if (!Character.isJavaIdentifierPart(name.charAt(i))) {
				isOk = false;
			}
		}
		if (isOk) {
			return name;
		}
		StringBuilder s = new StringBuilder();
		for (int i = 0; i < name.length(); ++i) {
			char ch = name.charAt(i);
			if (i == 0 ? Character.isJavaIdentifierStart(ch) : Character.isJavaIdentifierPart(ch)) {
				if ((i == 0) && ('_' == ch)) {
					s.append(ch);			// Avoid possible special name replacement conflict
				}
				s.append(ch);
			}
			else {
				s.append("_" + Integer.toString(ch));
			}
		}
		return s.toString();
	}

	/**
	 * @since 7.0
	 */
	public static void errPrintln(@Nullable String string) {
		if (contextLine != null) {
			System.err.println(contextLine);
			contextLine = null;
		}
		System.err.printf("%6.3f [%s] %s\n", 0.001 * (System.currentTimeMillis() - startTime), Thread.currentThread().getName(), String.valueOf(string));
	}

	/**
	 * @since 7.0
	 */
	public static Type findTypeOf(@NonNull EnvironmentFactory environmentFactory, @NonNull EClassifier eClass) {
		Resource resource = eClass.eResource();
		if (resource != null) {
			External2AS adapter = External2AS.findAdapter(resource, environmentFactory);
			if (adapter != null) {
				Type type = adapter.getCreated(Type.class, eClass);
				if (type != null) {
					return type;
				}
			}
		}
		return null;
	}

	public static String formatDiagnostics(@NonNull Diagnostic diagnostic, @NonNull String newLine) {
		StringBuilder s = new StringBuilder();
		formatDiagnostic(s, diagnostic, newLine);
		return s.toString();
	}

	public static void formatDiagnostic(@NonNull StringBuilder s, @NonNull Diagnostic diagnostic, @NonNull String newLine) {
		if (diagnostic.getSeverity() != Diagnostic.OK) {
			s.append(newLine);
			s.append(diagnostic.getSeverity() + " - ");
			String location = diagnostic.getSource();
			if (location != null) {
				s.append(location);
				s.append(": ");
			}
			s.append(diagnostic.getMessage());
		/*	for (Object obj : diagnostic.getData()) {
				s.append(newLine);
				s.append("\t");
				//				if (obj instanceof Throwable) {
				//					s.append(((Throwable)obj).getMessage());
				//				}
				//				else {
				s.append(obj);
				//				}
			} */
			List<?> datas = diagnostic.getData();
			if (datas != null) {
				for (Object data : datas) {
					if (data instanceof Throwable)  {		// FIXME use diagnostic.getException()
						Throwable cause = ((Throwable)data).getCause();
					//	if ((cause != null) && (cause != data)) {
							s.append(newLine + "\t" + (cause != null ? cause : data).toString());
					//	}
					}
				}
			}
			for (Diagnostic childDiagnostic : diagnostic.getChildren()) {
				if (childDiagnostic != null) {
					String childNewLine = newLine + "\t";
					formatDiagnostic(s, childDiagnostic, childNewLine);
				}
			}
		}
	}

	public static String formatResourceDiagnostics(@NonNull List<Resource.@NonNull Diagnostic> diagnostics, @NonNull String messagePrefix, @NonNull String newLine) {
		if (diagnostics.size() <= 0) {
			return null;
		}
		StringBuilder s = new StringBuilder();
		s.append(messagePrefix);
		for (Resource.Diagnostic diagnostic : diagnostics) {
			if (diagnostic instanceof Diagnostic) {
				formatDiagnostic(s, (Diagnostic)diagnostic, newLine);
			}
			else {
				s.append(newLine);
				String location = diagnostic.getLocation();
				if (location != null) {
					s.append(location);
					s.append(":");
				}
				s.append(diagnostic.getLine());
				try {
					int column = diagnostic.getColumn();
					if (column > 0) {
						s.append(":");
						s.append(column);
					}
				} catch (Exception e) {}	// UnsupportedOperationException was normal for Bug 380232 fixed in Xtext 2.9
				s.append(": ");
				s.append(diagnostic.getMessage());
				if (diagnostic instanceof DiagnosticWrappedException)  {
					Throwable cause = ((DiagnosticWrappedException)diagnostic).getCause();
					if ((cause != null) && (cause != diagnostic)) {
						s.append(" - " + cause.toString());
					}
				}
			}
		}
		return s.toString();
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull URI getASURI(@NonNull URI uri) {
		if (uri.fragment() != null) {
			logger.error("Unexpected fragment ignored for '" + uri.toString() + "'");
			uri = uri.trimFragment();
		}
		URI asURI = uri.appendFileExtension(OCL_AS_FILE_EXTENSION);
		if (!isASURI(asURI)) {
			asURI = uri.appendSegment(DOT_OCL_AS_FILE_EXTENSION);
		}
		assert isASURI(asURI);
		return asURI;
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull Annotation getAnnotation(@NonNull Element asElement, @NonNull String annotationName) {
		Annotation asAnnotation = basicGetAnnotation(asElement, annotationName);
		if (asAnnotation == null) {
			asAnnotation = createAnnotation(annotationName);
			asElement.getOwnedAnnotations().add(asAnnotation);
		}
		return asAnnotation;
	}

	/**
	 * Analyze the eResource root contents and imports to identify known built-in AS models and other generated EPackages that have no corresponding generated AS tables.
	 */
	private static void gatherModels(@Nullable Resource eResource, @NonNull Set<@NonNull Model> asModels, @NonNull Set<@NonNull EPackage> ePackagesWithoutAS) {
		if (eResource != null) {//&& !(eResource instanceof BuiltInASResourceImpl) && eResources.add(eResource)) {
			for (EObject eRoot : eResource.getContents()) {
				if (eRoot instanceof DynamicEObjectImpl) {
					// Not using a generated EPackage, so very unlikely to use a BuiltInASResource
					// XXX ?? return false ??
				}
				else if (eRoot instanceof Model) {
					Model asModel = (Model)eRoot;
					asModels.add(asModel);
				//	Iterables.addAll(asPackages, getOwnedPackages(asModel));
				/*	for (org.eclipse.ocl.pivot.Package asPackage : asModel.getOwnedPackages()) {
						String uri = asPackage.getURI();
					//	CompletePackageIdWithAspects completePackageIdWithAspects = CompletePackageIdRegistryReader.basicGetCompletePackageIdWithAspects(uri);
						if (OCLstdlibTables.PACKAGE.getURI().equals(uri) || PivotTables.PACKAGE.getURI().equals(uri)) {
							assert completePackageIdWithAspects != null;
							return true;
						}
						assert completePackageIdWithAspects == null;
					} */
					for (Import asImport : asModel.getOwnedImports()) {
						Resource importedResource = asImport.getImportedNamespace().eResource();
						gatherModels(importedResource, asModels, ePackagesWithoutAS);
					}
				}
				else {
					EClass eClass = eRoot.eClass();
					EPackage ePackage = eClass.getEPackage();
					String nsURI = ePackage.getNsURI();
					URI uri = URI.createURI(nsURI);
					Model asModel = BuiltInASResourceFactory.basicGetModel(uri);
					if (asModel != null) {
						asModels.add(asModel);
					/*	for (org.eclipse.ocl.pivot.Package asPackage : asModel.getOwnedPackages()) {
							String uri = asPackage.getURI();
						//	CompletePackageIdWithAspects completePackageIdWithAspects = CompletePackageIdRegistryReader.basicGetCompletePackageIdWithAspects(uri);
							if (OCLstdlibTables.PACKAGE.getURI().equals(uri) || PivotTables.PACKAGE.getURI().equals(uri)) {
								assert completePackageIdWithAspects != null;
								return true;
							}
							assert completePackageIdWithAspects == null;
						} */
						for (Import asImport : asModel.getOwnedImports()) {
							Resource importedResource = asImport.getImportedNamespace().eResource();
							gatherModels(importedResource, asModels, ePackagesWithoutAS);
						}
					}
					else {
						ePackagesWithoutAS.add(ePackage);
					}
				}
			}
		}
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull Type getActual(@NonNull TemplateArgument templateArgument) {
		return ClassUtil.requireNonNull(templateArgument.getActual());
	}

	/**
	 * @since 1.7
	 */
	@Deprecated /* @deprecated no longer used = behavioralType() now handled within Type::conformsTo */
	public static @NonNull Type getBehavioralType(@NonNull Type type) {
		if (type instanceof CollectionType) {
			CollectionType collectionType = (CollectionType)type;
			Type asElementType = collectionType.getElementType();
			if (asElementType != null) {
				Type behavioralElementType = getBehavioralType(asElementType);
				assert behavioralElementType != null;
				if (behavioralElementType != asElementType) {
					EnvironmentFactory environmentFactory = ThreadLocalExecutor.basicGetEnvironmentFactory();
					if (environmentFactory != null) {
						CollectionType generic = (CollectionType)collectionType.getGeneric();
						assert generic != null;
						boolean isNullFree = collectionType.isIsNullFree();
						IntegerValue lowerValue = collectionType.getLowerValue();
						UnlimitedNaturalValue upperValue = collectionType.getUpperValue();
						return environmentFactory.getStandardLibrary().getCollectionType(generic, behavioralElementType, isNullFree, lowerValue, upperValue);
					}
				}
			}
		}
		else if (type instanceof DataType) {
			org.eclipse.ocl.pivot.Class behavioralClass = ((DataType)type).getBehavioralClass();
			return behavioralClass != null ? behavioralClass : type;
		}
		return type;
	}

	/**
	 * Trim a surrounding "result=(...)" to convert a UML BodyCondition to an OCL BodyExpression.
	 * @since 7.0
	 */
	public static @NonNull String getBodyExpression(@NonNull String umlBody) {
		String s = umlBody.trim();
		if (s.startsWith(RESULT_NAME)) {
			s = s.substring(6).trim();
			if (s.startsWith("=")) {
				s = s.substring(1).trim();
				if (s.startsWith("(") && s.endsWith(")")) {
					s = s.substring(1, s.length()-1); //.trim();
				}
				return s;
			}
		}
		return umlBody;
	}

	/**
	 * @since 1.7
	 */
	public static org.eclipse.ocl.pivot.@NonNull Class getClass(@NonNull Type type, @NonNull StandardLibrary standardLibrary) {
		if (type instanceof org.eclipse.ocl.pivot.Class) {
			return (org.eclipse.ocl.pivot.Class)type;
		}
		else if (type instanceof TemplateParameter) {
			return getLowerBound((TemplateParameter)type, standardLibrary.getOclAnyType());
		}
		return standardLibrary.getOclVoidType();			// Never happens
	}

	/**
	 * Return the type of a TypedElement, exploiting the known non-null and non-TypeParameter characteristics.
	 * @throws IllegalStateException for a null type
	 * @throws ClassCastException for a TypeParameter
	 *
	 * @since 1.3
	 */
	public static org.eclipse.ocl.pivot.@NonNull Class getClass(@NonNull TypedElement typedElement) {
		return ClassUtil.requireNonNull((org.eclipse.ocl.pivot.Class)typedElement.getType());
	}

	/**
	 * @since 7.0
	 */
	public static CollectionKind getCollectionKind(@NonNull CollectionType collectionType) {
		if (collectionType instanceof OrderedSetType) {
			return CollectionKind.ORDERED_SET;
		}
		else if (collectionType instanceof SequenceType) {
			return CollectionKind.SEQUENCE;
		}
		else if (collectionType instanceof SetType) {
			return CollectionKind.SET;
		}
		else if (collectionType instanceof BagType) {
			return CollectionKind.BAG;
		}
		else {
			return CollectionKind.COLLECTION;
		}
	}

	/**
	 * Return the name of the type of a constraint: e.g "invariant" or "body" or "postcondition" etc.
	 * Historically, in UML 1.x and so OCL 1.x, this was called stereotype.
	 * It has no relationship with a Stereotype.
	 *
	 * @since 7.0
	 */
	public static String getConstraintTypeName(@NonNull Constraint object) {
		EStructuralFeature eContainingFeature = object.eContainingFeature();
		if (eContainingFeature == PivotPackage.Literals.CLASS__OWNED_INVARIANTS) {
			return INVARIANT_NAME;
		}
		else if (eContainingFeature == PivotPackage.Literals.OPERATION__BODY_EXPRESSION) {
			return BODY_NAME;
		}
		else if (eContainingFeature == PivotPackage.Literals.OPERATION__OWNED_POSTCONDITIONS) {
			return POSTCONDITION_NAME;
		}
		else if (eContainingFeature == PivotPackage.Literals.OPERATION__OWNED_PRECONDITIONS) {
			return PRECONDITION_NAME;
		}
		else if (eContainingFeature == PivotPackage.Literals.PROPERTY__OWNED_EXPRESSION) {
			return DERIVATION_NAME;
		}
		return "";
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull List<org.eclipse.ocl.pivot.@NonNull Class> getConstrainingClassesList(@NonNull TemplateParameter asTemplateParameter) {
		return ClassUtil.nullFree(asTemplateParameter.getConstrainingClasses());
	}

	/**
	 * @since 7.0
	 */
	public static org.eclipse.ocl.pivot.@NonNull Class getContainingClass(@Nullable Element element) {
		return ClassUtil.requireNonNull(basicGetContainingClass(element));
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull Constraint getContainingConstraint(@Nullable Element element) {
		return ClassUtil.requireNonNull(basicGetContainingConstraint(element));
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull Model getContainingModel(@NonNull EObject element) {
		return ClassUtil.requireNonNull(basicGetContainingModel(element));
	}

	public static @NonNull Namespace getContainingNamespace(@NonNull EObject element) {
		return ClassUtil.requireNonNull(basicGetContainingNamespace(element));
	}

	public static @NonNull Operation getContainingOperation(@Nullable EObject element) {
		return ClassUtil.requireNonNull(basicGetContainingOperation(element));
	}

	public static org.eclipse.ocl.pivot.@NonNull Package getContainingPackage(@Nullable EObject element) {
		return ClassUtil.requireNonNull(basicGetContainingPackage(element));
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull TemplateableElement getContainingTemplateableElement(@NonNull EObject element) {
		return ClassUtil.requireNonNull(basicGetContainingTemplateableElement(element));
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull Type getContainingType(@Nullable EObject element) {
		return ClassUtil.requireNonNull(basicGetContainingType(element));
	}

	/**
	 * Return the number of containers of eObject, 0 if eObject is a root.
	 */
	public static int getContainmentDepth(EObject eObject) {
		int depth = 0;
		for (EObject eContainer = eObject.eContainer(); eContainer != null; eContainer = eContainer.eContainer()) {
			depth++;
			if (depth > 100000) {
				return depth;
			}
		}
		return depth;
	}

	public static @NonNull Type getContextType(@NonNull LambdaType lambdaType) {
		return getType(getOwnedContext(lambdaType));
	}

	/**
	 * @since 1.3
	 */
	public static @NonNull Type getElementType(@NonNull CollectionType collectionType) {
		return ClassUtil.requireNonNull(collectionType.getElementType());
	}

	/**
	 * @since 1.3
	 */
	public static @NonNull Type getElementalType(@NonNull Type type) {
		Type elementType = type;
		while (elementType instanceof CollectionType) {
			elementType = ((CollectionType)elementType).getElementType();
			assert elementType != null;
		}
		return elementType;
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull EnvironmentFactory getEnvironmentFactory(@Nullable Notifier notifier) {
		EnvironmentFactory environmentFactory = ThreadLocalExecutor.basicGetEnvironmentFactory();
		if (environmentFactory != null) {
			return environmentFactory;
		}
		ProjectManager projectManager = null;
		ResourceSet resourceSet = basicGetResourceSet(notifier);
		if (resourceSet != null) {		// null if working with installed resources
			projectManager = ProjectMap.findAdapter(resourceSet);
		}
		if (projectManager == null) {
			projectManager = ProjectManager.CLASS_PATH;
		}
		environmentFactory = ASResourceFactoryRegistry.INSTANCE.createEnvironmentFactory(projectManager, resourceSet);
		ThreadLocalExecutor.setUsesFinalizer();				// auto-created EnvironmentFactory is destroyed by ThreadLocalExecutor.finalize()
		return environmentFactory;
	}

	/**
	 * Locate an OCL Executor from the Resource containing an object, else create a default one.
	 *
	 * @since 7.0
	 */
	public static @NonNull Executor getExecutor(@Nullable Object object) {
		Executor executor = ThreadLocalExecutor.basicGetExecutor();
		if (executor != null) {
			return executor;
		}
		if (object instanceof EObject) {
			EObject eObject = (EObject)object;
			EnvironmentFactory environmentFactory = ThreadLocalExecutor.basicGetEnvironmentFactory();
			if (environmentFactory != null) {
				executor = new PivotExecutorManager(environmentFactory, eObject);
			}
			if (executor == null) {
				Resource eResource = eObject.eResource();
				Set<@NonNull Model> asModels = new HashSet<>();
				Set<@NonNull EPackage> ePackagesWithoutAS = new HashSet<>();
				gatherModels(eResource, asModels, ePackagesWithoutAS);
				boolean needsCompleteStandardLibrary = false;
				for (@NonNull Model asModel : asModels) {
					if (!(asModel instanceof BuiltInModel)) {
						needsCompleteStandardLibrary = true;
						break;
					}
				}
				if (!needsCompleteStandardLibrary) {
					for (@NonNull EPackage ePackage : ePackagesWithoutAS) {
						if (OCLCommon.hasDelegates(ePackage)) {
							needsCompleteStandardLibrary = true;
							break;
						}
						else {
							// ?? complete class extensions ??
						}
					}
				}
				if (needsCompleteStandardLibrary) {
					environmentFactory = getEnvironmentFactory(eObject);
					executor = new PivotExecutorManager(environmentFactory, eObject);
				}
			}
		}
		if (executor == null) {
			PartialStandardLibrary library = PivotTables.LIBRARY;
			executor = new EcoreExecutorManager(object, library);
			// This leaks unless caller dispose()s
		}
		ThreadLocalExecutor.setExecutor(executor);
		return executor;
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull TemplateParameter getFormal(@NonNull TemplateArgument templateArgument) {
		return ClassUtil.requireNonNull(templateArgument.getFormal());
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull <T extends TemplateableElement> T getGenericElement(@NonNull T templateableElement) {
		//		if (templateableElement == null) {
		//			return null;
		//		}
		TemplateableElement generic = templateableElement.getGeneric();
		if (generic == null) {
			return templateableElement;
		}
		@SuppressWarnings("unchecked")
		T castGeneric = (T) generic;
		return castGeneric;
	}

	/**
	 * @since 1.10
	 */
	public static @NonNull Set<org.eclipse.ocl.pivot.@NonNull Package> getImportedPackageClosure(@NonNull CompleteModel completeModel, org.eclipse.ocl.pivot.@NonNull Package asPackage) {
		Set<org.eclipse.ocl.pivot.@NonNull Package> importedPackageClosure = new HashSet<>();
		getImportedPackageClosure(completeModel, importedPackageClosure, asPackage);
		return importedPackageClosure;
	}

	private static void getImportedPackageClosure(@NonNull CompleteModel completeModel, @NonNull Set<org.eclipse.ocl.pivot.@NonNull Package> importedPackageClosure, org.eclipse.ocl.pivot.@NonNull Package targetPackage) {
		if (importedPackageClosure.add(targetPackage)) {
			CompletePackage completePackage = completeModel.getCompletePackage(targetPackage);
			for (org.eclipse.ocl.pivot.@NonNull Package partialPackage : getPartialPackages(completePackage)) {
				for (org.eclipse.ocl.pivot.@NonNull Package importedPackage : getImportedPackages(partialPackage)) {
					getImportedPackageClosure(completeModel, importedPackageClosure, importedPackage);
				}
			}
		}
	}

	/**
	 * @since 1.10
	 */
	public static @NonNull Iterable<org.eclipse.ocl.pivot.@NonNull Package> getImportedPackages(org.eclipse.ocl.pivot.@NonNull Package asPackage) {
		return ClassUtil.nullFree(asPackage.getImportedPackages());
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull Type getKeyType(@NonNull KeyValueType entryType) {
		return ClassUtil.requireNonNull(entryType.getKeyType());
	}

/*	public static @NonNull Type @NonNull [] getLambdaParameterTypes(@NonNull LambdaType lambdaType) {
		int iParameter = 0;
		List<LambdaParameter> ownedParameters = lambdaType.getOwnedParameters();
		@NonNull Type @NonNull [] parameterTypes = new @NonNull Type[ownedParameters.size() + 2];
		parameterTypes[iParameter++] = getContextType(lambdaType);
		parameterTypes[iParameter++] = getResultType(lambdaType);
		for (LambdaParameter parameter : ownedParameters) {
			parameterTypes[iParameter++] = getType(parameter);
		}
		return parameterTypes;
	} */

	/**
	 * @since 1.7
	 */
	public static org.eclipse.ocl.pivot.@NonNull Class getLowerBound(@NonNull TemplateParameter templateParameter, org.eclipse.ocl.pivot.@NonNull Class oclAnyType) {
		org.eclipse.ocl.pivot.Class lowerBound = basicGetLowerBound(templateParameter);
		return lowerBound != null ? lowerBound : oclAnyType;
	}

	/**
	 * Return the Model at the root of asResource.
	 *
	 * @throws IllegalStateException if none.
	 *
	 * @since 1.3
	 */
	public static @NonNull Model getModel(@NonNull Resource asResource) {
		for (EObject eObject : asResource.getContents()) {
			if (eObject instanceof Model) {
				return (Model)eObject;
			}
		}
		throw new IllegalStateException();
	}

	/**
	 * @since 1.3
	 */
	public static @NonNull String getMultiplicity(@NonNull TypedElement typedElement) {
		StringBuilder s = new StringBuilder();
		Type type = typedElement.getType();
		if (type instanceof CollectionType) {
			CollectionType collectionType = (CollectionType)type;
			Number lower = collectionType.getLower();
			Number upper = collectionType.getUpper();
			StringUtil.appendMultiplicity(s, lower.intValue(), upper instanceof Unlimited ? -1 : upper.intValue(), collectionType.isIsNullFree());
		}
		else {
			s.append(typedElement.isIsRequired() ? "[1]" : "[?]");
		}
		return s.toString();
	}

	/**
	 * @since 1.3
	 */
	public static @NonNull String getName(@NonNull NamedElement namedElement) {
		assert !(namedElement instanceof org.eclipse.ocl.pivot.Class);		// UML Associations may be nameless and reified as Class
		return ClassUtil.requireNonNull(namedElement.getName());
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull String getNavigationOperator(boolean isSafe, boolean isAggregate) {
		if (isAggregate) {
			return isSafe ? SAFE_AGGREGATE_NAVIGATION_OPERATOR : AGGREGATE_NAVIGATION_OPERATOR;
		}
		else {
			return isSafe ? SAFE_OBJECT_NAVIGATION_OPERATOR : OBJECT_NAVIGATION_OPERATOR;
		}
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull URI getNonASURI(@NonNull URI uri) {
		assert isASURI(uri);
		return uri.trimFileExtension();
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull Type getNonLambdaType(@NonNull Type type) {
		if (type instanceof LambdaType) {
			LambdaParameter result = getOwnedResult((LambdaType)type);
			type = getType(result);
		}
		return type;
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull <T extends Element> T getNonNullAst(@NonNull Class<T> pivotClass, @NonNull Pivotable pivotableElement) {
		//		if (pivotableElement == null) {
		//			return null;
		//		}
		Element pivotElement = pivotableElement.getPivot();
		if (pivotElement == null) {
			throw new IllegalStateException("Null pivotElementfor a " + pivotClass.getName());
		}
		if (!pivotClass.isAssignableFrom(pivotElement.getClass())) {
			throw new ClassCastException(pivotElement.getClass().getName() + " is not assignable to " + pivotClass.getName());
		}
		@SuppressWarnings("unchecked")
		T castElement = (T) pivotElement;
		return castElement;
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull Type @NonNull [] getOperationParameterTypes(@NonNull Operation anOperation) {
		@NonNull Type @NonNull [] parameterTypes;
		int iParameter = 0;
		List<@NonNull ? extends TypedElement> ownedParameters = getOwnedParametersList(anOperation);
		if (anOperation instanceof Iteration) {
			Iteration anIteration = (Iteration)anOperation;
			List<@NonNull ? extends TypedElement> ownedIterators = getOwnedIteratorsList(anIteration);
			TypedElement ownedAccumulator = anIteration.getOwnedAccumulator();
			parameterTypes = new @NonNull Type[ownedIterators.size() + (ownedAccumulator != null ? 1 : 0) + ownedParameters.size()];
			for (@NonNull TypedElement ownedIterator : ownedIterators) {
				parameterTypes[iParameter++] = getType(ownedIterator);
			}
			if (ownedAccumulator != null) {
				parameterTypes[iParameter++] = getType(ownedAccumulator);
			}
		}
		else {
			parameterTypes = new @NonNull Type[ownedParameters.size()];
		}
		for (@NonNull TypedElement ownedParameter : ownedParameters) {
			parameterTypes[iParameter++] = getType(ownedParameter);
		}
		return parameterTypes;
	}


	/**
	 * @since 1.3
	 */
	public static @NonNull Property getOpposite(@NonNull Property asProperty) {
		return ClassUtil.requireNonNull(asProperty.getOpposite());
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull Parameter getOwnedAccumulator(@NonNull Iteration iteration) {
		return ClassUtil.requireNonNull(iteration.getOwnedAccumulator());
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull Iterable<@NonNull Element> getOwnedAnnotations(org.eclipse.ocl.pivot.@NonNull Element asElement) {	// XXX Why Element return ??
		return ClassUtil.nullFree(asElement.getOwnedAnnotations());
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull List<@NonNull Element> getOwnedAnnotationsList(org.eclipse.ocl.pivot.@NonNull Element asElement) {	// XXX Why Element return ??
		return ClassUtil.nullFree(asElement.getOwnedAnnotations());
	}

	/**
	 * @since 1.3
	 */
	public static @NonNull OCLExpression getOwnedArgument(@NonNull OperationCallExp object, int index) {
		return ClassUtil.requireNonNull(object.getOwnedArguments().get(index));
	}

	/**
	 * @since 1.3
	 */
	public static @NonNull Iterable<@NonNull OCLExpression> getOwnedArguments(@NonNull OperationCallExp operationCallExp) {
		return ClassUtil.nullFree(operationCallExp.getOwnedArguments());
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull List<@NonNull OCLExpression> getOwnedArgumentsList(@NonNull OperationCallExp operationCallExp) {
		return ClassUtil.nullFree(operationCallExp.getOwnedArguments());
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull Iterable<@NonNull OCLExpression> getOwnedBodies(@NonNull IterateExp iterateExp) {
		return ClassUtil.nullFree(iterateExp.getOwnedBodies());
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull List<@NonNull OCLExpression> getOwnedBodiesList(@NonNull IterateExp iterateExp) {
		return ClassUtil.nullFree(iterateExp.getOwnedBodies());
	}

	/**
	 * @since 1.3
	 */
	public static @NonNull OCLExpression getOwnedBody(@NonNull ExpressionInOCL asExpression) {
		return ClassUtil.requireNonNull(asExpression.getOwnedBody());
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull OCLExpression getOwnedBody(@NonNull IteratorExp iteratorExp) {
		return ClassUtil.requireNonNull(iteratorExp.getOwnedBody());
	}

	/**
	 * @since 1.3
	 */
	public static @NonNull Iterable<org.eclipse.ocl.pivot.@NonNull Class> getOwnedClasses(org.eclipse.ocl.pivot.@NonNull Package asPackage) {
		return ClassUtil.nullFree(asPackage.getOwnedClasses());
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull List<org.eclipse.ocl.pivot.@NonNull Class> getOwnedClassesList(org.eclipse.ocl.pivot.@NonNull Package asPackage) {
		return ClassUtil.nullFree(asPackage.getOwnedClasses());
	}

	/**
	 * @since 1.6
	 */
	public static @NonNull Iterable<@NonNull IteratorVariable> getOwnedCoIterators(@NonNull LoopExp loopExp) {
		return ClassUtil.nullFree(loopExp.getOwnedCoIterators());
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull List<@NonNull IteratorVariable> getOwnedCoIteratorsList(@NonNull LoopExp loopExp) {
		return ClassUtil.nullFree(loopExp.getOwnedCoIterators());
	}

	/**
	 * @since 1.4
	 */
	public static @NonNull Iterable<@NonNull CompleteClass> getOwnedCompleteClasses(@NonNull CompletePackage completePackage) {
		return ClassUtil.nullFree(completePackage.getOwnedCompleteClasses());
	}

	/**
	 * @since 1.4
	 */
	public static @NonNull Iterable<@NonNull CompletePackage> getOwnedCompletePackages(@NonNull CompletePackage completePackage) {
		return ClassUtil.nullFree(completePackage.getOwnedCompletePackages());
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull Iterable<@NonNull CompletePackage> getOwnedCompletePackages(@NonNull CompleteModel completeModel) {
		return ClassUtil.nullFree(completeModel.getOwnedCompletePackages());
	}

	/**
	 * @since 1.3
	 */
	public static @NonNull Iterable<@NonNull Comment> getOwnedComments(@NonNull Element asElement) {
		return ClassUtil.nullFree(asElement.getOwnedComments());
	}

	/**
	 * @since 1.3
	 */
	public static @NonNull OCLExpression getOwnedCondition(@NonNull IfExp ifExp) {
		return ClassUtil.requireNonNull(ifExp.getOwnedCondition());
	}

	/**
	 * @since 1.4
	 */
	public static @NonNull VariableDeclaration getOwnedContext(@NonNull ExpressionInOCL asExpression) {
		return ClassUtil.requireNonNull(asExpression.getOwnedContext());
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull LambdaParameter getOwnedContext(@NonNull LambdaType asLambdaType) {
		return ClassUtil.requireNonNull(asLambdaType.getOwnedContext());
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull List<@NonNull Detail> getOwnedDetails(@NonNull Annotation asAnnotation) {
		return ClassUtil.nullFree(asAnnotation.getOwnedDetails());
	}

	/**
	 * @since 1.3
	 */
	public static @NonNull OCLExpression getOwnedElse(@NonNull IfExp ifExp) {
		return ClassUtil.requireNonNull(ifExp.getOwnedElse());
	}

	/**
	 * @since 1.18
	 */
	public static @NonNull Iterable<@NonNull ElementExtension> getOwnedExtensions(Element asElement) {
		return ClassUtil.nullFree(asElement.getOwnedExtensions());
	}

	/**
	 * @since 1.3
	 */
	public static @NonNull OCLExpression getOwnedFirst(@NonNull CollectionRange collectionRange) {
		return ClassUtil.requireNonNull(collectionRange.getOwnedFirst());
	}

	/**
	 * @since 1.3
	 */
	public static @NonNull Iterable<@NonNull Import> getOwnedImports(@NonNull Model asModel) {
		return ClassUtil.nullFree(asModel.getOwnedImports());
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull List<@NonNull Import> getOwnedImportsList(@NonNull Model asModel) {
		return ClassUtil.nullFree(asModel.getOwnedImports());
	}

	/**
	 * @since 1.3
	 */
	public static @NonNull OCLExpression getOwnedIn(@NonNull LetExp letExp) {
		return ClassUtil.requireNonNull(letExp.getOwnedIn());
	}

	/**
	 * @since 1.3
	 */
	public static @NonNull OCLExpression getOwnedInit(@NonNull ShadowPart shadowPart) {
		return ClassUtil.requireNonNull(shadowPart.getOwnedInit());
	}

	/**
	 * @since 1.3
	 */
	public static @NonNull OCLExpression getOwnedInit(@NonNull Variable variable) {
		return ClassUtil.requireNonNull(variable.getOwnedInit());
	}

	/**
	 * @since 1.3
	 */
	public static @NonNull Iterable<@NonNull Constraint> getOwnedInvariants(org.eclipse.ocl.pivot.@NonNull Class asClass) {
		return ClassUtil.nullFree(asClass.getOwnedInvariants());
	}

	/**
	 * @since 1.3
	 */
	public static @NonNull OCLExpression getOwnedItem(@NonNull CollectionItem collectionItem) {
		return ClassUtil.requireNonNull(collectionItem.getOwnedItem());
	}

	/**
	 * @since 1.4
	 */
	public static @NonNull Iterable<@NonNull Parameter> getOwnedIterators(@NonNull Iteration iteration) {
		return ClassUtil.nullFree(iteration.getOwnedIterators());
	}

	/**
	 * @since 1.3
	 */
	public static @NonNull Iterable<@NonNull Variable> getOwnedIterators(@NonNull LoopExp loopExp) {
		return ClassUtil.nullFree(loopExp.getOwnedIterators());
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull List<@NonNull Variable> getOwnedIteratorsList(@NonNull LoopExp loopExp) {
		return ClassUtil.nullFree(loopExp.getOwnedIterators());
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull List<@NonNull Parameter> getOwnedIteratorsList(@NonNull Iteration iteration) {
		return ClassUtil.nullFree(iteration.getOwnedIterators());
	}

	/**
	 * @since 1.3
	 */
	public static @NonNull OCLExpression getOwnedKey(@NonNull MapLiteralPart mapLiteralPart) {
		return ClassUtil.requireNonNull(mapLiteralPart.getOwnedKey());
	}

	/**
	 * @since 1.3
	 */
	public static @NonNull OCLExpression getOwnedLast(@NonNull CollectionRange collectionRange) {
		return ClassUtil.requireNonNull(collectionRange.getOwnedLast());
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull Iterable<@NonNull EnumerationLiteral> getOwnedLiterals(@NonNull Enumeration asEnumeration) {
		return ClassUtil.nullFree(asEnumeration.getOwnedLiterals());
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull List<@NonNull EnumerationLiteral> getOwnedLiteralsList(@NonNull Enumeration asEnumeration) {
		return ClassUtil.nullFree(asEnumeration.getOwnedLiterals());
	}

	/**
	 * @since 1.3
	 */
	public static @NonNull Iterable<@NonNull Operation> getOwnedOperations(org.eclipse.ocl.pivot.@NonNull Class asClass) {
		return ClassUtil.nullFree(asClass.getOwnedOperations());
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull List<@NonNull Operation> getOwnedOperationsList(org.eclipse.ocl.pivot.@NonNull Class asClass) {
		return ClassUtil.nullFree(asClass.getOwnedOperations());
	}

	/**
	 * @since 1.3
	 */
	public static @NonNull Iterable<org.eclipse.ocl.pivot.@NonNull Package> getOwnedPackages(@NonNull Model asModel) {
		return ClassUtil.nullFree(asModel.getOwnedPackages());
	}

	/**
	 * @since 1.3
	 */
	public static @NonNull Iterable<org.eclipse.ocl.pivot.@NonNull Package> getOwnedPackages(org.eclipse.ocl.pivot.@NonNull Package asPackage) {
		return ClassUtil.nullFree(asPackage.getOwnedPackages());
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull List<org.eclipse.ocl.pivot.@NonNull Package> getOwnedPackagesList(@NonNull Model asModel) {
		return ClassUtil.nullFree(asModel.getOwnedPackages());
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull List<org.eclipse.ocl.pivot.@NonNull Package> getOwnedPackagesList(org.eclipse.ocl.pivot.@NonNull Package asPackage) {
		return ClassUtil.nullFree(asPackage.getOwnedPackages());
	}

	/**
	 * @since 1.4
	 */
	public static @NonNull Parameter getOwnedParameter(@NonNull Operation operation, int index) {
		return ClassUtil.requireNonNull(operation.getOwnedParameters().get(index));
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull Iterable<@NonNull LambdaParameter> getOwnedParameters(@NonNull LambdaType lambdaType) {
		return ClassUtil.nullFree(lambdaType.getOwnedParameters());
	}

	/**
	 * @since 1.3
	 */
	public static @NonNull Iterable<@NonNull Parameter> getOwnedParameters(@NonNull Operation operation) {
		return ClassUtil.nullFree(operation.getOwnedParameters());
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull List<@NonNull Variable> getOwnedParametersList(@NonNull ExpressionInOCL expressionInOCL) {
		return ClassUtil.nullFree(expressionInOCL.getOwnedParameters());
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull List<@NonNull LambdaParameter> getOwnedParametersList(@NonNull LambdaType lambdaType) {
		return ClassUtil.nullFree(lambdaType.getOwnedParameters());
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull List<@NonNull Parameter> getOwnedParametersList(@NonNull Operation operation) {
		return ClassUtil.nullFree(operation.getOwnedParameters());
	}

	/**
	 * @since 1.3
	 */
	public static @NonNull Iterable<@NonNull CollectionLiteralPart> getOwnedParts(@NonNull CollectionLiteralExp asCollectionLiteralExp) {
		return ClassUtil.nullFree(asCollectionLiteralExp.getOwnedParts());
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull Iterable<@NonNull ShadowPart> getOwnedParts(@NonNull ShadowExp shadowExp) {
		return ClassUtil.nullFree(shadowExp.getOwnedParts());
	}

	/**
	 * @since 1.3
	 */
	public static @NonNull Iterable<@NonNull TupleLiteralPart> getOwnedParts(@NonNull TupleLiteralExp asTupleLiteralExp) {
		return ClassUtil.nullFree(asTupleLiteralExp.getOwnedParts());
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull List<@NonNull CollectionLiteralPart> getOwnedPartsList(@NonNull CollectionLiteralExp collectionLiteralExp) {
		return ClassUtil.nullFree(collectionLiteralExp.getOwnedParts());
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull List<@NonNull MapLiteralPart> getOwnedPartsList(@NonNull MapLiteralExp mapLiteralExp) {
		return ClassUtil.nullFree(mapLiteralExp.getOwnedParts());
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull List<@NonNull ShadowPart> getOwnedPartsList(@NonNull ShadowExp shadowExp) {
		return ClassUtil.nullFree(shadowExp.getOwnedParts());
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull List<@NonNull TupleLiteralPart> getOwnedPartsList(@NonNull TupleLiteralExp tupleLiteralExp) {
		return ClassUtil.nullFree(tupleLiteralExp.getOwnedParts());
	}

	/**
	 * @since 1.4
	 */
	public static @NonNull Iterable<@NonNull Constraint> getOwnedPostconditions(@NonNull Operation asOperation) {
		return ClassUtil.nullFree(asOperation.getOwnedPostconditions());
	}

	/**
	 * @since 1.4
	 */
	public static @NonNull Iterable<@NonNull Constraint> getOwnedPreconditions(@NonNull Operation asOperation) {
		return ClassUtil.nullFree(asOperation.getOwnedPreconditions());
	}

	/**
	 * @since 1.3
	 */
	public static @NonNull Iterable<@NonNull Property> getOwnedProperties(org.eclipse.ocl.pivot.@NonNull Class asClass) {
		return ClassUtil.nullFree(asClass.getOwnedProperties());
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull List<@NonNull Property> getOwnedPropertiesList(org.eclipse.ocl.pivot.@NonNull Class asClass) {
		return ClassUtil.nullFree(asClass.getOwnedProperties());
	}

	/**
	 * @since 1.3
	 */
	public static @NonNull Variable getOwnedResult(@NonNull IterateExp iterateExp) {
		return ClassUtil.requireNonNull(iterateExp.getOwnedResult());
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull LambdaParameter getOwnedResult(@NonNull LambdaType asLambdaType) {
		return ClassUtil.requireNonNull(asLambdaType.getOwnedResult());
	}

	/**
	 * @since 1.3
	 */
	public static @NonNull OCLExpression getOwnedSource(@NonNull CallExp object) {
		return ClassUtil.requireNonNull(object.getOwnedSource());
	}

	/**
	 * Return an iterable of TemplateArgument after asserting that creation is unnecessary since the list is non-empty.
	 *
	 * @since 7.0
	 */
	public static @NonNull Iterable<@NonNull TemplateArgument> getOwnedTemplateArguments(@NonNull TemplateableElement asTemplateableElement) {
		return getOwnedTemplateArgumentsList(asTemplateableElement, false);
	}

	/**
	 * Return the list of TemplateArgument after asserting that creation is unnecessary since the list is non-empty.
	 *
	 * @since 7.0
	 */
	public static @NonNull List<@NonNull TemplateArgument> getOwnedTemplateArgumentsList(@NonNull TemplateableElement asTemplateableElement) {
		return getOwnedTemplateArgumentsList(asTemplateableElement, false);
	}

	/**
	 * Return the list of TemplateArgument optionally forcing creation rather than asserting that creation is unnecessary since the list is non-empty.
	 *
	 * @since 7.0
	 */
	public static @NonNull List<@NonNull TemplateArgument> getOwnedTemplateArgumentsList(@NonNull TemplateableElement asTemplateableElement, boolean force) {
		if (!force) {
			Iterable<@NonNull TemplateArgument> asTemplateArguments = asTemplateableElement.basicGetOwnedTemplateArguments();
			assert asTemplateArguments != null : "Non-empty template arguments expected - use basicGetOwnedTemplateArguments";
		}
		return ClassUtil.nullFree(asTemplateableElement.getOwnedTemplateArguments());
	}

	/**
	 * Return an iterable of TemplateParameter after asserting that creation is unnecessary since the list is non-empty.
	 *
	 * @since 7.0
	 */
	public static @NonNull Iterable<@NonNull TemplateParameter> getOwnedTemplateParameters(@NonNull TemplateableElement asTemplateableElement) {
		return getOwnedTemplateParametersList(asTemplateableElement, false);
	}

	/**
	 * Return the list of TemplateParameter after asserting that creation is unnecessary since the list is non-empty.
	 *
	 * @since 7.0
	 */
	public static @NonNull List<@NonNull TemplateParameter> getOwnedTemplateParametersList(@NonNull TemplateableElement asTemplateableElement) {
		return getOwnedTemplateParametersList(asTemplateableElement, false);
	}
	/**
	 * Return the list of TemplateParameter optionally forcing creation rather than asserting that creation is unnecessary since the list is non-empty.
	 *
	 * @since 7.0
	 */
	public static @NonNull List<@NonNull TemplateParameter> getOwnedTemplateParametersList(@NonNull TemplateableElement asTemplateableElement, boolean force) {
		if (!force) {
			Iterable<@NonNull TemplateParameter> asTemplateParameters = asTemplateableElement.basicGetOwnedTemplateParameters();
			assert asTemplateParameters != null : "Non-empty template parameters expected - use basicGetOwnedTemplateParameters";
		}
		return ClassUtil.nullFree(asTemplateableElement.getOwnedTemplateParameters());
	}

	/**
	 * @since 1.3
	 */
	public static @NonNull OCLExpression getOwnedThen(@NonNull IfExp ifExp) {
		return ClassUtil.requireNonNull(ifExp.getOwnedThen());
	}

	/**
	 * @since 1.3
	 */
	public static @NonNull OCLExpression getOwnedValue(@NonNull MapLiteralPart mapLiteralPart) {
		return ClassUtil.requireNonNull(mapLiteralPart.getOwnedValue());
	}

	/**
	 * @since 1.3
	 */
	public static @NonNull /*Let*/Variable getOwnedVariable(@NonNull LetExp letExp) {
		return ClassUtil.requireNonNull(letExp.getOwnedVariable());
	}

	/**
	 * @since 7.0
	 */
	public static org.eclipse.ocl.pivot.@NonNull Class getOwningClass(@NonNull Feature feature) {
		return ClassUtil.requireNonNull(feature.getOwningClass());
	}

	/**
	 * @since 1.4
	 */
	public static @NonNull Enumeration getOwningEnumeration(@NonNull EnumerationLiteral enumerationLiteral) {
		return ClassUtil.requireNonNull(enumerationLiteral.getOwningEnumeration());
	}

	/**
	 * @since 1.3
	 */
	@Deprecated /* use getContainingPackage to ensure StateMachine does not fail */
	public static org.eclipse.ocl.pivot.@NonNull Package getOwningPackage(org.eclipse.ocl.pivot.@NonNull Class asClass) {
		return ClassUtil.requireNonNull(asClass.getOwningPackage());
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull Stereotype getOwningStereotype(@NonNull StereotypeExtender asStereotypeExtender) {
		return ClassUtil.requireNonNull(asStereotypeExtender.getOwningStereotype());
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull TemplateableElement getOwningTemplateableElement(@NonNull TemplateParameter asTemplateParameter) {
		return ClassUtil.requireNonNull(asTemplateParameter.getOwningTemplateableElement());
	}

	/**
	 * @since 1.3
	 */
	public static @NonNull Iterable<org.eclipse.ocl.pivot.@NonNull Class> getPartialClasses(@NonNull CompleteClass completeClass) {
		return ClassUtil.nullFree(completeClass.getPartialClasses());
	}

	/**
	 * @since 1.10
	 */
	public static @NonNull Iterable<org.eclipse.ocl.pivot.@NonNull Package> getPartialPackages(@NonNull CompletePackage completePackage) {
		return ClassUtil.nullFree(completePackage.getPartialPackages());
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull List<org.eclipse.ocl.pivot.@NonNull Package> getPartialPackagesList(@NonNull CompletePackage completePackage) {
		return ClassUtil.nullFree(completePackage.getPartialPackages());
	}

	/**
	 * @since 1.4
	 */
	public static @NonNull Iterable<@NonNull Operation> getRedefinedOperations(@NonNull Operation operation) {
		return ClassUtil.nullFree(operation.getRedefinedOperations());
	}

	/**
	 * @since 1.3
	 */
	public static @NonNull Iterable<@NonNull Property> getRedefinedProperties(@NonNull Property property) {
		return ClassUtil.nullFree(property.getRedefinedProperties());
	}

	/**
	 * @since 1.4
	 */
	public static @NonNull Iteration getReferredIteration(@NonNull LoopExp loopExp) {
		return ClassUtil.requireNonNull(loopExp.getReferredIteration());
	}

	/**
	 * @since 1.4
	 */
	public static @NonNull EnumerationLiteral getReferredLiteral(@NonNull EnumLiteralExp enumLiteralExp) {
		return ClassUtil.requireNonNull(enumLiteralExp.getReferredLiteral());
	}

	public static @NonNull Operation getReferredOperation(@NonNull CallExp callExp) {
		return ClassUtil.requireNonNull(basicGetReferredOperation(callExp));
	}

	/**
	 * @since 1.1
	 */
	public static @NonNull Property getReferredProperty(@NonNull NavigationCallExp navigationCallExp) {
		if (navigationCallExp instanceof PropertyCallExp) {
			return ClassUtil.requireNonNull(((PropertyCallExp)navigationCallExp).getReferredProperty());
		}
		else if (navigationCallExp instanceof OppositePropertyCallExp) {
			Property referredProperty = ClassUtil.requireNonNull(((OppositePropertyCallExp)navigationCallExp).getReferredProperty());
			if (referredProperty.eIsProxy() ) {
				throw new IllegalStateException("Unresolved referred property proxy '" + EcoreUtil.getURI(referredProperty) + "' at '" + EcoreUtil.getURI(navigationCallExp) + "'");
			}
			return ClassUtil.requireNonNull(referredProperty.getOpposite());
		}
		else {
			throw new IllegalStateException();
		}
	}

	/**
	 * @since 1.10
	 */
	public static @NonNull Property getReferredProperty(@NonNull ShadowPart shadowPart) {
		return ClassUtil.requireNonNull(shadowPart.getReferredProperty());
	}

	/**
	 * @since 1.3
	 */
	public static @NonNull Type getReferredType(@NonNull TypeExp typeExp) {
		return ClassUtil.requireNonNull(typeExp.getReferredType());
	}

	/**
	 * @since 1.3
	 */
	public static @NonNull VariableDeclaration getReferredVariable(@NonNull VariableExp variableExp) {
		return ClassUtil.requireNonNull(variableExp.getReferredVariable());
	}

	/**
	 * @since 1.3
	 */
	public static @NonNull Resource getResource(@NonNull EObject eObject) {
		return ClassUtil.requireNonNull(eObject.eResource());
	}

	public static @NonNull Type getResultType(@NonNull LambdaType lambdaType) {
		return getType(getOwnedResult(lambdaType));
	}

	/**
	 * @since 1.4
	 */
	public static int getSeverity(@NonNull EnvironmentFactory environmentFactory) {
		Severity severity = environmentFactory.getValue(PivotValidationOptions.EcoreValidation);
		if (severity != null) {
			switch (severity) {
				case ERROR: return Diagnostic.ERROR;
				case IGNORE: return Diagnostic.OK;
				case INFO: return Diagnostic.INFO;
				case WARNING: return Diagnostic.WARNING;
			}
		}
		return Diagnostic.ERROR;
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull String getSpecificationRole(@NonNull LanguageExpression asSpecification) {
		Constraint asConstraint = asSpecification.getOwningConstraint();
		if (asConstraint != null) {
			EReference eContainmentFeature = asConstraint.eContainmentFeature();
			if (eContainmentFeature == PivotPackage.Literals.CLASS__OWNED_INVARIANTS) {
				return PivotConstantsInternal.INVARIANT_ROLE;
			}
			else if (eContainmentFeature == PivotPackage.Literals.NAMESPACE__OWNED_CONSTRAINTS) {
				return PivotConstantsInternal.CONSTRAINT_ROLE;
			}
			else if (eContainmentFeature == PivotPackage.Literals.OPERATION__OWNED_PRECONDITIONS) {
				return PivotConstantsInternal.PRECONDITION_ROLE;
			}
			else if (eContainmentFeature == PivotPackage.Literals.OPERATION__OWNED_POSTCONDITIONS) {
				return PivotConstantsInternal.POSTCONDITION_ROLE;
			}
		}
		else {
			EReference eContainmentFeature = asSpecification.eContainmentFeature();
			if (eContainmentFeature == PivotPackage.Literals.PROPERTY__OWNED_EXPRESSION) {
				return PivotConstantsInternal.INITIALIZER_ROLE;
			}
			else if (eContainmentFeature == PivotPackage.Literals.OPERATION__BODY_EXPRESSION) {
				return PivotConstantsInternal.BODY_ROLE;
			}
		}
		return PivotConstantsInternal.UNKNOWN_ROLE;
	}

	/**
	 * Return the prevailing StandardLibrary, from the executor if there is one, else from the thread EnvironmentFactory
	 * which will be created if necessary.
	 *
	 * @since 7.0
	 */
	public static @NonNull StandardLibrary getStandardLibrary(@Nullable Notifier notifier) {
		StandardLibrary standardLibrary = ThreadLocalExecutor.basicGetStandardLibrary();
		if (standardLibrary != null) {
			return standardLibrary;
		}
		EnvironmentFactory environmentFactory = getEnvironmentFactory(notifier);
		return environmentFactory.getStandardLibrary();
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull Stereotype getStereotype(@NonNull ElementExtension elementExtension) {
		return ClassUtil.requireNonNull(elementExtension.getStereotype());
	}

	/**
	 * @since 1.3
	 */
	public static @NonNull Iterable<org.eclipse.ocl.pivot.@NonNull Class> getSuperClasses(org.eclipse.ocl.pivot.@NonNull Class asClass) {
		return ClassUtil.nullFree(asClass.getSuperClasses());
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull List<org.eclipse.ocl.pivot.@NonNull Class> getSuperClassesList(org.eclipse.ocl.pivot.@NonNull Class asClass) {
		return ClassUtil.nullFree(asClass.getSuperClasses());
	}

	/**
	 * Return the type of a TypedElement, exploiting the known non-null characteristics.
	 * @throws IllegalStateException for a null type
	 *
	 * @since 1.3
	 */
	public static @NonNull Type getType(@NonNull TypedElement typedElement) {
		return ClassUtil.requireNonNull(typedElement.getType());
	}

	/**
	 * Return the type of a TupleLiteralExp, exploiting the known non-null characteristics.
	 * @throws IllegalStateException for a null type
	 *
	 * @since 1.3
	 */
	public static @NonNull TupleType getType(@NonNull TupleLiteralExp tupleLiteralExp) {
		return ClassUtil.requireNonNull((TupleType)tupleLiteralExp.getType());
	}

	/**
	 * @since 7.0
	 */		// XXX FIXME resolve getType() conflict.
	public static @NonNull Type getTypeInternal(@NonNull TypedElement typedElement) {
		Type type = getType(typedElement);
		//		type = getType(type);
		type = getNonLambdaType(type);
		if (type instanceof SelfType) {
			if (typedElement instanceof Parameter) {
				Operation operation = ((Parameter)typedElement).getOwningOperation();
				if (operation != null) {
					org.eclipse.ocl.pivot.Class selfType = operation.getOwningClass();
					if (selfType != null) {
						type = selfType;
					}
				}
			}
		}
		return type;
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull String getURI(@NonNull CompletePackage completePackage) {
		return completePackage.getURI();
	}

	/**
	 * Return the unresolvedConstrainingClasses Class instance for installation as the TemplateParameter.constrainingClasses
	 * during parsing until pivots are resolved.
	 *
	 * @since 7.0
	 */
	private static org.eclipse.ocl.pivot.@NonNull Class getUnresolvedConstrainingClasses() {
		org.eclipse.ocl.pivot.Class unresolvedConstrainingClasses2 = unresolvedConstrainingClasses;
		if (unresolvedConstrainingClasses2 == null) {
			unresolvedConstrainingClasses = unresolvedConstrainingClasses2 = new ClassImpl()
			{
				{ setName("Unresolved Constraining Classes"); }
			};
		}
		return unresolvedConstrainingClasses2;
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull Type getValueType(@NonNull KeyValueType entryType) {
		return ClassUtil.requireNonNull(entryType.getValueType());
	}

	/**
	 * @since 7.0
	 */
	public static boolean hasUnresolvedConstrainingClasses(@NonNull List<org.eclipse.ocl.pivot.@NonNull Class> constrainingClasses) {
		return (constrainingClasses.size() == 1) && (constrainingClasses.get(0) == unresolvedConstrainingClasses);
	}

	public static @NonNull Operation initOperation(@NonNull Operation asOperation, @NonNull ExpressionInOCL asExpressionInOCL) {
		for (Variable asParameterVariable : asExpressionInOCL.getOwnedParameters()) {
			String parameterName = ClassUtil.requireNonNull(asParameterVariable.getName());
			Type parameterType = ClassUtil.requireNonNull(asParameterVariable.getType());
			Parameter asParameter = createParameter(parameterName, parameterType, asParameterVariable.isIsRequired());
			asParameterVariable.setRepresentedParameter(asParameter);
			asOperation.getOwnedParameters().add(asParameter);
		}
		asOperation.setBodyExpression(asExpressionInOCL);
		asOperation.setType(asExpressionInOCL.getType());
		asOperation.setIsRequired(asExpressionInOCL.isIsRequired());
		return asOperation;
	}

	/**
	 * The default ResourceSet.getLoadOptions() do not support loading models that reference themselves.
	 * Setting XMLResource.OPTION_DEFER_IDREF_RESOLUTION to true avoids this problem.
	 * See Bug 499442.
	 * @since 1.3
	 */
	public static void initializeLoadOptionsToSupportSelfReferences(@NonNull ResourceSet resourceSet) {
		resourceSet.getLoadOptions().put(XMLResource.OPTION_DEFER_IDREF_RESOLUTION, true);
	}

	/**
	 * @since 7.0
	 */
	public static boolean isASURI(@Nullable URI uri) {
		if (uri == null) {
			return false;
		}
		String fileExtension = uri.fileExtension();
		if (fileExtension == null) {
			return false;
		}
		return fileExtension.endsWith(AS_EXTENSION_SUFFIX);
	}

	/**
	 * Return true if type uses an aggregate (-&gt;) rather than object (.) navigation operator.
	 */
	public static boolean isAggregate(Type type) {
		return type instanceof IterableType;
	}

	public static boolean isAggregateNavigationOperator(/*@NonNull*/ String operatorName) {
		return AGGREGATE_NAVIGATION_OPERATOR.equals(operatorName)
				|| SAFE_AGGREGATE_NAVIGATION_OPERATOR.equals(operatorName);
	}

	/**
	 * Return true if list is EcoreELIst.isContainment().
	 * @since 7.0
	 */
	@Deprecated /* Use known caller context rather than this unreliable tacky deduction */
	public static <T extends EObject> boolean isContainmentEList(@NonNull List<? super T> list) {
		if (list instanceof ContainmentArrayList) {
			return true;
		}
		if (list instanceof EObjectContainmentEList) {
			return true;
		}
		if (list.getClass().getName().equals(ResourceImpl.class.getName()+"$ContentsEList")) {
			return true;
		};
		return false;
	}

	/**
	 * @since 1.11
	 */
	public static boolean isDataType(@NonNull CompleteClass completeClass) {
		return completeClass.getPrimaryClass() instanceof DataType;
	}

	/**
	 * Return true if the sole purpose of asPackage is to host implicit opposite properties.
	 * @since 7.0
	 */
	public static boolean isImplicitPackage(org.eclipse.ocl.pivot.@NonNull Package asPackage) {
		boolean hasImplicits = false;
		if (Orphanage.isOrphanage(asPackage)) {
			return true;
		}
		if (!asPackage.getOwnedAnnotations().isEmpty()) {
			return false;
		}
		if (!asPackage.getOwnedComments().isEmpty()) {
			return false;
		}
		if (!asPackage.getOwnedConstraints().isEmpty()) {
			return false;
		}
		if (!asPackage.getOwnedExtensions().isEmpty()) {
			return false;
		}
		if (!asPackage.getOwnedInstances().isEmpty()) {
			return false;
		}
		for (org.eclipse.ocl.pivot.Package asNestedPackage : getOwnedPackages(asPackage)) {
			if (!isImplicitPackage(asNestedPackage)) {
				return false;
			}
		}
		for (org.eclipse.ocl.pivot.Class asClass : getOwnedClasses(asPackage)) {
			if (!asClass.getOwnedAnnotations().isEmpty()) {
				return false;
			}
			if (!asClass.getOwnedBehaviors().isEmpty()) {
				return false;
			}
			if (asClass.basicGetOwnedTemplateArguments() != null) {
				return false;
			}
			if (!asClass.getOwnedComments().isEmpty()) {
				return false;
			}
			if (!asClass.getOwnedConstraints().isEmpty()) {
				return false;
			}
			if (!asClass.getOwnedExtensions().isEmpty()) {
				return false;
			}
			if (!asClass.getOwnedInvariants().isEmpty()) {
				return false;
			}
			if (!asClass.getOwnedOperations().isEmpty()) {
				return false;
			}
			for (Property asProperty : getOwnedProperties(asClass)) {
				if (!asProperty.isIsImplicit()) {
					return false;
				}
				hasImplicits = true;
			}
		}
		return hasImplicits;
	}

	/**
	 * @since 7.0
	 */
	public static boolean isLibrary(@NonNull EPackage ePackage) {
		EAnnotation asLibraryAnnotation = ePackage.getEAnnotation(PivotConstants.AS_LIBRARY_ANNOTATION_SOURCE);
		return asLibraryAnnotation != null;
	}

	/**
	 * Return true if the testNameSuffix system property has been set to indicate tests are
	 * running under the supervision of the maven-surefire-plugin..
	 * @since 7.0
	 */
	public static boolean isMavenSurefire() {
		String testNameSuffix = System.getProperty("testNameSuffix", "");
		return (testNameSuffix != null) && testNameSuffix.startsWith("maven");
	}

	/**
	 * @since 7.0
	 */
	public static boolean isNonLambdaTypeRequired(@NonNull TypedElement asTypedElement) {
		Type type = asTypedElement.getType();
		if (type instanceof LambdaType) {
			LambdaParameter asResult = getOwnedResult((LambdaType)type);
			return asResult.isIsRequired();
		}
		else {
			return asTypedElement.isIsRequired();
		}
	}

	public static boolean isObjectNavigationOperator(/*@NonNull*/ String operatorName) {
		return OBJECT_NAVIGATION_OPERATOR.equals(operatorName)
				|| SAFE_OBJECT_NAVIGATION_OPERATOR.equals(operatorName);
	}

	/**
	 * Return  true if this is a synthetic property whose definition is provided by the Orphanage.
	 * @since 7.0
	 */
	public static boolean isOrphanProperty(@NonNull Property property) {
		if (property.getOwningClass() instanceof TupleType) {
			return true;
		}
		return false;
	}

	/**
	 * Return  true if this is a synthetic type whose definition is provided by the Orphanage.
	 * @since 7.0
	 */
	public static boolean isOrphanType(@NonNull Type type) {	// FIXME org.eclipse.ocl.pivot.Class
		if (type instanceof LambdaType) {
			return true;
		}
		else if (type instanceof TupleType) {
			return true;
		}
		else if (type instanceof TemplateableElement){
			return ((TemplateableElement)type).basicGetOwnedTemplateArguments() != null;
		}
		else {
			return false;
		}
	}

	public static boolean isSafeNavigationOperator(/*@NonNull*/ String operatorName) {
		return SAFE_AGGREGATE_NAVIGATION_OPERATOR.equals(operatorName)
				|| SAFE_OBJECT_NAVIGATION_OPERATOR.equals(operatorName);
	}

	/**
	 * @since 1.1
	 */
	public static boolean isSameOperation(@NonNull OperationId operationId1, @NonNull OperationId operationId2) {
		if (operationId1 == operationId2) {
			return true;
		}
		if (!operationId1.getName().equals(operationId2.getName())) {
			return false;
		}
		if (!operationId1.getParametersId().equals(operationId2.getParametersId())) {
			return false;
		}
		return true;
	}

	/**
	 * Return true if the testNameSuffix system property has been set to indicate tests are
	 * running under the supervision of the tycho-surefire-plugin..
	 * @since 7.0
	 */
	public static boolean isTychoSurefire() {
		String testNameSuffix = System.getProperty("testNameSuffix", "");
		return (testNameSuffix != null) && testNameSuffix.startsWith("tycho");
	}

	/**
	 * @since 7.0
	 */
	public static boolean isValidIdentifier(@Nullable String value) {
		if (value == null) {
			return false;
		}
		int iMax = value.length();
		if (iMax <= 0) {
			return false;
		}
		for (int i = 0; i < iMax; i++) {
			char c = value.charAt(i);
			if (('A' <= c) && (c <= 'Z')) {
			}
			else if (('a' <= c) && (c <= 'z')) {
			}
			else if (c == '_') {
			}
			else if (('0' <= c) && (c <= '9') && (i > 0)) {
			}
			else {
				return false;
			}
		}
		return true;
	}

	/**
	 * @since 7.0
	 */
	@Deprecated /* @deprecated not used */
	public static <T extends EObject> void refreshList(@Nullable List<? super T> oldElements, @Nullable List<? extends T> newElements) {
		if (oldElements == null) {
			return;			// Never happens but avoids need for null validation in caller
		}
		boolean isContainment = isContainmentEList(oldElements);
	//	assert isContainment;
		refreshList(oldElements, isContainment, newElements);
	}

	/**
	 * @since 7.0
	 */
	@Deprecated /* @deprecated not used */
	public static <T extends EObject> void refreshSet(@Nullable List<? super T> oldElements, @Nullable Collection<? extends T> newElements) {
		if (oldElements == null) {
			return;			// Never happens but avoids need for null validation in caller
		}
		boolean isContainment = isContainmentEList(oldElements);
	//	assert isContainment;
		refreshSet(oldElements, isContainment, newElements);
	}

	/**
	 * @since 7.0
	 */
	public static <T extends EObject> void refreshList(@Nullable List<? super T> oldElements, boolean isContainment, @Nullable List<? extends T> newElements) {
		if (oldElements == null) {
			return;			// Never happens but avoids need for null validation in caller
		}
		assert isContainment == isContainmentEList(oldElements);	// XXX debugging
		if (newElements == null) {
			if (oldElements.size() > 0) {
				oldElements.clear();
			}
			return;
		}
		for (int k = newElements.size(); k-- > 0; ) {
			T newElement = newElements.get(k);
			if (newElement != null) {
				EObject newElementContainer = newElement.eContainer();
				assert !(newElementContainer instanceof EObjectContainmentEList) || (newElementContainer == ((EObjectContainmentEList<?>)oldElements).getNotifier()) : "Child stealing attempted";
				if (newElement.eIsProxy()) {
					oldElements.remove(newElement);			// Lose oldContent before adding possible 'duplicates'
				}
			}
		}
		for (int k = oldElements.size(); k-- > 0; ) {
			Object oldElement = oldElements.get(k);
			if (!newElements.contains(oldElement)) {
				if (isContainment && (oldElement instanceof Namespace)) {
					((Namespace)oldElement).eraseContents();
//				if (oldElement instanceof NamespaceImpl) {
//					((NamespaceImpl)oldElement).eraseContents();
				}
				oldElements.remove(k);			// Lose oldContent before adding possible 'duplicates'
			}
		}
		boolean hasDuplicates = false;
		int newMax = newElements.size();
		for (int i = 0; i < newMax; i++) {					// Invariant: lists are equal up to index i
			T newElement = newElements.get(i);
			int oldMax = oldElements.size();
			boolean reused = false;;
			for (int j = i; j < oldMax; j++) {
				Object oldElement = oldElements.get(j);
				if (oldElement == newElement) {
					if (j != i) {
						oldElements.remove(j);
						oldElements.add(i, newElement);
					}
					reused = true;
					break;
				}
			}
			if (!reused) {
				if (i < oldMax) {
					oldElements.add(i, newElement);
				}
				else {
					if (!oldElements.add(newElement)) {
						hasDuplicates = true;
					}
				}
			}
			assert hasDuplicates || (newElements.get(i) == oldElements.get(i));
		}
		for (int k = oldElements.size(); k > newMax; ) {
			oldElements.remove(--k);
		}
		assert hasDuplicates || (newElements.size() == oldElements.size());
	}

	/**
	 * @since 7.0
	 */
	public static void refreshName(@NonNull NamedElement pivotNamedElement, @Nullable String newName) {
		String oldName = pivotNamedElement.getName();
		if ((newName != oldName) && ((newName == null) || !newName.equals(oldName))) {
			pivotNamedElement.setName(newName);
		}
	}

	/**
	 * @since 7.0
	 */
	public static void refreshNsURI(org.eclipse.ocl.pivot.@NonNull Package pivotPackage, String newNsURI) {
		String oldNsURI = pivotPackage.getURI();
		if ((newNsURI != oldNsURI) && ((newNsURI == null) || !newNsURI.equals(oldNsURI))) {
			pivotPackage.setURI(newNsURI);
		}
	}

	/**
	 * @since 7.0
	 */
	public static <T extends EObject> void refreshSet(@Nullable List<? super T> oldElements, boolean isContainment, @Nullable Collection<? extends T> newElements) {
		if (oldElements == null) {
			return;			// Never happens but avoids need for null validation in caller
		}
		assert isContainment == isContainmentEList(oldElements);	// XXX debugging
		if (newElements == null) {
			oldElements.clear();
			return;
		}
		for (int i = oldElements.size(); i-- > 0;) {	// Remove any oldElements not in newElements
			Object oldElement = oldElements.get(i);
			if (!newElements.contains(oldElement)) {
				if (isContainment && (oldElement instanceof Namespace)) {
					((Namespace)oldElement).eraseContents();
				}
				oldElements.remove(i);
			}
		}
		for (T newElement : newElements) {				// Add any newElements not in oldElements
			if ((newElement != null) && !newElement.eIsProxy() && !oldElements.contains(newElement)) {
				oldElements.add(newElement);
			}
		}
	}
	/**
	 * @since 7.0
	 */
	public static void removeDetail(@NonNull TypedElement asTypedElement, @NonNull String annotationName, @NonNull String detailName) {
		Annotation asAnnotation = basicGetAnnotation(asTypedElement, annotationName);
		if (asAnnotation != null) {
			List<@NonNull Detail> asDetails = getOwnedDetails(asAnnotation);
			Detail asDetail = NameUtil.getNameable(asDetails, detailName);
			if (asDetail != null) {
				asDetails.remove(asDetail);
			}
			if (asDetails.isEmpty() && asAnnotation.getReferences().isEmpty() && asAnnotation.getOwnedContents().isEmpty()) {
				asTypedElement.getOwnedAnnotations().remove(asAnnotation);
			}
		}
	}

	/**
	 * Replace oldChild at its eContainer.eContainmentFeature by newChild.
	 * @since 1.3
	 */
	public static void replaceChild(@NonNull EObject oldChild, @NonNull EObject newChild) {
		EObject eContainer = oldChild.eContainer();
		EReference eContainmentFeature = oldChild.eContainmentFeature();
		if (eContainmentFeature.isMany()) {
			@SuppressWarnings("unchecked") EList<EObject> list = (EList<EObject>)eContainer.eGet(eContainmentFeature);
			int index = list.indexOf(oldChild);
			assert index >= 0;
			resetContainer(oldChild);
			list.add(index, newChild);
		}
		else {
			resetContainer(oldChild);
			eContainer.eSet(eContainmentFeature, newChild);
		}
	}


	/**
	 * Detach object from its container so that a child-stealing detection is avoided when attaching to a new container.
	 * @since 7.0
	 */
	public static void resetContainer(@NonNull EObject eObject) {
		EStructuralFeature eContainingFeature = eObject.eContainingFeature();
		if (eContainingFeature != null) {
			EObject eContainer = eObject.eContainer();
			if (eContainer != null) {
				if (!eContainingFeature.isMany()) {
					eContainer.eSet(eContainingFeature, null);
				}
				else {
					Object objects = eContainer.eGet(eContainingFeature);
					if (objects instanceof List<?>) {
						((List<?>)objects).remove(eObject);
					}
				}
			}
		}
	}
	/**
	 * Eliminate the executor for this thread in order to force a new Executor and ModelManager to be
	 * created. This is necessary to lose the caches created prior to a model change. It may also be
	 * invoked to avoid waiting for a stale Exector to be garbage collected.
	 *
	 * @since 1.14
	 */
	public static void resetExecutor() {
		ThreadLocalExecutor.reset();
	}

	/**
	 * Define oclExpression as the bodyExpression of an expressionInOCL, and if non-null
	 * also define stringExpression as the OCL-languaged body.
	 */
	public static void setBody(@NonNull ExpressionInOCL expressionInOCL, @Nullable OCLExpression oclExpression, @Nullable String stringExpression) {
		expressionInOCL.setBody(stringExpression != null ? StringUtil.trimSingleLineText(stringExpression) : stringExpression);
		expressionInOCL.setOwnedBody(oclExpression);
		expressionInOCL.setType(oclExpression != null ? oclExpression.getType() : null);
		expressionInOCL.setIsRequired((oclExpression != null) && oclExpression.isIsRequired());;
	}

	/**
	 * @since 7.0
	 */
	public static void setESObject(@NonNull Element asObject, @NonNull EObject esObject) {
		((PivotObjectImpl)asObject).setESObject(esObject);
	}

	/**
	 * Configure pivotElement as having unresolved constraining classes. This inhibits premature
	 * determination of the appropriate NormalizedTemplateParameter during parsing before pivots are resolved.
	 *
	 * @since 7.0
	 */
	public static void setUnresolvedConstrainingClasses(@NonNull TemplateParameter pivotElement) {
		List<org.eclipse.ocl.pivot.Class> constrainingClasses = pivotElement.getConstrainingClasses();
		constrainingClasses.clear();
		constrainingClasses.add(getUnresolvedConstrainingClasses());	// inhibit use of NormalizedTemplateParameter
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull URI trimASExtensionSuffix(@NonNull URI uri) {
		String fileExtension = uri.fileExtension();
		assert fileExtension.endsWith(AS_EXTENSION_SUFFIX);
		return uri.trimFileExtension().appendFileExtension(fileExtension.substring(0, fileExtension.length() - AS_EXTENSION_SUFFIX.length()));
	}
}
