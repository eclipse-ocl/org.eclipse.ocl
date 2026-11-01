/*******************************************************************************
 * Copyright (c) 2025 Willink Transformations and others.
 * All rights reserved.   This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v2.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/epl-v20.html
 *
 * Contributors:
 *   E.D.Willink - Initial API and implementation
 *******************************************************************************/
package org.eclipse.ocl.pivot.internal.ecore.annotations;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

import org.apache.log4j.Logger;
import org.eclipse.emf.common.util.EList;
import org.eclipse.emf.common.util.EMap;
import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EModelElement;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.util.ExtendedMetaData;
import org.eclipse.emf.ecore.xmi.XMIException;
import org.eclipse.jdt.annotation.NonNull;
import org.eclipse.jdt.annotation.Nullable;
import org.eclipse.ocl.common.OCLConstants;
import org.eclipse.ocl.pivot.Annotation;
import org.eclipse.ocl.pivot.Constraint;
import org.eclipse.ocl.pivot.Detail;
import org.eclipse.ocl.pivot.Element;
import org.eclipse.ocl.pivot.NamedElement;
import org.eclipse.ocl.pivot.PivotFactory;
import org.eclipse.ocl.pivot.internal.ecore.as2es.AS2Ecore;
import org.eclipse.ocl.pivot.internal.ecore.as2es.AS2EcoreDeclarationVisitor;
import org.eclipse.ocl.pivot.internal.ecore.es2as.AbstractExternal2AS;
import org.eclipse.ocl.pivot.internal.ecore.es2as.External2ASDeclarationSwitch;
import org.eclipse.ocl.pivot.internal.ecore.es2as.ExternalEcore2AS;
import org.eclipse.ocl.pivot.util.DerivedConstants;
import org.eclipse.ocl.pivot.utilities.ClassUtil;
import org.eclipse.ocl.pivot.utilities.PivotUtil;
import org.eclipse.ocl.pivot.utilities.StringUtil;

/**
 * AbstractEAnnotationConverter defines the basic behaviour for EAnnotation-source-specific functionalities.
 * It also provides a global registry of known EAnnotation-source functionalities.
 *
 * @since 7.0
 */
public abstract class AbstractEAnnotationConverter implements EAnnotationConverter		// XXX add extension point support
{
	static final Logger logger = Logger.getLogger(AbstractEAnnotationConverter.class);

	private static final @NonNull Map<@Nullable String, @NonNull EAnnotationConverter> source2handler = new HashMap<>();

	/*package*/ static final String NESTED_SOURCE = "«nested»";

	/*package*/ static void addEAnnotationConverter(@Nullable String source, @NonNull EAnnotationConverter eAnnotationConverter) {
		EAnnotationConverter old = source2handler.put(source, eAnnotationConverter);
		assert (old == null) || (old == eAnnotationConverter) : "Conflicting EAnnotationConverter for '" + source + "'";
	}

	/*package*/ static EAnnotationConverter basicGetEAnnotationConverter(/*@NonNull*/ String source) {
		return source2handler.get(source);
	}

	protected @Nullable Annotation createAnnotation(@NonNull AbstractExternal2AS converter, @NonNull EAnnotation eAnnotation) {
		return PivotFactory.eINSTANCE.createAnnotation();			// XXX skip if just documentation
	}

	@Override
	public @Nullable Detail convertEDetail(@NonNull Entry<String, String> eDetail) {
		Detail asDetail = PivotFactory.eINSTANCE.createDetail();
		asDetail.setName(eDetail.getKey());
		asDetail.getValues().add(eDetail.getValue());
		return asDetail;
	}

	/*package*/ static @NonNull EAnnotationConverter getEAnnotationConverter(/*@NonNull*/ String source) {
	//	assert source != null;		-- testSerialize_Bug354336has a null (missing) source
		EAnnotationConverter eAnnotationConverter = source2handler.get(source);
		if (eAnnotationConverter == null) {
			int index = source.indexOf("#");
			if (index > 0) {
				source = source.substring(0, index);
				eAnnotationConverter = source2handler.get(source);
			}
			if (eAnnotationConverter == null) {
				eAnnotationConverter = new DefaultEAnnotationConverter(source);
				PivotUtil.errPrintln("Registering DefaultEAnnotationConverter for " + source);
				addEAnnotationConverter(source, eAnnotationConverter);
			}
		}
		return eAnnotationConverter;
	}

