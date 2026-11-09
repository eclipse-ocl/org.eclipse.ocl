/*******************************************************************************
 * Copyright (c) 2014, 2025 Willink Transformations and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v2.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/epl-v20.html
 *
 * Contributors:
 *   E.D.Willink - initial API and implementation
 *******************************************************************************/
package org.eclipse.ocl.pivot.utilities;

import java.util.Collections;
import java.util.List;

import org.eclipse.jdt.annotation.NonNull;
import org.eclipse.jdt.annotation.Nullable;
import org.eclipse.ocl.common.OCLConstants;
import org.eclipse.ocl.pivot.Constraint;
import org.eclipse.ocl.pivot.Element;
import org.eclipse.ocl.pivot.Operation;
import org.eclipse.ocl.pivot.Property;
import org.eclipse.ocl.pivot.State;
import org.eclipse.ocl.pivot.TemplateParameter;
import org.eclipse.ocl.pivot.Type;
import org.eclipse.ocl.pivot.ids.CompletePackageId;
import org.eclipse.ocl.pivot.ids.IdManager;
import org.eclipse.ocl.pivot.internal.ClassImpl;
import org.eclipse.ocl.pivot.values.IntegerValue;
import org.eclipse.ocl.pivot.values.UnlimitedNaturalValue;

/**
 */
public interface PivotConstants
{
	/**
	 * The Package name of the shared metamodel.
	 */
	static final @NonNull String METAMODEL_NAME = "$metamodel$";

	/**
	 * The CompletePackageId for the merged library and metamodel aspects of the Pivot.
	 *
	 * @since 7.0
	 */
	public static final @NonNull CompletePackageId METAMODEL_ID = IdManager.getCompletePackageId(METAMODEL_NAME);

	/**
	 * The library aspect of the merged library and metamodel.
	 *
	 * @since 7.0
	 */
	public static final @NonNull String LIBRARY_ASPECT = "library";

	/**
	 * The metamodel aspect of the merged library and metamodel.
	 *
	 * @since 7.0
	 */
	public static final @NonNull String METAMODEL_ASPECT = "metamodel";

	/**
	 * The Package name of the orphanage.
	 * @since 7.0
	 */
	static final @NonNull String ORPHANAGE_NAME = "$$"; //"$orphanage$";

	static final @Nullable String ORPHANAGE_PREFIX = null;

	static final @NonNull String ORPHANAGE_URI = "http://www.eclipse.org/ocl/2015/Orphanage";

	/**
	 * @since 7.0
	 */
	public static final @NonNull CompletePackageId ORPHANAGE_ID = IdManager.getCompletePackageId(ORPHANAGE_NAME);

	/**
	 * @since 7.0
	 */
	static final @NonNull String PRIMITIVES_NAME = "$primitives$";

	/**
	 * @since 7.0
	 */
	static final @NonNull String PRIMITIVES_PREFIX = "prim";

	static final @NonNull String PRIMITIVES_URI = "http://www.eclipse.org/ocl/2015/Primitives";

	/**
	 * @since 7.0
	 */
	public static final @NonNull CompletePackageId PRIMITIVES_ID = IdManager.getCompletePackageId(PRIMITIVES_NAME);

	/**
	 * EPackage annotation indicating that the EPackage is an Ecore serialisation of an OCL AS Library.
	 * No details are defined for this EAnnotation.
	 * <p>
	 * This annotation is used by /org.eclipse.ocl.pivot/model/oclstdlib.ecore. It is not
	 * intended to be used by client code.
	 */
	static final @NonNull String AS_LIBRARY_ANNOTATION_SOURCE = "http://www.eclipse.org/OCL/ASLibrary";

	/**
	 * EPackage annotation indicating that the EPackage is an Ecore serialization of an OCL AS Metamodel.
	 * No details are defined for this EAnnotation.
	 * <p>
	 * This annotation is used by /org.eclipse.ocl.pivot/model/Pivot.ecore. It is not
	 * intended to be used by client code.
	 */
	static final @NonNull String AS_METAMODEL_ANNOTATION_SOURCE = "http://www.eclipse.org/OCL/ASMetamodel";

