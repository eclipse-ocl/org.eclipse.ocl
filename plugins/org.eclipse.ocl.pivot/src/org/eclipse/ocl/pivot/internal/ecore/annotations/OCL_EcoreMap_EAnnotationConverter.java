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

import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.ETypedElement;
import org.eclipse.emf.ecore.xmi.XMIException;
import org.eclipse.jdt.annotation.NonNull;
import org.eclipse.ocl.pivot.Annotation;
import org.eclipse.ocl.pivot.NamedElement;
import org.eclipse.ocl.pivot.Type;
import org.eclipse.ocl.pivot.internal.ecore.as2es.AS2Ecore;
import org.eclipse.ocl.pivot.internal.ecore.es2as.ExternalEcore2AS;
import org.eclipse.ocl.pivot.utilities.PivotConstants;

/**
 * The OCL_EcoreMap_EAnnotationConverter suppresses the redundant mapping of the http://www.eclipse.org/OCL/EcoreMap
 * AS reference since in Ecore it would duplicate the parent ETypedElement eType.
 *
 * @since 7.0
 */
public class OCL_EcoreMap_EAnnotationConverter extends AbstractEAnnotationConverter
{
	private static final @NonNull OCL_EcoreMap_EAnnotationConverter INSTANCE = new OCL_EcoreMap_EAnnotationConverter();

	public static @NonNull OCL_EcoreMap_EAnnotationConverter getInstance() {
		return INSTANCE;
	}

	private OCL_EcoreMap_EAnnotationConverter() {
		super(PivotConstants.ECORE_MAP_ANNOTATION_SOURCE);
	}

	@Override
	protected void convertAnnotationReferences(@NonNull AS2Ecore context, @NonNull Annotation pivotAnnotation, @NonNull EAnnotation eAnnotation) {
		return;			// Suppress the AS reference in Ecore.
	}

	@Override
	public boolean convertEAnnotationDetails(@NonNull EAnnotation eAnnotation, @NonNull NamedElement asElement) throws XMIException {
		return true;		// No details but need post-create switch
	}

	@Override
	public void convertReferences(@NonNull ExternalEcore2AS ecore2as, @NonNull Annotation asAnnotation, @NonNull EAnnotation eAnnotation) {
		ETypedElement eTypedElement = (ETypedElement) eAnnotation.eContainer();
		EClassifier eType = eTypedElement.getEType();
		Type asType = ecore2as.getCreated(Type.class, eType);
		asAnnotation.getReferences().add(asType);
	}

//	@Override
//	public @Nullable Annotation createAnnotation(@NonNull AbstractExternal2AS converter, @NonNull EAnnotation eAnnotation) {
//		return null;
//	}

	@Override
	public boolean usesReferences(@NonNull EAnnotation eAnnotation) {
		return true;				// Need to synthesize an Annotation references to the entry type.
	}
}