	public static class DefaultEAnnotationConverter extends AbstractEAnnotationConverter
	{
		public DefaultEAnnotationConverter(@Nullable String source) {
			super(source);
		}

		@Override
		public boolean convertEAnnotationDetails(@NonNull EAnnotation eAnnotation, @NonNull NamedElement asElement) {
			return true;				// normal copy
		}
	}

	/**
	 * The EAnnotation.source for which this AbstractEAnnotationConverter provides support.
	 */
	protected final @Nullable String source;		// The EAnnotation source

	protected AbstractEAnnotationConverter(@Nullable String source) {
		this.source = source;
		addEAnnotationConverter(source, this);
	}

	@Override
	public @Nullable EObject convertAnnotation(@NonNull AS2Ecore context, @NonNull Annotation pivotAnnotation) {
		EAnnotation eAnnotation = context.getCreated(EAnnotation.class, pivotAnnotation);
		if (eAnnotation == null) {
			return null;
		}
		eAnnotation.getReferences().clear();
		convertAnnotationReferences(context, pivotAnnotation, eAnnotation);
		return eAnnotation;
	}

	protected void convertAnnotationReferences(@NonNull AS2Ecore context, @NonNull Annotation pivotAnnotation, @NonNull EAnnotation eAnnotation) {
		for (Element pivotReference : pivotAnnotation.getReferences()) {
			if (pivotReference != null) {
				EObject target = context.getCreated(EObject.class, pivotReference);
				if (target == null) {
					target = pivotReference.getESObject();
				}
				if (target != null) {
					eAnnotation.getReferences().add(target);
				}
			}
		}
	}

	@Override
	public void convertDetail(@NonNull AS2EcoreDeclarationVisitor as2EcoreDeclarationVisitor, @NonNull Detail asDetail, @NonNull EAnnotation eAnnotation) {
		String value = StringUtil.splice(asDetail.getValues(), "");
		eAnnotation.getDetails().put(asDetail.getName(), value);
	}

	@Override
	public @Nullable Annotation convertEAnnotation(@NonNull External2ASDeclarationSwitch external2asDeclarationSwitch, @NonNull EAnnotation eAnnotation, @NonNull NamedElement pivotElement) {
		AbstractExternal2AS converter = external2asDeclarationSwitch.getConverter();
		Annotation asAnnotation = createAnnotation(converter, eAnnotation);
		if (asAnnotation == null) {
			return null;
		}
		try {
			if (!convertEAnnotationDetails(eAnnotation, pivotElement)) {
				return null;
			}
		} catch (XMIException e) {
			converter.error(e);
		}
		String source = eAnnotation.getSource();
		EMap<String, String> details = eAnnotation.getDetails();
		assert details != null;
		asAnnotation.setName(source);
		converter.addMapping(eAnnotation, asAnnotation);
		external2asDeclarationSwitch.copyAnnotatedElement(asAnnotation, eAnnotation);			// nested EAnnotations
		external2asDeclarationSwitch.doSwitchAll(asAnnotation.getOwnedContents(), eAnnotation.getContents(), null);
		if (details.size() > 0) {
			List<Detail> asDetails = asAnnotation.getOwnedDetails();
			for (Map.Entry<String, String> entry : details) {
				assert entry != null;
				Detail asDetail = convertEDetail(entry);
				if (asDetail != null) {
					asDetails.add(asDetail);	// FIXME refreshList
				}
			}
		}
		if (usesReferences(eAnnotation)) {
			converter.queueReference(eAnnotation);
		}
		return asAnnotation;
	}

	@Override
	public boolean convertEAnnotationDetails(@NonNull EAnnotation eAnnotation, @NonNull NamedElement asElement) throws XMIException {
		throw new UnsupportedOperationException("Unsupported " + getClass().getName() + ".convertEAnnotationDetails() for " + this);
	}