	/**
	 * EPackage/EClass annotation identifying sub-sections groupings in the OCL Standard Library documentation.
	 */
	static final @NonNull String OMG_OCL_ANNOTATION_SOURCE = "http://www.omg.org/ocl";

	/**
	 * The annotation identifies an entry class for Ecore serialization of an OCL Map as an EMap.
	 * @since 7.0
	 */
	static final @NonNull String ENTRY_ECLASS_ANNOTATION_SOURCE = "http://www.eclipse.org/OCL/EntryEClass";

	/**
	 * The annotation identifies a lambda class for Ecore serialization of an OCL Lambda.
	 * @since 7.0
	 */
	static final @NonNull String LAMBDA_ECLASS_ANNOTATION_SOURCE = "http://www.eclipse.org/OCL/LambdaEClass";

	/**
	 * The annotated EClass is a co-EClass for the EOperations of an EDataType.
	 * @since 7.0
	 */
	static final @NonNull String CO_ECLASS_ANNOTATION_SOURCE = "http://www.eclipse.org/OCL/CoEClass";

	/**
	 * The annotated TypedElement/ETypedElement references a Type using the unbounded-collection-of-null-free-entries idiom.
	 * @since 7.0
	 */
	static final @NonNull String ECORE_MAP_ANNOTATION_SOURCE = "http://www.eclipse.org/OCL/EcoreMap";

	/**
	 * Annotation detail identifying an implementing OCL expression.
	 * @since 7.0
	 */
	static final @NonNull String BODY_DETAIL = "body"; //$NON-NLS-1$

	/**
	 * Annotation detail identifying an implementing Java class.
	 * @since 7.0
	 */
	static final @NonNull String CLASS_DETAIL = "class"; //$NON-NLS-1$

	/**
	 * @since 1.3
	 */
	static final @NonNull String AS_EXTENSION_SUFFIX = "as";
	static final @NonNull String ESSENTIAL_OCL_FILE_EXTENSION = "essentialocl";
	static final @NonNull String OCL_FILE_EXTENSION = "ocl";
	static final @NonNull String OCLINECORE_FILE_EXTENSION = "oclinecore";
	static final @NonNull String OCLSTDLIB_FILE_EXTENSION = "oclstdlib";
	static final @NonNull String OCL_AS_FILE_EXTENSION = "oclas";
	static final @NonNull String DOT_OCL_AS_FILE_EXTENSION = "." + OCL_AS_FILE_EXTENSION;

	/**
	 * @since 7.0
	 */
	static final @NonNull String OCL_CS_FILE_EXTENSION = "oclcs";

	/**
	 * @since 7.0
	 */
	static final @NonNull String OCLSTDLIB_CS_FILE_EXTENSION = "oclstdlibcs";

	/**
	 * String-valued URI prefix of a package defining the primitive types. Proxy references to
	 * e.g. OCL's String rather than Ecore's EString are constructed by just appending 'String' to
	 * the prefix.
	 */
	static final @NonNull String PRIMITIVE_TYPES_URI_PREFIX = "PRIMITIVE_TYPES_URI_PREFIX";

	/**
	 * EPackage annotation identifying models that must be imported.
	 * Each detail is an alias-name, import uri pair.
	 */
	static final @NonNull String IMPORT_ANNOTATION_SOURCE = "http://www.eclipse.org/OCL/Import";
	/**
	 * @since 1.4
	 */
	static final @NonNull String META_ANNOTATION_ANNOTATION_SOURCE = "http://www.eclipse.org/OCL/MetaAnnotation";
	static final @NonNull String SYSML_ANNOTATION_SOURCE = "http://www.omg.org/spec/SysML";

	/**
	 * ETypedElement annotation source identifying that a collection is null-free or that a nested collection has bounds.
	 */
	// XXX rename to reflect usage as Map/Entry template parameter non-null too */
	static final @NonNull String COLLECTION_ANNOTATION_SOURCE = "http://www.eclipse.org/OCL/Collection";
	/**
	 * ETypedElement annotation referencing an EGenericType to specify the lower bound of a nested collection.
	 * @since 7.0
	 */
	static final @NonNull String AGGREGATE_LOWER = "lower";
	/**
	 * ETypedElement annotation referencing an EGenericType to specify the use of the Map Of Entry in the concrete syntax if true (omitted default is false).
	 * @since 7.0
	 */
	static final @NonNull String AGGREGATE_MAP_OF_ENTRY = "mapOfEntry";
	/**
	 * ETypedElement annotation referencing an EGenericType whose (element) type is non-null if true (omitted default is false).
	 * @since 7.0
	 */
	static final @NonNull String AGGREGATE_NON_NULL = "nullFree";			// XXX respell
	/**
	 * ETypedElement annotation referencing an EGenericType to specify the upper bound of a nested collection.
	 * @since 7.0
	 */
	static final @NonNull String AGGREGATE_UPPER = "upper";

