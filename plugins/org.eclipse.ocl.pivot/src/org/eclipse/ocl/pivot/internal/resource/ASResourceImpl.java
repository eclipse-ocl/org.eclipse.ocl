/*******************************************************************************
 * Copyright (c) 2010, 2025 Willink Transformations and others.
 * All rights reserved.   This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v2.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/epl-v20.html
 *
 * Contributors:
 *   E.D.Willink - Initial API and implementation
 *******************************************************************************/
package org.eclipse.ocl.pivot.internal.resource;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;

import javax.xml.parsers.ParserConfigurationException;
import javax.xml.parsers.SAXParser;

import org.apache.log4j.Logger;
import org.eclipse.emf.common.notify.Adapter;
import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.NotificationChain;
import org.eclipse.emf.common.notify.Notifier;
import org.eclipse.emf.common.util.EList;
import org.eclipse.emf.common.util.TreeIterator;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.InternalEObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.xmi.XMIException;
import org.eclipse.emf.ecore.xmi.XMLLoad;
import org.eclipse.emf.ecore.xmi.impl.XMILoadImpl;
import org.eclipse.emf.ecore.xmi.impl.XMIResourceImpl;
import org.eclipse.jdt.annotation.NonNull;
import org.eclipse.jdt.annotation.Nullable;
import org.eclipse.ocl.pivot.Constraint;
import org.eclipse.ocl.pivot.Element;
import org.eclipse.ocl.pivot.ExpressionInOCL;
import org.eclipse.ocl.pivot.Feature;
import org.eclipse.ocl.pivot.InvalidType;
import org.eclipse.ocl.pivot.Model;
import org.eclipse.ocl.pivot.PivotPackage;
import org.eclipse.ocl.pivot.Property;
import org.eclipse.ocl.pivot.internal.ElementImpl;
import org.eclipse.ocl.pivot.internal.ModelImpl;
import org.eclipse.ocl.pivot.internal.manager.Orphanage;
import org.eclipse.ocl.pivot.messages.PivotMessages;
import org.eclipse.ocl.pivot.resource.ASResource;
import org.eclipse.ocl.pivot.util.PivotPlugin;
import org.eclipse.ocl.pivot.utilities.EnvironmentFactory;
import org.eclipse.ocl.pivot.utilities.NameUtil;
import org.eclipse.ocl.pivot.utilities.PivotConstants;
import org.eclipse.ocl.pivot.utilities.StringUtil;
import org.eclipse.ocl.pivot.utilities.ThreadLocalExecutor;
import org.eclipse.ocl.pivot.utilities.TracingAdapter;
import org.eclipse.ocl.pivot.utilities.TracingOption;
import org.eclipse.ocl.pivot.utilities.XMIUtil;
import org.xml.sax.SAXException;

/**
 * ASResourceImpl is the mandatory implementation of the ASResource interface that refines an
 * a standard EMF XMIResource to be used as a Pivot AS Resource.
 */
public class ASResourceImpl extends XMIResourceImpl implements ASResource
{
	/**
	 * If CHECK_IMMUTABILITY is set active, an ImmutabilityCheckingAdapter instance is installed for all
	 * contents of any ASREsource that is set not-saveable. Any mutation then causes an IllegalStateException.
	 *
	 * @since 1.5
	 */
	public static final TracingOption CHECK_IMMUTABILITY = new TracingOption(PivotPlugin.PLUGIN_ID, "resource/checkImmutability"); //$NON-NLS-1$

	/**
	 * If RESOLVE_PROXY is set active, the deproxification of the PivotEObjectImpl.esObject is traced.
	 *
	 * @since 7.0
	 */
	public static final TracingOption RESOLVE_PROXY = new TracingOption(PivotPlugin.PLUGIN_ID, "resource/resolve-proxy"); //$NON-NLS-1$

	/**
	 * If SET_PROXY is set active, the proxification of the PivotEObjectImpl.esObject is traced.
	 *
	 * @since 7.0
	 */
	public static final TracingOption SET_PROXY = new TracingOption(PivotPlugin.PLUGIN_ID, "resource/set-proxy"); //$NON-NLS-1$

	/**
	 * QVTd JUnit tests may set this false to load the saved XMI as text for validation that it is free of
	 * references to undeclared xmi:ids. The OCL JUnit tests do not have sufficient referential complexity to have problems.
	 * See Bug 578030.
	 *
	 * @since 1.18
	 */
	public static boolean SKIP_CHECK_BAD_REFERENCES = false;