	@Override
	public void convertReferences(@NonNull ExternalEcore2AS ecore2as, @NonNull Annotation asAnnotation, @NonNull EAnnotation eAnnotation) {
		EList<EObject> eReferences = eAnnotation.getReferences();
		if (!eReferences.isEmpty()) {
			List<@NonNull Element> asReferences = ClassUtil.nullFree(asAnnotation.getReferences());
			for (EObject eReference : eReferences) {
				if ((eReference != null) && ecore2as.checkProxy(eReference)) {
					Element asReference = ecore2as.getASElement(Element.class, eReference);
					if (asReference != null) {
						asReferences.add(asReference);
					}
				}
			}
		}
	}

	protected @NonNull EAnnotation getEAnnotation(@NonNull EModelElement eModelElement) {
		EAnnotation eAnnotation = eModelElement.getEAnnotation(source);
		if (eAnnotation == null) {
			eAnnotation = EcoreFactory.eINSTANCE.createEAnnotation();
			eAnnotation.setSource(source);
			eModelElement.getEAnnotations().add(eAnnotation);
		}
		return eAnnotation;
	}

	@Override
	public final @Nullable String getSource() {
		return source;
	}

	@Override
	public @Nullable List<@NonNull Constraint> refreshEAnnotation(@NonNull EAnnotation eAnnotation, @NonNull EMap<String, String> oclAnnotationDetails,
			Map<String, Constraint> newConstraintMap) {
		throw new UnsupportedOperationException("Unsupported " + getClass().getName() + ".refreshEAnnotation() for " + this);
	}

	@Override
	public @NonNull String toString() {
		return String.valueOf(source);
	}

	@Override
	public boolean usesReferences(@NonNull EAnnotation eAnnotation) {
		return eAnnotation.getReferences().size() > 0;
	}

	static {
		EMF_Ecore_EAnnotationConverter.getInstance();
		OCL_Pivot_EAnnotationConverter pivotInstance = OCL_Pivot_EAnnotationConverter.getInstance();
		EAnnotationConverter.addEAnnotationConverter(OCLConstants.OCL_DELEGATE_URI, pivotInstance);
		EAnnotationConverter.addEAnnotationConverter(OCLConstants.OCL_DELEGATE_URI_DEBUG, pivotInstance);
		EAnnotationConverter.addEAnnotationConverter(OCLConstants.OCL_DELEGATE_URI_LPG, pivotInstance);
		EAnnotationConverter.addEAnnotationConverter(DerivedConstants.UML2_GEN_MODEL_PACKAGE_2_0_NS_URI, pivotInstance);		// XXX why handled -- historical typo ??
		EAnnotationConverter.addEAnnotationConverter(DerivedConstants.UML2_GEN_MODEL_PACKAGE_1_1_NS_URI, pivotInstance);		// XXX why handled -- historical typo ??
		OCL_Pivot_Dynamic_EAnnotationConverter.getInstance();
		EMF_GenModel_EAnnotationConverter.getInstance();
		MOF_XML_EAnnotationConverter.getInstance();
		OCL_CoEClass_EAnnotationConverter.getInstance();
		OCL_Collection_EAnnotationConverter.getInstance();
		OCL_EntryEClass_EAnnotationConverter.getInstance();
		OCL_Import_EAnnotationConverter.getInstance();
		OCL_ASLibrary_EAnnotationConverter.getInstance();
		OCL_ASMetamodel_EAnnotationConverter.getInstance();
		OCL_Pivot_Operation_EAnnotationConverter.getInstance();
		UML_EAnnotationConverter.getInstance();					// validateXXX has XXX as an originalName

		EAnnotationConverter.addDefaultEAnnotationConverter(NESTED_SOURCE);
		//
		// Declare some common EAnnotations to suppress a diagnostic from auto-copy registration.
		//
		EAnnotationConverter.addDefaultEAnnotationConverter(ExtendedMetaData.ANNOTATION_URI);
		EAnnotationConverter.addDefaultEAnnotationConverter("http://www.eclipse.org/emf/CDO");
		EAnnotationConverter.addDefaultEAnnotationConverter("http://www.w3.org/XML/1998/namespace");
	}
}