	/**
	 * EOperation annotation source for the additional precedence feature.
	 *
	 * @since 7.0
	 */
	static final @NonNull String OPERATION_ANNOTATION_SOURCE = "http://www.eclipse.org/OCL/Operation";

	/**
	 * EOperation annotation key for the additional invalidating feature.
	 *
	 * @since 7.0
	 */
	static final @NonNull String OPERATION_INVALIDATING_KEY = "invalidating";

	/**
	 * EOperation annotation key for the additional precedence feature.
	 *
	 * @since 7.0
	 */
	static final @NonNull String OPERATION_PRECEDENCE_KEY = "precedence";

	/**
	 * EOperation annotation key for the additional validating feature.
	 *
	 * @since 7.0
	 */
	static final @NonNull String OPERATION_VALIDATING_KEY = "validating";

	/**
	 * EPackage annotation source for the additional ownedPrecedences feature.
	 *
	 * @since 7.0
	 */
	static final @NonNull String PACKAGE_ANNOTATION_SOURCE = "http://www.eclipse.org/OCL/Package";

	/**
	 * EPackage annotation source for the additional ownedPrecedences feature.
	 *
	 * @since 7.0
	 */
	static final @NonNull String PACKAGE_PRECEDENCES_KEY = "precedences";

	/**
	 * EParameter annotation source for the additional isTypeOf feature.
	 *
	 * @since 7.0
	 */
	static final @NonNull String PARAMETER_ANNOTATION_SOURCE = "http://www.eclipse.org/OCL/Parameter";

	/**
	 * EParameter annotation key for the additional isTypeOf feature.
	 *
	 * @since 7.0
	 */
	static final @NonNull String PARAMETER_ISTYPEOF_KEY = "isTypeOf";

	/**
	 * EParameter annotation key for the additional iterator/accumulator role.
	 *
	 * @since 7.0
	 */
	static final @NonNull String PARAMETER_ROLE_KEY = "role";

	/**
	 * EParameter annotation detail for an iterator PARAMETER_ROLE_KEY.
	 *
	 * @since 7.0
	 */
	static final @NonNull String PARAMETER_ROLE_ACCUMULATOR = "ACCUMULATOR";

	/**
	 * EParameter annotation detail for an iterator PARAMETER_ROLE_KEY.
	 *
	 * @since 7.0
	 */
	static final @NonNull String PARAMETER_ROLE_ITERATOR = "ITERATOR";

	/**
	 * The default non-null of non-aggregates. This is not intended to be changed;
	 * just to document where the default is hardwired.
	 * \br
	 * Former user option:
	 * \br
	 * In UML, the default multiplicity for a TypedElement such as an Operation, Parameter or Property is [1],
	 * which prohibits the use of a null value. In contrast, in the Sample Ecore Model Editpr, the default is [?].
	 * The original default in the Eclipse OCL editors was the UML-like [1], but changed in 2015 to make OCLinEcore
	 * "Support for detection of invalid hazards makes the default more significant and a [?] default somewhat irritating.
	 * As of 2021-09, the default is therefore reverted to the UML-like [1], which is the default for this preference.
	 * You may set this preference True to retain the Ecore-like [?] default. Where you need to allow null values
	 * you are encouraged to specify [?] explicitly rather than relying on the implicit default.
	 * \br
	 * Design discussion in Issue #2176 following on from Bug 573836
	 *
	 * @since 7.0
	 */
	static final boolean DEFAULT_IS_REQUIRED = false;