	private static final Logger logger = Logger.getLogger(ASResourceImpl.class);

	/**
	 * An adapter implementation for tracking resource modification. This is only in use if the
	 * "resource/checkImmutability" .option is set as is the case for JUnit tests.
	 *
	 * @since 1.18
	 */
	protected class ImmutabilityCheckingAdapter implements Adapter
	{
		private @NonNull String formatMutationMessage(@NonNull Notification notification) {
			StringBuilder s = new StringBuilder();
			s.append("'");
			s.append(ASResourceImpl.this.getURI());
			s.append("' modified at a '");
			s.append(TracingAdapter.getFeatureType(notification));
			s.append("'");
			return s.toString();
		}

		@Override
		public Notifier getTarget() {
			return ASResourceImpl.this;
		}

		@Override
		public boolean isAdapterForType(Object type) {
			return type == ImmutabilityCheckingAdapter.class;
		}

		@Override
		public void notifyChanged(Notification notification) {			// FIXME All irregularities should be transient
			if (!notification.isTouch() && !ASResourceImpl.this.isUpdating && !ASResourceImpl.this.isUnloading) {
				Object notifier = notification.getNotifier();
				Object feature = notification.getFeature();
				int eventType = notification.getEventType();
				if (eventType == Notification.ADD) {
					if (notifier instanceof Resource) {
						int featureID = notification.getFeatureID(Resource.class);		// Occurs after unloading has finished
						if (featureID == RESOURCE__ERRORS) {
							return;
						}
						if (featureID == RESOURCE__WARNINGS) {
							return;
						}
						featureID = notification.getFeatureID(Resource.class);			// missing container case
					}
					else if (notifier instanceof Element) {
						if (feature == PivotPackage.Literals.ELEMENT__OWNED_EXTENSIONS) {
							return;
						}
						else if (notifier instanceof ExpressionInOCL) {						// A known safe laziness See Bug 535888#c6 and Bug 551822#c2
							if (feature == PivotPackage.Literals.EXPRESSION_IN_OCL__OWNED_PARAMETERS) {
								return;
							}
						}
						else if (notifier instanceof org.eclipse.ocl.pivot.Class) {
							if (feature == PivotPackage.Literals.CLASS__OWNED_PROPERTIES) {
								Object newValue = notification.getNewValue();
								if ((newValue instanceof Property) && ((Property)newValue).isIsImplicit()) {	// Late QVTr trace properties
									return;
								}
								return;
							}
							else if (notifier instanceof InvalidType) {						// A known safe laziness See Bug 579037#c2
								//		return;
							}
						}
					}
				}
				else if (eventType == Notification.REMOVE) {
					if (notifier instanceof Resource) {
						int featureID = notification.getFeatureID(Resource.class);		// Occurs after unloading has finished
						if (featureID == RESOURCE__ERRORS) {
							return;
						}
						if (featureID == RESOURCE__WARNINGS) {
							return;
						}
	//					if (featureID == RESOURCE__CONTENTS) {							// Happens for undesirable content mutation - typically child stealing
	//						return;
	//					}
						featureID = notification.getFeatureID(Resource.class);			// missing container case
					}
					else if (notifier instanceof org.eclipse.ocl.pivot.Class) {
						if (feature == PivotPackage.Literals.CLASS__OWNED_PROPERTIES) {
							Object oldValue = notification.getOldValue();
							if ((oldValue instanceof Property) && ((Property)oldValue).isIsImplicit()) {	// Late QVTr trace properties
								return;
							}
							return;
						}
					}
				}
				else if (eventType == Notification.SET) {
					if (notifier instanceof Resource) {
						int featureID = notification.getFeatureID(Resource.class);		// Occurs after unloading has finished
						if (featureID == RESOURCE__RESOURCE_SET) {
							return;
						}
						if (featureID == RESOURCE__IS_LOADED) {
							return;
						}
					//	if (featureID == RESOURCE__URI) {
					//		return;
					//	}
						if (featureID == RESOURCE__TIME_STAMP) {
							return;
						}
					//	Resource resource = (Resource)notifier;
					//	if (!resource.isLoaded()) {
					//		return;
					//	}
					}
					else if (notifier instanceof Feature) {
						if (feature == PivotPackage.Literals.FEATURE__IMPLEMENTATION) {	// A known safe transient See Bug 535888#c6 and Bug 551822#c2
							Object oldValue = notification.getOldValue();
							if (oldValue == null) {
								return;
							}
						}
						if ((notifier instanceof Property) && ((Property)notifier).isIsImplicit()) {	// Occurs when unloading QVTr trace properties
				//			return;
						}
					}
					else if (notifier instanceof Constraint) {
						if (feature == PivotPackage.Literals.CONSTRAINT__OWNED_SPECIFICATION) {
							return;
						}
					}
					else if (notifier instanceof ExpressionInOCL) {					// A known safe laziness See Bug 535888#c6
						if (feature == PivotPackage.Literals.EXPRESSION_IN_OCL__OWNED_BODY) {
							return;
						}
						if (feature == PivotPackage.Literals.EXPRESSION_IN_OCL__OWNED_CONTEXT) {
							return;
						}
						if (feature == PivotPackage.Literals.EXPRESSION_IN_OCL__OWNED_RESULT) {
							return;
						}
						if (feature == PivotPackage.Literals.LANGUAGE_EXPRESSION__BODY) {
							return;
						}
						if (feature == PivotPackage.Literals.LANGUAGE_EXPRESSION__OWNING_CONSTRAINT) {
							return;
						}
						if (feature == PivotPackage.Literals.TYPED_ELEMENT__IS_REQUIRED) {
							return;
						}
						if (feature == PivotPackage.Literals.TYPED_ELEMENT__TYPE) {
							return;
						}
					}
				}
				// Drop through for nearly everything including REMOVE - see Bug 541380#c6
				throw new IllegalStateException(formatMutationMessage(notification));	// testQVTcLoad_HSV2HSL_qvtias once provoked a ResourceSet.getResources().add(Resource)
			}
		}

