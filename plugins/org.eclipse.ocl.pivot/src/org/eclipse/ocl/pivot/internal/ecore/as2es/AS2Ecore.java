/*******************************************************************************
 * Copyright (c) 2010, 2026 Willink Transformations and others.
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
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;

import org.apache.log4j.Logger;
import org.eclipse.emf.common.util.ECollections;
import org.eclipse.emf.common.util.EList;
import org.eclipse.emf.common.util.TreeIterator;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EGenericType;
import org.eclipse.emf.ecore.EModelElement;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EOperation;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EParameter;
import org.eclipse.emf.ecore.ETypeParameter;
import org.eclipse.emf.ecore.ETypedElement;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.Resource.Diagnostic;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.xmi.XMIException;
import org.eclipse.emf.ecore.xmi.XMLResource;
import org.eclipse.jdt.annotation.NonNull;
import org.eclipse.jdt.annotation.Nullable;
import org.eclipse.ocl.common.OCLConstants;
import org.eclipse.ocl.pivot.Annotation;
import org.eclipse.ocl.pivot.CollectionType;
import org.eclipse.ocl.pivot.Comment;
import org.eclipse.ocl.pivot.Constraint;
import org.eclipse.ocl.pivot.Detail;
import org.eclipse.ocl.pivot.Element;
import org.eclipse.ocl.pivot.LanguageExpression;
import org.eclipse.ocl.pivot.Model;
import org.eclipse.ocl.pivot.PivotPackage;
import org.eclipse.ocl.pivot.Type;
import org.eclipse.ocl.pivot.internal.delegate.DelegateInstaller;
import org.eclipse.ocl.pivot.internal.ecore.annotations.EMF_GenModel_EAnnotationConverter;
import org.eclipse.ocl.pivot.internal.resource.StandaloneProjectMap;
import org.eclipse.ocl.pivot.internal.utilities.AbstractConversion;
import org.eclipse.ocl.pivot.internal.utilities.External2AS;
import org.eclipse.ocl.pivot.internal.utilities.PivotConstantsInternal;
import org.eclipse.ocl.pivot.internal.utilities.PivotObjectImpl;
import org.eclipse.ocl.pivot.options.OCLinEcoreOptions;
import org.eclipse.ocl.pivot.resource.ProjectManager;
import org.eclipse.ocl.pivot.utilities.ClassUtil;
import org.eclipse.ocl.pivot.utilities.EnvironmentFactory;
import org.eclipse.ocl.pivot.utilities.NameUtil;
import org.eclipse.ocl.pivot.utilities.PivotConstants;
import org.eclipse.ocl.pivot.utilities.PivotUtil;
import org.eclipse.ocl.pivot.utilities.XMIUtil;

public class AS2Ecore extends AbstractConversion
{
	/**
	 * An InverseConversion is installed as an Ecore2AS converter following an AS2Ecore conversion so
	 * that requests for Ecore2AS conversions are satisfied by inverting the AS2Ecore rather than by
	 * performing an additional conflicting Ecore2AS conversion.
	 *
	 * @since 1.4
	 */
	public class InverseConversion extends AbstractConversion implements External2AS
	{
		/**
		 * Lazily computed mapping of synthesized ES eModelElements and eGenericTypes from their originating AS elements.
		 */
		private @Nullable Map<@NonNull EObject, @NonNull Element> inverseCreateMap = null;

		/**
		 * @since 7.0
		 */
		protected InverseConversion() {
			super(AS2Ecore.this.environmentFactory);
		}

		@Override
		public void dispose() {}

		@Override
		public @NonNull Model getASModel() {
			return AS2Ecore.this.asModel;			// XXX if proxy reconvert
		}

		@Override
		public <T extends Element> @Nullable T getCreated(@NonNull Class<T> requiredClass, @NonNull EObject eObject) {
			Element asElement = getCreatedMap().get(eObject);
			// System.out.println("getCreated(inverse) " + NameUtil.debugSimpleName(eObject) + " => " + NameUtil.debugSimpleName(asElement) + " " + eObject);
			if (asElement == null) {
				XMLResource ecoreResource2 = getEcoreResource();
				assert eObject.eResource().getURI() == ecoreResource2.getURI() : "Wrong Ecore Resource URI " + eObject.eResource().getURI() + " for " + ecoreResource2.getURI();		// XXX
				assert eObject.eResource() == ecoreResource2 : "Wrong Ecore Resource " + eObject.eResource().getURI() + " for " + ecoreResource2.getURI();
				return null;
			}
			if (!requiredClass.isAssignableFrom(asElement.getClass())) {
				logger.error("AS " + asElement.getClass().getName() + "' element is not a '" + requiredClass.getName() + "'"); //$NON-NLS-1$
				return null;
			}
			@SuppressWarnings("unchecked")
			T castElement = (T) asElement;
			return castElement;
		}

		@Override
		public @NonNull Map<@NonNull EObject, @NonNull Element> getCreatedMap() {
			Map<@NonNull EObject, @NonNull Element> inverseCreateMap2 = inverseCreateMap;
			if (inverseCreateMap2 == null) {
				inverseCreateMap = inverseCreateMap2 = new HashMap<>();
				for (@NonNull Element asElement : createMap.keySet()) {
					EObject eObject = createMap.get(asElement);
					assert eObject != null;
					inverseCreateMap2.put(eObject, asElement);
				}
			}
			return inverseCreateMap2;
		}

		@Override
		public @NonNull Resource getResource() {
			Resource ecoreResource = AS2Ecore.this.ecoreResource;
			assert ecoreResource != null;
			return ecoreResource;
		}

		@Override
		public @NonNull URI getURI() {
			return ClassUtil.requireNonNull(getEcoreResource().getURI());
		}

		public void putCreated(@NonNull EModelElement eObject, @NonNull Element pivotElement) {
			Map<@NonNull EObject, @NonNull Element> inverseCreateMap2 = inverseCreateMap;
			if (inverseCreateMap2 != null) {
				Element oldPivot = inverseCreateMap2.put(eObject, pivotElement);
				if ((oldPivot != null) && (oldPivot != pivotElement)) {		// Inverse may have duplicates
					inverseCreateMap2.put(oldPivot, environmentFactory.getStandardLibrary().getOclInvalidType());
				}
			}
		}

		@Override
		public void setEcoreURI(@NonNull URI uri) {
			assert uri.toString().equals(getASModel().getExternalURI());
		}
	}

	/**
	 * SyntheticEClassComparator leaves the AS-declared EClassifiers in order, but sorts the additional synthetic EClassifiers.
	 */
	private static class SyntheticEClassComparator implements Comparator<@NonNull EClassifier>
	{
		private final @NonNull Map<@NonNull EClassifier, @NonNull Integer> eClassifier2index = new HashMap<>();

		public SyntheticEClassComparator(@NonNull Iterable<@NonNull EClassifier> eClassifiers) {
			int index = 0;
			for (@NonNull EClassifier eClassifier : eClassifiers) {
				if (eClassifier.getEAnnotation(PivotConstants.LAMBDA_ECLASS_ANNOTATION_SOURCE) == null) {
					eClassifier2index.put(eClassifier, index);
				}
				index++;
			}
		}

		@Override
		public int compare(@NonNull EClassifier o1, @NonNull EClassifier o2) {
			Integer i1 = eClassifier2index.get(o1);
			Integer i2 = eClassifier2index.get(o2);
			if (i1 != null) {
				if (i2 != null) {
					return i1.intValue() - i2.intValue();
				}
				else {
					return -1;
				}
			}
			else {
				if (i2 != null) {
					return +1;
				}
				else {
					String n1 = o1.getName();
					String n2 = o2.getName();
					return n1.compareTo(n2);
				}
			}
		}
	}


	public static final Logger logger = Logger.getLogger(AS2Ecore.class);

	/**
	 * True to add comments to the invariant context and diagnostics parameters.
	 */
	public static final @NonNull String OPTION_ADD_INVARIANT_COMMENTS = "addInvariantComments";

	/**
	 * True to apply result = () wrapper to invariant body.
	 */
	public static final @NonNull String OPTION_BOOLEAN_INVARIANTS = DelegateInstaller.OPTION_BOOLEAN_INVARIANTS;

	/**
	 * True to apply a prefix to invariant names.
	 */
	public static final @NonNull String OPTION_INVARIANT_PREFIX = "invariantPrefix";

	/**
	 * True to suppress the UML2Ecore duplicates EAnnotation. This is an experimental internal option used during
	 * the auto-generation of Pivot.ecore..
	 */
	public static final @NonNull String OPTION_SUPPRESS_DUPLICATES = "suppressDuplicates";

	/**
	 * True to use XMIUtil.StructuralENamedElementIdCreator to assign xmi:ids.
	 *
	 * @since 1.3
	 */
	public static final @NonNull String OPTION_GENERATE_STRUCTURAL_XMI_IDS = "generateStructuralXmiIds";

	public static void copyAnnotationComments(@NonNull EAnnotation eModelElement, @NonNull Constraint pivotConstraint) {
		String key = DelegateInstaller.getAnnotationKey(pivotConstraint);
		EAnnotation commentAnnotation = eModelElement.getEAnnotation(PivotConstantsInternal.DOCUMENTATION_ANNOTATION_SOURCE);
		List<Comment> newComments = pivotConstraint.getOwnedComments();
		int iMax = newComments.size();
		if (iMax > 0) {
			if (commentAnnotation == null) {
				commentAnnotation = EcoreFactory.eINSTANCE.createEAnnotation();
				commentAnnotation.setSource(PivotConstantsInternal.DOCUMENTATION_ANNOTATION_SOURCE);
				eModelElement.getEAnnotations().add(commentAnnotation);
			}
			StringBuilder s = new StringBuilder();
			for (int iComment = 0; iComment < iMax; iComment++) {
				if (iComment > 0) {
					s.append("\n");
				}
				s.append(newComments.get(iComment).getBody());
			}
			commentAnnotation.getDetails().put(key, s.toString());
		}
		else if (commentAnnotation != null) {
			commentAnnotation.getDetails().removeKey(key);
		}
	}

	/**
	 * Create/add/remove a http://www.eclipse.org/emf/2002/GenModel::documentation detail to eModelElement
	 * to correspond to the splice of all pivotElement's Comment bodies and http://www.eclipse.org/emf/2002/GenModel
	 * Annotation documentation details.
	 *
	 * @since 1.3
	 */
	public static void copyCommentsAndDocumentation(@NonNull EModelElement eModelElement, @NonNull Element pivotElement) {
		EMF_GenModel_EAnnotationConverter.getInstance().convertAnnotations(pivotElement, eModelElement);
	}

	public static @NonNull EOperation createConstraintEOperation(@NonNull Constraint pivotConstraint, @NonNull String operationName, @Nullable Map<@NonNull String, @Nullable Object> options) {
		if (options == null) {
			options = new HashMap<>();
		}
		boolean addInvariantComments = AS2Ecore.isAddInvariantComments(options);
		EOperation eOperation = EcoreFactory.eINSTANCE.createEOperation();
		eOperation.setName(operationName);
		eOperation.setEType(EcorePackage.Literals.EBOOLEAN);
		String originalName = PivotUtil.getName(pivotConstraint);
		if (!operationName.equals(originalName)) {
			NameUtil.setOriginalName(eOperation, originalName);
		}
		{
			EParameter firstParameter = EcoreFactory.eINSTANCE.createEParameter();
			firstParameter.setName("diagnostics");
			firstParameter.setEType(EcorePackage.Literals.EDIAGNOSTIC_CHAIN);
			eOperation.getEParameters().add(firstParameter);
			if (addInvariantComments) {
				EAnnotation eAnnotation = EcoreFactory.eINSTANCE.createEAnnotation();
				eAnnotation.setSource(PivotConstantsInternal.DOCUMENTATION_ANNOTATION_SOURCE);
				eAnnotation.getDetails().put("documentation", "The chain of diagnostics to which problems are to be appended.");
				firstParameter.getEAnnotations().add(eAnnotation);
			}
		}
		{
			EParameter secondParameter = EcoreFactory.eINSTANCE.createEParameter();
			secondParameter.setName("context");
			EGenericType eGenericType = EcoreFactory.eINSTANCE.createEGenericType();
			eGenericType.setEClassifier(EcorePackage.Literals.EMAP);
			EGenericType firstTypeArgument = EcoreFactory.eINSTANCE.createEGenericType();
			firstTypeArgument.setEClassifier(EcorePackage.Literals.EJAVA_OBJECT);
			eGenericType.getETypeArguments().add(firstTypeArgument);
			EGenericType secondTypeArgument = EcoreFactory.eINSTANCE.createEGenericType();
			secondTypeArgument.setEClassifier(EcorePackage.Literals.EJAVA_OBJECT);
			eGenericType.getETypeArguments().add(secondTypeArgument);
			secondParameter.setEGenericType(eGenericType);
			eOperation.getEParameters().add(secondParameter);
			if (addInvariantComments) {
				EAnnotation eAnnotation = EcoreFactory.eINSTANCE.createEAnnotation();
				eAnnotation.setSource(PivotConstantsInternal.DOCUMENTATION_ANNOTATION_SOURCE);
				eAnnotation.getDetails().put("documentation", "The cache of context-specific information.");
				secondParameter.getEAnnotations().add(eAnnotation);
			}
		}
		LanguageExpression specification = pivotConstraint.getOwnedSpecification();
		if (specification != null) {
			String body = specification.getBody();
			if (body != null) {
				EAnnotation eAnnotation = EcoreFactory.eINSTANCE.createEAnnotation();
				eAnnotation.setSource(getExportDelegateURI(options));
				if (DelegateInstaller.isBooleanInvariants(options)) {
					body = "result = (" + body + ")";
				}
				eAnnotation.getDetails().put(PivotConstants.BODY_DETAIL, body);
				eOperation.getEAnnotations().add(eAnnotation);
			}
		}
		copyCommentsAndDocumentation(eOperation, pivotConstraint);
		return eOperation;
	}

	/**
	 * @since 7.0
	 */
	public static @NonNull XMLResource createResource(@NonNull EnvironmentFactory environmentFactory, @NonNull Resource asResource, @NonNull URI ecoreURI, @Nullable Map<@NonNull String, @Nullable Object> options) {
		AS2Ecore converter = new AS2Ecore(environmentFactory, asResource, ecoreURI, options);
		return converter.getEcoreResource();
	}

	public static @NonNull Boolean getBoolean(@Nullable Map<@NonNull String, @Nullable Object> options, @NonNull String key) {
		if (options == null) {
			return false;
		}
		Object value = options.get(key);
		if (value instanceof Boolean) {
			return (Boolean) value;
		}
		if (value != null) {
			logger.error("Non-Boolean '" + key + "' for '" + value + "'");
		}
		return false;
	}

	/**
	 * Return the normalization of eType from EGenericType or EClassifier to EGenericType.
	 *
	 * @since 7.0
	 */
	public static @Nullable EGenericType getEGenericType(@Nullable EObject eType) {
		if (eType == null) {
			return null;
		}
		else if (eType instanceof EGenericType) {
			return (EGenericType)eType;
		}
		else if (eType instanceof EClassifier) {
			EGenericType eGenericType = EcoreFactory.eINSTANCE.createEGenericType();
			eGenericType.setEClassifier((EClassifier)eType);
			return eGenericType;
		}
		else if (eType instanceof ETypeParameter) {
			EGenericType eGenericType = EcoreFactory.eINSTANCE.createEGenericType();
			eGenericType.setETypeParameter((ETypeParameter)eType);
			return eGenericType;
		}
		else {
			throw new UnsupportedOperationException("EClassifier or EGenericType required");
		}
	}

	public static @Nullable String getExportDelegateURI(@Nullable Map<@NonNull String, @Nullable Object> options) {
		String exportDelegateURI = options != null ? (String)options.get(OCLConstants.OCL_DELEGATE_URI) : null;
		return exportDelegateURI != null ? exportDelegateURI : OCLinEcoreOptions.EXPORT_DELEGATION_URI.getPreferredValue();
	}

	public static @Nullable String getInvariantPrefix(@Nullable Map<@NonNull String, @Nullable Object> options) {
		Object invariantPrefix = options != null ? options.get(OPTION_INVARIANT_PREFIX) : null;
		return invariantPrefix != null ? invariantPrefix.toString() : null;
	}

	public static @Nullable String getString(@Nullable Map<@NonNull String, @Nullable Object> options, @NonNull String key) {
		if (options == null) {
			return null;
		}
		Object value = options.get(key);
		if (value instanceof String) {
			return (String) value;
		}
		if (value != null) {
			logger.error("Non-String '" + key + "' for '" + value + "'");
		}
		return null;
	}

	public static boolean isAddInvariantComments(@NonNull Map<@NonNull String, @Nullable Object> options) {
		return Boolean.valueOf(String.valueOf(options.get(OPTION_ADD_INVARIANT_COMMENTS)));
	}

	public static boolean isBooleanInvariants(@NonNull Map<@NonNull String, @Nullable Object> options) {
		return Boolean.valueOf(String.valueOf(options.get(OPTION_BOOLEAN_INVARIANTS)));
	}

	/**
	 * Assign eType appropriately wrapped to be the EGenericTYpe/EClassifier of ETYpedElement.
	 *
	 * @since 7.0
	 */
	public static void setEType(@NonNull ETypedElement eTypedElement, @Nullable EObject eType) {
		if (eType == null) {
			eTypedElement.setEType(null);
		}
		else if (eType instanceof EGenericType) {
			eTypedElement.setEGenericType((EGenericType)eType);		// XXX ?? unwrap redundant EGenericType
		}
		else if (eType instanceof EClassifier) {
			eTypedElement.setEType((EClassifier)eType);
		}
		else if (eType instanceof ETypeParameter) {
			eTypedElement.setEGenericType(getEGenericType(eType));
		}
		else {
			throw new UnsupportedOperationException("EClassifier or EGenericType required");
		}
	}

	protected final @NonNull URI ecoreURI;
	protected final @NonNull Map<@NonNull String, @Nullable Object> options;
	protected final @NonNull DelegateInstaller delegateInstaller;
	protected final @NonNull AS2EcoreDeclarationVisitor pass1;
	protected final @NonNull AS2EcoreReferenceVisitor pass2;
	protected final @Nullable String primitiveTypesUriPrefix;

	/**
	 * @since 7.0
	 */
	protected final @NonNull InverseConversion ecore2as;

	/**
	 * @since 7.0
	 */
	protected final @NonNull Model asModel;

	/**
	 * @since 7.0
	 */
	protected final @NonNull XMLResource ecoreResource;

	/**
	 * Mapping of pivot elements to the resulting E elements.
	 */
	private final @NonNull Map<@NonNull Element, @NonNull EObject> createMap = new HashMap<>();

	/**
	 * Mapping of all E elements created during pass 1 that require further work
	 * with respect to the corresponding CS element in pass 2.
	 */
	private final @NonNull Set<@NonNull Element> deferMap = new HashSet<>();

	private @Nullable List<Resource.@NonNull Diagnostic> errors = null;

	private @Nullable Map<@NonNull EGenericType, @NonNull EAnnotation> eGenericType2eAnnotation = null;

	/**
	 * @since 7.0
	 */
	public AS2Ecore(@NonNull EnvironmentFactory environmentFactory, @NonNull Resource asResource, @NonNull URI ecoreURI, @Nullable Map<@NonNull String, @Nullable Object> options) {
		super(environmentFactory);
		this.asModel = PivotUtil.getModel(asResource);
		this.ecoreURI = ecoreURI;
		this.options = options != null ? options : new HashMap<>();
		this.delegateInstaller = new DelegateInstaller(environmentFactory, options);
		this.pass1 = new AS2EcoreDeclarationVisitor(this);
		this.pass2 = new AS2EcoreReferenceVisitor(this);
		this.primitiveTypesUriPrefix = getString(options, PivotConstants.PRIMITIVE_TYPES_URI_PREFIX);
		this.ecore2as = new InverseConversion();
		ResourceSet resourceSet = environmentFactory.getResourceSet();
		setGenerationInProgress(asResource, true);
		try {
			@SuppressWarnings("null") XMLResource resource = (@NonNull XMLResource)resourceSet.createResource(ecoreURI);
			this.ecoreResource = resource;
			Object results = pass1.safeVisit(asModel);
			if (results instanceof List<?>) {
				@SuppressWarnings("unchecked") List<@NonNull EObject> results2 = (List<@NonNull EObject>)results;
				addContents(results2);
			}
			for (@NonNull Element eKey : deferMap) {
				pass2.safeVisit(eKey);
			}
			if (eGenericType2eAnnotation != null) {
				for (Entry<@NonNull EGenericType, @NonNull EAnnotation> entry : eGenericType2eAnnotation.entrySet()) {
					EGenericType eGenericType = entry.getKey();
					EAnnotation eAnnotation = entry.getValue();
					EObject eContainer = eGenericType;
					while ((eContainer = eContainer.eContainer()) instanceof EGenericType) {}
					EModelElement eModelElement = (EModelElement)eContainer;
					eModelElement.getEAnnotations().add(eAnnotation);
				}
			}
			for (@NonNull Element pivotElement : createMap.keySet()) {
				EObject eObject = createMap.get(pivotElement);
				PivotObjectImpl pivotObjectImpl = (PivotObjectImpl)pivotElement;
				if (pivotObjectImpl.getESObject() == null) {				// Bug 510729 avoid trashing OCLstdlib
					pivotObjectImpl.setESObject(eObject);
				}
			}
			for (TreeIterator<EObject> it = ecoreResource.getAllContents(); it.hasNext(); ) {
				EObject eObject = it.next();
				if (eObject instanceof EPackage) {
					EList<EClassifier> eClassifiers = ((EPackage)eObject).getEClassifiers();
					ECollections.sort(eClassifiers, new SyntheticEClassComparator(eClassifiers));
					it.prune();
				}
			}
			if (asModel.getExternalURI() == null) {
				asModel.setExternalURI(String.valueOf(ecoreResource.getURI()));
			}
			if (Boolean.valueOf(String.valueOf(this.options.get(OPTION_GENERATE_STRUCTURAL_XMI_IDS)))) {
				XMIUtil.assignIds(ecoreResource, new XMIUtil.StructuralENamedElementIdCreator(), null);
			}
			environmentFactory.addExternal2AS(this.ecore2as);
		}
		finally {
			setGenerationInProgress(asResource, false);
		}
	}

	/**
	 * Add the newContents to the ecoreResource.
	 * (This provides an override opportunity for JUnit tests to PivotTestCase.bowdlerize the Ecore Resource to avoid a duplicate nsURI.)
	 *
	 * @since 7.0
	 */
	protected void addContents(@NonNull List<@NonNull EObject> newContents) {
		//			contents.clear();						// FIXME workaround for BUG 465326
		List<@NonNull EObject> contents = ecoreResource.getContents();
		contents.addAll(newContents);
	}

	public void defer(@NonNull Element pivotElement) {
		deferMap.add(pivotElement);
	}

	protected void error(@NonNull String message) {
		List<@NonNull Diagnostic> errors2 = errors;
		if (errors2 == null) {
			errors = errors2 = new ArrayList<>();
		}
		errors2.add(new XMIException(message));
	}

	/**
	 * @since 7.0
	 */
	public @NonNull Model getASModel() {
		return asModel;
	}

	/**
	 * @since 7.0
	 */
	public <T extends EObject> @Nullable T getCreated(@NonNull Class<T> requiredClass, @NonNull Element pivotElement) {
		return getCreated(requiredClass, pivotElement, false);
	}

	/**
	 * @since 7.0
	 */
	public <T extends EObject> @Nullable T getCreated(@NonNull Class<T> requiredClass, @NonNull Element pivotElement, boolean fallBackOnESObject) {
		EObject eObject = createMap.get(pivotElement);
		// System.out.println("Get " + NameUtil.debugSimpleName(pivotElement) + " " + pivotElement);
		if (eObject == null) {
			Element primaryElement = completeModel.getPrimaryElement(pivotElement);
			if (pivotElement != primaryElement) {
				eObject = createMap.get(primaryElement);
			}
			if ((eObject == null) && fallBackOnESObject && (primaryElement instanceof PivotObjectImpl)) {
				eObject = ((PivotObjectImpl)primaryElement).getESObject();
			}
		}
		if (eObject == null) {
			return null;
		}
		if (!requiredClass.isAssignableFrom(eObject.getClass())) {
			logger.error("Ecore " + eObject.getClass().getName() + "' element is not a '" + requiredClass.getName() + "'"); //$NON-NLS-1$
			return null;
		}
		@SuppressWarnings("unchecked")
		T castElement = (T) eObject;
		return castElement;
	}

	/**
	 * @since 7.0
	 */
	public boolean getDefaultIsNullFree(@NonNull Element pivotTypedElement) {
		for (EObject eContainer = pivotTypedElement; (eContainer = eContainer.eContainer()) instanceof Element; ) {
			List<@NonNull Element> asAnnotations = ((Element) eContainer).basicGetOwnedAnnotations();
			if (asAnnotations != null) {
				for (@NonNull Element asElement : asAnnotations) {
					if (asElement instanceof Annotation) {
						Annotation asAnnotation = (Annotation)asElement;
						if (PivotConstants.COLLECTION_ANNOTATION_SOURCE.equals(asAnnotation.getName())) {
							for (@NonNull Detail asDetail : PivotUtil.getOwnedDetails(asAnnotation)) {
								if (PivotConstants.AGGREGATE_NON_NULL.equals(asDetail.getName())) {
									List<String> values = asDetail.getValues();
									if (values.size() == 1) {
										String value = values.get(0);
										if (value != null) {
											return Boolean.valueOf(value);
										}
									}
								}
							}
						}
					}
				}
			}
		}
		return PivotConstants.DEFAULT_IS_NULL_FREE;
	}

	public @NonNull DelegateInstaller getDelegateInstaller() {
		return delegateInstaller;
	}

	/**
	 * @since 7.0
	 */
	public @NonNull XMLResource getEcoreResource() {
		return ecoreResource;
	}

	public final @NonNull URI getEcoreURI() {
		return ecoreURI;
	}

	public @NonNull Map<@NonNull String, @Nullable Object> getOptions() {
		return options;
	}

	public String getPrimitiveTypesUriPrefix() {
		return primitiveTypesUriPrefix;
	}

	/**
	 * Return the non-Null CollectionType if asType can use Ecore multiplicities to express the (outer) collection.
	 */
	public @Nullable CollectionType isEcoreCollection(@Nullable Type asType) {
		if (!(asType instanceof CollectionType)) {
			return null;
		}
		if (((CollectionType)asType).getGeneric() == standardLibrary.getCollectionType()) {
			return null;		// Collection(T) cannot be distinguished from concrete Ecore collections
		}
		return (CollectionType)asType;
	}

	/**
	 * @since 7.0
	 */
	public @NonNull EAnnotation getEAnnotation(@NonNull EGenericType eGenericType) {
		Map<@NonNull EGenericType, @NonNull EAnnotation> eGenericType2eAnnotation2 = eGenericType2eAnnotation;
		if (eGenericType2eAnnotation2 == null) {
			eGenericType2eAnnotation2 = eGenericType2eAnnotation = new HashMap<>();
		}
		EAnnotation eAnnotation = eGenericType2eAnnotation2.get(eGenericType);
		if (eAnnotation == null) {
			eAnnotation = EcoreFactory.eINSTANCE.createEAnnotation();
			eAnnotation.setSource(PivotConstants.COLLECTION_ANNOTATION_SOURCE);
			if (!(eGenericType.eContainer() instanceof ETypedElement)) {	// Root EGenericType does not need referencing
				eAnnotation.getReferences().add(eGenericType);				//  since it might be skipped for serialization
			}
			eGenericType2eAnnotation2.put(eGenericType, eAnnotation);
		}
		return eAnnotation;
	}

	/**
	 * Return true if asPackage is a Pivot Metamodel.
	 */
	public boolean isPivot(org.eclipse.ocl.pivot.@NonNull Package asPackage) {
		List<org.eclipse.ocl.pivot.Class> asTypes = asPackage.getOwnedClasses();
		if (NameUtil.getNameable(asTypes, PivotPackage.Literals.ENUMERATION_LITERAL.getName()) == null) {
			return false;
		}
		if (NameUtil.getNameable(asTypes, PivotPackage.Literals.EXPRESSION_IN_OCL.getName()) == null) {
			return false;
		}
		if (NameUtil.getNameable(asTypes, PivotPackage.Literals.OPERATION_CALL_EXP.getName()) == null) {
			return false;
		}
		if (NameUtil.getNameable(asTypes, PivotPackage.Literals.TEMPLATE_ARGUMENT.getName()) == null) {
			return false;
		}
		return true;
	}

	public boolean isSuppressDuplicates() {
		return Boolean.valueOf(String.valueOf(options.get(OPTION_SUPPRESS_DUPLICATES)));
	}

	public void putCreated(@NonNull Element pivotElement, @NonNull EModelElement eModelElement) {
		Element primaryElement = completeModel.getPrimaryElement(pivotElement);
		// System.out.println("Put1 " + NameUtil.debugSimpleName(pivotElement) + " " + NameUtil.debugSimpleName(eModelElement));
		EObject oldEObject = createMap.put(pivotElement, eModelElement);
		assert oldEObject == null;
		ecore2as.putCreated(eModelElement, pivotElement);
		if ((pivotElement != primaryElement) && !createMap.containsKey(primaryElement)) {
			// System.out.println("Put2 " + NameUtil.debugSimpleName(pivotElement) + " " + NameUtil.debugSimpleName(eModelElement));
			createMap.put(primaryElement, eModelElement);
			ecore2as.putCreated(eModelElement, primaryElement);
		}
	}

	protected void setGenerationInProgress(@NonNull Resource asResource, boolean isLoading) {
		for (EObject eRoot : asResource.getContents()) {
			if (eRoot instanceof Model) {
				for (org.eclipse.ocl.pivot.Package asPackage : ((Model)eRoot).getOwnedPackages()) {
					if (asPackage != null) {
						setGenerationInProgress(asPackage, isLoading);
					}
				}
			}
		}
	}

	@SuppressWarnings("deprecation")
	protected void setGenerationInProgress(org.eclipse.ocl.pivot.@NonNull Package asPackage, boolean isGenerating) {
		String nsUri = asPackage.getURI();
		if (nsUri != null) {
			ProjectManager projectManager = environmentFactory.getProjectManager();
			@NonNull URI nsURI = URI.createURI(nsUri);
			StandaloneProjectMap.IPackageDescriptor packageDescriptor = projectManager.getPackageDescriptor(nsURI);
			if (packageDescriptor != null) {
				StandaloneProjectMap.IResourceDescriptor resourceDescriptor = packageDescriptor.getResourceDescriptor();
				ResourceSet resourceSet = environmentFactory.getResourceSet();
				StandaloneProjectMap.IResourceLoadStatus resourceLoadStatus = resourceDescriptor.getResourceLoadStatus(resourceSet);
				resourceLoadStatus.setGenerationInProgress(isGenerating);
			}
		}
		for (org.eclipse.ocl.pivot.Package asNestedPackage : asPackage.getOwnedPackages()) {
			if (asNestedPackage != null) {
				setGenerationInProgress(asNestedPackage, isGenerating);
			}
		}
	}
}