	/**
	 * The default non-null-free of Collections, Lambdas, Maps and Tuples. This is not intended to be changed;
	 * just to document where the default is hardwired.
	 *
	 * @since 7.0
	 */
	static final boolean DEFAULT_AGGREGATE_IS_REQUIRED = true;

	/**
	 * The default null-free-ness of Maps and Collections. This is not intended to be changed;
	 * just to document where the default is hardwired.
	 *
	 * @since 7.0
	 */
	static final boolean DEFAULT_IS_NULL_FREE = false;

	/**
	 * The default lower bounds of Maps and Collections. This is not intended to be changed;
	 * just to document where the default is hardwired.
	 *
	 * @since 7.0
	 */
	static final @NonNull IntegerValue DEFAULT_LOWER_BOUND = ValueUtil.ZERO_VALUE;

	/**
	 * The default upper bounds of Maps and Collections. This is not intended to be changed;
	 * just to document where the default is hardwired.
	 *
	 * @since 7.0
	 */
	static final @NonNull UnlimitedNaturalValue DEFAULT_UPPER_BOUND = ValueUtil.UNLIMITED_VALUE;

	/**
	 * UNSPECIFIED_TYPE may be used as the default/unspecified value of a keyType/entryType of a KeyValueType.
	 *
	 * @since 7.0
	 */
	static final @NonNull Type UNSPECIFIED_TYPE = new ClassImpl() {};

	static final @NonNull String AGGREGATE_NAVIGATION_OPERATOR = "->";
	static final @NonNull String SAFE_AGGREGATE_NAVIGATION_OPERATOR = "?->";
	static final @NonNull String OBJECT_NAVIGATION_OPERATOR = ".";
	static final @NonNull String SAFE_OBJECT_NAVIGATION_OPERATOR = "?.";
	static final @NonNull String GREATER_THAN_OPERATOR = ">";
	static final @NonNull String GREATER_THAN_OR_EQUAL_OPERATOR = ">=";
	static final @NonNull String LESS_THAN_OPERATOR = "<";
	static final @NonNull String LESS_THAN_OR_EQUAL_OPERATOR = "<=";
	/**
	 * @since 1.18
	 */
	static final @NonNull String WILDCARD_NAME = "$?";

	static final @NonNull String OCL_LANGUAGE = "OCL";			// More visible UMLUtil.Language_OCL
	static final @NonNull String OCL_NAME = "ocl";

	static final @NonNull String MESSAGE_PART_NAME = "message";
	static final @NonNull String SEVERITY_PART_NAME = "severity";
	static final @NonNull String STATUS_PART_NAME = "status";

	/**
	 * @since 7.0
	 */
	static final @NonNull String ENTRY_KEY_NAME = "key";
	/**
	 * @since 7.0
	 */
	static final @NonNull String ENTRY_VALUE_NAME = "value";

	/**
	 * Stereotype applied to operation body conditions.
	 */
	static final @NonNull String BODY_NAME = "body"; //$NON-NLS-1$

	/**
	 * Stereotype applied derived value expressions.
	 */
	static final @NonNull String DERIVATION_NAME = "derivation"; //$NON-NLS-1$

	/**
	 * Stereotype applied initial value expressions.
	 */
	static final @NonNull String INITIAL_NAME = "initial"; //$NON-NLS-1$

	/**
	 * Stereotype applied to classifier invariant constraints.
	 */
	static final @NonNull String INVARIANT_NAME = "invariant"; //$NON-NLS-1$

	/**
	 * Stereotype applied to operation postcondition constraints.
	 */
	static final @NonNull String POSTCONDITION_NAME = "postcondition"; //$NON-NLS-1$

	/**
	 * Stereotype applied to operation precondition constraints.
	 */
	static final @NonNull String PRECONDITION_NAME = "precondition"; //$NON-NLS-1$

	/**
	 * The name of the operation result variable 'result'.
	 */
	static final @NonNull String RESULT_NAME = "result"; //$NON-NLS-1$

	/**
	 * The name of the context variable 'self'.
	 */
	static final @NonNull String SELF_NAME = "self"; //$NON-NLS-1$

	/**
	 * The name of the DataType value pseudo-property.
	 * @since 1.3
	 */
	static final @NonNull String DATA_TYPE_VALUE_NAME = "value";