		@Override
		public void setTarget(Notifier newTarget) {}
	}

	/**
	 * ImmutableResource provides additional API for derived ReadOnly/Immutable implementations.
	 *
	 * @since 1.5
	 */
	public static interface ImmutableResource
	{
		/**
		 * Return true if this Immutable/ReadOnly Resource is compatible with the given metamodelURI.
		 * This is typically used to allow a metamodelURI implementation to be re-used rather than cloned.
		 */
		boolean isCompatibleWith(@NonNull String metamodelURI);
	}

	/**
	 * @since 1.5
	 */
	private @Nullable ImmutabilityCheckingAdapter immutabilityCheckingAdapter = null;

	protected final @NonNull ASResourceFactory asResourceFactory;
	private @Nullable LUSSIDs lussids = null;

	/**
	 * An attempt to save an unsaveable ASResource is ignored, probably because it is immutable..
	 */
	private boolean isSaveable = true;

	/**
	 * Set true during doUnload()
	 */
	private boolean isUnloading = false;

	/**
	 * Set true/false by setUpdating(). (See Bug 579109, we can aspire to eliminating many usages of this.)
	 */
	private boolean isUpdating = false;

	/**
	 * True if this AS exists without corresponding CS/ES. Perehaps it is a built-in AS, perhaps it is a tranmsformation intermediate.
	 */
	private boolean isASonly = false;

	/**
	 * The asElement2reloadableURI map is populated during the preUnload() process to identify the proxies while an EnvironmentFactory
	 * is still available (not yet disposed). The proxies identify a CS or ES element that can be converted to reload AS ele,emts in
	 * this resource. Entries are omitted for AS elements that have no need for a CS/ES proxy. Proxies are assigned later during unloaded().
	 * (Proxies are not set directly since too-early proxies seem to disrupt the content iteration over UML models.)
	 */
	private @Nullable Map<@NonNull Element, @NonNull URI> asElement2reloadableURI = null;

	/**
	 * Creates an instance of the resource.
	 */
	public ASResourceImpl(@NonNull URI uri, @NonNull ASResourceFactory asResourceFactory) { // XXX add EnvironmentFactory
		super(uri);
		this.asResourceFactory = asResourceFactory;
		this.isLoading = true;
	//	assert PivotUtil.isASURI(uri);				// Disabled since some standalone tests use *.xml
	}

	/**
	 * @since 1.4
	 */
	@Override
	public @Nullable EObject basicGetEObjectByID(@Nullable String id) {
		return idToEObjectMap != null ? idToEObjectMap.get(id) : null;
	}

	/**
	 * @since 1.4
	 */
	@Override
	public @Nullable LUSSIDs basicGetLUSSIDs() {
		return lussids;
	}

	/**
	 * Overridden to ensure that the ResourceFactoryRegistry ExtensionToFactoryMap entries for AS file extensions
	 * have ASResourceFactory instances that are able to fall back from AS extension to CS extension using the
	 * resourceSet as the AS ResourceSet for OCL parsing.
	 * <.P
	 * As a workaround for Sirius issues wrt Bug 582958, addition of an ASResource to a ResourceSet
	 * containing a *.aird file is suppressed and an explanatory note added to the error log.
	 */
	@Override
	public NotificationChain basicSetResourceSet(ResourceSet resourceSet, NotificationChain notifications) {
		if (resourceSet != null) {
			for (Resource resource : resourceSet.getResources()) {
				if (!(resource instanceof ASResource)) {
					URI resourceURI = resource.getURI();
					if ((resourceURI != null) && "aird".equals(resourceURI.fileExtension())) {
						resourceSet.getResources().remove(this);
						String message = StringUtil.bind(PivotMessages.BadASResourceForSirius, getClass().getSimpleName(), resourceURI.toString(), uri.toString());
						logger.error(message);
						resource.getErrors().add(new XMIException(message));
						return notifications;
					}
				}
			}
		}
		NotificationChain notificationChain = super.basicSetResourceSet(resourceSet, notifications);
		if (resourceSet != null) {
			String fileExtension = getURI().fileExtension();
			if (fileExtension != null) {
				Object resourceFactory = resourceSet.getResourceFactoryRegistry().getExtensionToFactoryMap().get(fileExtension);
				if (resourceFactory == null) {
					ASResourceFactoryRegistry.INSTANCE.configureResourceFactoryRegistry(resourceSet);
				}
			}
		}
		return notificationChain;
	}

	/**
	 * @since 1.18
	 */
	protected @NonNull ImmutabilityCheckingAdapter createImmutabilityCheckingAdapter() {
		return new ImmutabilityCheckingAdapter();
	}

	/**
	 * @since 7.0
	 */
	protected @NonNull ASSaver createASSaver() {
		return new SaverStandardLibraryImpl(this);
	}

	/**
	 * @since 1.18
	 */
//	@Override
//	protected @NonNull XMIHelperImpl createXMLHelper() {
//		return new PivotXMISaveHelperImpl(this);
//	}

	/**
	 * Overloaded to revert Java 25 java.xml limits to the pre Java 25 values avoiding problems with
	 * not very 'big' XML files. Without this, 3 QVTd JUnit tests fail.
	 *
	 * See org.eclipse.equinox.internal.p2.persistence.XMLParser,
	 * https://github.com/eclipse-platform/eclipse.platform/discussions/2918,
	 * https://docs.oracle.com/en/java/javase/17/docs/api/java.xml/module-summary.html#IN_ISFPtable
	 */
	@Override
	protected XMLLoad createXMLLoad() {
	    return new XMILoadImpl(createXMLHelper())
	    {
	    	private static final int MAX_ENTITIES = 0;

			@Override
			protected SAXParser makeParser() throws ParserConfigurationException, SAXException {
				SAXParser theParser = super.makeParser();
				try {
					theParser.setProperty("jdk.xml.totalEntitySizeLimit", Integer.getInteger("jdk.xml.totalEntitySizeLimit", MAX_ENTITIES));
				} catch (SAXException se) {
					// Maybe not supported.
				}
				try {
					theParser.setProperty("jdk.xml.maxGeneralEntitySizeLimit", Integer.getInteger("jdk.xml.maxGeneralEntitySizeLimit", MAX_ENTITIES));
				} catch (SAXException se) {
					// Maybe not supported.
				}
				try {
					theParser.setProperty("jdk.xml.entityExpansionLimit", Integer.getInteger("jdk.xml.entityExpansionLimit", MAX_ENTITIES));
				} catch (SAXException se) {
					// Maybe not supported.
				}
				return theParser;
			}
	    };
	}

	/**
	 * @since 1.18
	 */
	@Override
	protected @NonNull PivotSaveImpl createXMLSave() {
		return new PivotSaveImpl(new PivotSaveImpl.PivotXMISaveHelperImpl(this, null));
	}