	/**
	 * Original xmi:id approach using AS2XMIID to generate long unique hierarchical moniker-based xmi:ids.
	 * @since 1.4
	 */
	static final int XMIIDS_USING_MONIKERS = 0;			// No longer used/supported.

	/**
	 * New xmi:id approach using AS2ID and LUSSIDS to generate nominally 5-letter xmi:ids based on unique-ish hierarchical hashcodes.
	 * @since 1.4
	 */
	static final int XMIIDS_USING_LUSSIDS = 1;

	/**
	 * Current xmi:id approach.
	 * @since 1.4
	 */
	static final int XMIIDS_CURRENT = XMIIDS_USING_LUSSIDS;

	/**
	 * The delegate URI for Ecore annotations using the Pivot evaluator.
	 */
	static final @NonNull String OCL_DELEGATE_URI_PIVOT = OCLConstants.OCL_DELEGATE_URI_PIVOT;

	/**
	 * The variant delegate URI for Ecore annotations using the Pivot debugger.
	 */
	static final @NonNull String OCL_DELEGATE_URI_DEBUG = OCLConstants.OCL_DELEGATE_URI_DEBUG;

	/**
	 * The delegate URI for dynamically synthesised Ecore annotations to support Complete OCL documents using the Pivot evaluator.
	 *
	 * @since 7.0
	 */
	static final @NonNull String OCL_DELEGATE_URI_PIVOT_DYNAMIC = OCLConstants.OCL_DELEGATE_URI_PIVOT + "/Dynamic";

	/**
	 * The dummy text for a OCL_DELEGATE_URI_PIVOT_COMPLETE_OCL EAnnotation detail indicating that the true body is
	 * provided by a complementing AS Class.
	 *
	 * @since 7.0
	 */
	static final String DUMMY_COMPLETE_OCL_BODY = "$$complete-ocl$$";
	/**
	 * @since 7.0
	 */
	static final @NonNull List<@NonNull Constraint> EMPTY_CONSTRAINT_LIST = Collections.<@NonNull Constraint>emptyList();
	/**
	 * @since 7.0
	 */
	static final @NonNull List<@NonNull Element> EMPTY_ELEMENT_LIST = Collections.<@NonNull Element>emptyList();
	/**
	 * @since 7.0
	 */
	static final @NonNull List<@NonNull Operation> EMPTY_OPERATION_LIST = Collections.<@NonNull Operation>emptyList();
	/**
	 * @since 7.0
	 */
	static final @NonNull List<@NonNull Property> EMPTY_PROPERTY_LIST = Collections.<@NonNull Property>emptyList();
	/**
	 * @since 7.0
	 */
	static final @NonNull List<@NonNull State> EMPTY_STATE_LIST = Collections.<@NonNull State>emptyList();
	/**
	 * @since 7.0
	 */
	static final @NonNull List<@NonNull TemplateParameter> EMPTY_TEMPLATE_PARAMETER_LIST = Collections.emptyList();
	/**
	 * @since 7.0
	 */
	static final @NonNull List<@NonNull Type> EMPTY_TYPE_LIST = Collections.<@NonNull Type>emptyList();

	/**
	 * @since 7.0
	 */
	static final @NonNull String UML2_ISSUE113_WORKAROUND_URI1 = "http://www.eclipse.org/uml2/5.0.0/UML/Profile/Standard";	// StandardPackage.eNS_URI
	/**
	 * @since 7.0
	 */
	static final @NonNull String UML2_ISSUE113_WORKAROUND_WRONG1 = "Standard";
	/**
	 * @since 7.0
	 */
	static final @NonNull String UML2_ISSUE113_WORKAROUND_RIGHT1 = "StandardProfile";

	/**
	 * @since 7.0
	 */
	static final @NonNull String UML2_ISSUE113_WORKAROUND_URI2 = "http://www.eclipse.org/uml2/5.0.0/Types";					// TypesPackage.eNS_URI
	/**
	 * @since 7.0
	 */
	static final @NonNull String UML2_ISSUE113_WORKAROUND_WRONG2 = "Types";
	/**
	 * @since 7.0
	 */
	static final @NonNull String UML2_ISSUE113_WORKAROUND_RIGHT2 = "PrimitiveTypes";
}