	/**
	 * @since 7.0
	 */
	@Override
	protected @NonNull PivotSaveImpl createXMLSave(Map<?, ?> options) {
		@SuppressWarnings("unchecked") ASSaver asSaver = (ASSaver)options.get(ASSaver.class);
		return new PivotSaveImpl(new PivotSaveImpl.PivotXMISaveHelperImpl(this, asSaver));
	}

	@Override
	protected void doUnload() {
		isUnloading = true;
		try {
			EnvironmentFactory environmentFactory = ThreadLocalExecutor.basicGetEnvironmentFactory();
			if (environmentFactory != null) {		// Reset may have set environmentFactory null before finalization/dispose/unload
				preUnload(environmentFactory);
			}
			super.doUnload();
			if (lussids != null) {
				resetLUSSIDs();
			}
		}
		finally {
			isUnloading = false;
			asElement2reloadableURI = null;
		}
	}

	@Override
	public @NonNull ASResourceFactory getASResourceFactory() {
		return asResourceFactory;
	}

	@Override
	public @NonNull Map<Object, Object> getDefaultSaveOptions() {
		Map<Object, Object> defaultSaveOptions2 = defaultSaveOptions;
		if (defaultSaveOptions2 == null) {
			defaultSaveOptions = defaultSaveOptions2 = XMIUtil.createPivotSaveOptions();
		}
		return defaultSaveOptions2;
	}

	@Override
	protected EObject getEObjectByID(String id) {
		if ((unloadingContents == null) && (idToEObjectMap == null)) { // Lazy xmi:id creation needed by generated ASResources
			AS2ID.assignIds(this, null);
		}
		if (idToEObjectMap == null) {
			return null;
		}
		EObject eObject = idToEObjectMap.get(id);
		if (eObject != null) {
			return eObject;
		}
	//	if (isLoading()) {
			return null;
	/*	}
		// FIXME Use getXmiidVersion() to select appropriate algorithm
		Map<@NonNull String, @NonNull EObject> legacyXMIId2eObject2 = legacyXMIId2eObject;
		if (legacyXMIId2eObject2 == null) {
			org.eclipse.ocl.pivot.internal.utilities.AS2XMIid as2id = new org.eclipse.ocl.pivot.internal.utilities.AS2XMIid();
			legacyXMIId2eObject = legacyXMIId2eObject2 = new HashMap<>();
			for (EObject eObject2 : new TreeIterable(this)) {
				if (eObject2 instanceof Element) {
					Element element = (Element)eObject2;
					org.eclipse.ocl.pivot.utilities.AS2XMIidVisitor idVisitor = asResourceFactory.createAS2XMIidVisitor(as2id);
					try {
						Boolean status = element.accept(idVisitor);
						if (status == Boolean.TRUE) {
							String legacyId = idVisitor.toString();
							if (legacyId != null) {
								legacyXMIId2eObject2.put(legacyId,  eObject2);;
							}
						}
					}
					catch (Throwable e) { /* No legacy policy * / }
				}
			}
		}
		EObject eObject2 = legacyXMIId2eObject2.get(id);
		return eObject2; */
	}

	/**
	 * @since 1.4
	 */
	@Override
	public @NonNull LUSSIDs getLUSSIDs(@NonNull Map<@NonNull Object, @Nullable Object> options) {
		LUSSIDs lussids2 = lussids;
		if (lussids2 == null) {
			lussids = lussids2 = asResourceFactory.createLUSSIDs(this, options);
		}
		return lussids2;
	}

	@Override
	public @NonNull Model getModel() {
		EList<@NonNull EObject> contents = getContents();
		if (contents.size() <= 0) {
			throw new IllegalStateException("No Model at root of empty '" + getURI() + "'");
		}
		EObject eObject = contents.get(0);
		if (!(eObject instanceof Model)) {
			throw new IllegalStateException("Non-Model at root of '" + getURI() + "'");
		}
		return (Model)eObject;
	}

//	Deleted by Bug 579025; LUSSIDs are not to be created prior to save
//	public String getURIFragment(EObject eObject) {
//		if ((unloadingContents == null) && (idToEObjectMap == null)) {
//			AS2ID.assignIds(this, null);
//		}
//		return super.getURIFragment(eObject);
//	}

	/**
	 * @since 1.4
	 */
	@Override
	public int getXmiidVersion() {
		for (EObject eRoot : getContents()) {
			if (eRoot instanceof Model) {
				Number xmiidVersion = ((Model)eRoot).getXmiidVersion();
				if (xmiidVersion != null) {
					return xmiidVersion.intValue();
				}
			}
		}
		return 0;
	}

	/**
	 * Read the serialized representation to confirm that all external references
	 * use an xmi:id to enhance persistence in the case of model evolution.
	 */
	private boolean isFreeOfBadReferences() throws IOException {
		InputStream inputStream = getResourceSet().getURIConverter().createInputStream(uri);
		Reader reader = new InputStreamReader(inputStream);
		StringBuilder s = new StringBuilder();
		char[] buf = new char[4096];
		for (int len; (len = reader.read(buf)) > 0; ) {
			s.append(buf, 0, len);
		}
		reader.close();
		StringBuilder sErrors = null;
		String string = s.toString();
		for (int iStart = 0; true; ) {
			int index = string.indexOf("#//@", iStart);
			if (index <= iStart) {
				break;
			}
			if (index > 0) {
				int quoteStartIndex = string.lastIndexOf('"', index);
				if (quoteStartIndex != index-1) {
					if (sErrors == null) {
						sErrors = new StringBuilder();
					}
					sErrors.append("\n\t");
					int quoteEndIndex = string.indexOf('"', index);
					sErrors.append(string.substring(quoteStartIndex+1, quoteEndIndex));
				}
			}
			iStart = index+1;
		}
		if (sErrors == null) {
			return true;
		}
		System.err.println("Missing xmi:id for references in \'" + uri + "'" + sErrors.toString());
		// PivotLUSSIDs.isExternallyReferenceable determines what gets xmi:ids
		return false;
	}

	@Override
	public boolean isASonly() {
		return isASonly;
	}

	@Override
	public boolean isOrphanage() {
		return false;
	}

	@Override
	public boolean isSaveable() {
		return isSaveable;
	}

	/**
	 * Populate asElement2reloadableURI with proxy URIs for all referencable elements.
	 * This should be invoked before unload to ensure that the full AS context is available.
	 * If invoked too late, already unloaded AS is liable to be reloaded causing confusion.
	 *
	 * @since 7.0
	 */
	public void preUnload(@NonNull EnvironmentFactory environmentFactory) {
		assert resourceSet != null: "ResourceSet required";			// XXX
//		System.out.println("preUnload " + NameUtil.debugSimpleName(this) + " : " + uri + " : " + isASonly);
		if (!isASonly && (asElement2reloadableURI == null)) {
			Map<@NonNull Element, @NonNull URI> asElement2reloadableURI2 = new HashMap<>();
			for (TreeIterator<EObject> tit = getAllContents(); tit.hasNext(); ) {
				EObject eObject = tit.next();
				if (eObject instanceof ElementImpl) {
					ElementImpl asElement = (ElementImpl)eObject;
					if ("import SimpleGraph".equals(asElement.toString())) {
						getClass();			// XXX
					}
					URI uri = asElement.getReloadableURI(environmentFactory);		// Make sure it's a reloadable one
					if (uri != null) {
						if ("http://www.eclipse.org/uml2/5.0.0/UML#//Class".equals(uri.toString())) {
							getClass();			// XXX
						}
			// XXX not ok for QVTd			assert !uri.toString().contains(PivotConstants.DOT_OCL_AS_FILE_EXTENSION) : "Bad unloadedURI " + uri;
						asElement2reloadableURI2.put(asElement, uri);
					}
				}
			}
			asElement2reloadableURI = asElement2reloadableURI2;
		}
	}

	/**
	 * @since 1.4
	 */
	@Override
	public void resetLUSSIDs() {
		LUSSIDs lussids2 = lussids;
		if (lussids2 != null) {
			lussids = null;
			//	System.out.println("resetLUSSIDs for "  + getURI());
			lussids2.dispose();
		}
	}

	/**
	 * Overridden to suppress saving unsaveable content to a probably read-only destination.
	 */
	@Override
	public void save(Map<?, ?> options) throws IOException {
		if (isSaveable) {
			setXmiidVersion(PivotConstants.XMIIDS_CURRENT);
			if (options == null) {
				options = getDefaultSaveOptions();
			}
			XMIUtil.IdResourceEntityHandler.reset(options);
			super.save(options);
			assert SKIP_CHECK_BAD_REFERENCES || isFreeOfBadReferences();
		}
	}

	@Override
	public void setASonly(boolean isASonly) {
		this.isASonly = isASonly;
	}

/*	@Override
	protected Notification setLoaded(boolean isLoaded) {
		PivotUtil.debugPrintln("setLoaded(" + isLoaded + ") " + NameUtil.debugSimpleName(this) + " : " + uri);
		return super.setLoaded(isLoaded);
	} */

	/**
	 * @since 1.5
	 */
	@Override
	public boolean setSaveable(boolean isSaveable) {
		boolean wasSaveable = this.isSaveable;
		this.isSaveable = isSaveable;
		if (isSaveable) {
			if (immutabilityCheckingAdapter != null) {
				this.eAdapters().remove(immutabilityCheckingAdapter);
				for (TreeIterator<EObject> i = getAllProperContents(getContents()); i.hasNext(); ) {
					EObject eObject = i.next();
					eObject.eAdapters().remove(immutabilityCheckingAdapter);
				}
				immutabilityCheckingAdapter = null;
			}
		}
		else if (wasSaveable && CHECK_IMMUTABILITY.isActive()) {
			if (immutabilityCheckingAdapter == null) {
				immutabilityCheckingAdapter = createImmutabilityCheckingAdapter();
			}
			for (TreeIterator<EObject> i = getAllProperContents(getContents()); i.hasNext(); ) {
				EObject eObject = i.next();
				if ((eObject instanceof Element) && Orphanage.isOrphan((Element)eObject)) {
					i.prune();			// XXX ??? adOrphanClass() is permissible post freeze
				}
				else {
					eObject.eAdapters().add(immutabilityCheckingAdapter);
				}
			}
			this.eAdapters().add(immutabilityCheckingAdapter);
		}
		return wasSaveable;
	}

	@Override
	public boolean setUpdating(boolean isUpdating) {
	//	PivotUtil.debugPrintln("setUpdating(" + isUpdating + ") " + NameUtil.debugSimpleName(this) + " : " + uri);
		boolean wasUpdating = this.isUpdating;
		this.isUpdating = isUpdating;
		return wasUpdating;
	}

	/**
	 * @since 1.4
	 */
	@Override
	public void setXmiidVersion(int xmiidVersion) {
		for (EObject eRoot : getContents()) {
			if (eRoot instanceof Model) {
				((Model)eRoot).setXmiidVersion(xmiidVersion);
			}
		}
	}

	/**
	 * @since 1.18
	 */
	protected String superGetURIFragment(EObject eObject) {
		return super.getURIFragment(eObject);		// Bypass assignIds for use by OrphanResource
	}

	@Override
	public @NonNull String toString() {
		return NameUtil.debugSimpleName(this) + " '" + uri + "'";
	}

	@Override
	protected void unloaded(InternalEObject internalEObject) {
		assert resourceSet != null: "ResourceSet required";			// XXX
		EnvironmentFactory environmentFactory = ThreadLocalExecutor.basicGetEnvironmentFactory();
		if ((environmentFactory == null) || environmentFactory.isDisposed() || environmentFactory.isDisposing()) {
			return;
		}
		if ((internalEObject instanceof ModelImpl)) {
			ModelImpl asModel = (ModelImpl)internalEObject;
//			asModel.eraseContents();		-- prevents reloading and testing thereof
			environmentFactory.getCompleteModel().removePartialModel(asModel);
		}
		Map<@NonNull Element, @NonNull URI> asElement2reloadableURI2 = asElement2reloadableURI;
		if (asElement2reloadableURI2 != null) {
			URI eProxyURI = internalEObject.eProxyURI();
			if ((eProxyURI == null) && (internalEObject instanceof Element)) {
				Element asElement = (Element)internalEObject;
				URI uri = asElement2reloadableURI2.get(asElement);
				if (uri != null) {
					internalEObject.eSetProxyURI(uri);
					internalEObject.eAdapters().clear();
					return;
				}
			}
		}
//		super.unloaded(internalEObject);		// Nothing to set for e.g unimplemented Ecore Constraint
//		super.unloaded(internalEObject);
//	    if (!internalEObject.eIsProxy())
//	    {
//	      internalEObject.eSetProxyURI(uri.appendFragment(getURIFragment(internalEObject)));
//	    }
	    internalEObject.eAdapters().clear();
	}

	@Override
	protected boolean useIDAttributes() {
		return false;
	}

	@Override
	protected boolean useIDs() {
		return true;
	}
}
