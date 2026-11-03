/*******************************************************************************
 * Copyright (c) 2013, 2025 CEA LIST and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v2.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/epl-v20.html
 *
 * Contributors:
 *   E.D.Willink (CEA LIST) - initial API and implementation
 *   E.D.Willink (CEA LIST) - Bug 424034
 *******************************************************************************/
package org.eclipse.ocl.codegen.oclinecore;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;

import org.eclipse.emf.codegen.ecore.genmodel.GenModel;
import org.eclipse.emf.codegen.ecore.genmodel.GenPackage;
import org.eclipse.emf.codegen.util.ImportManager;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EOperation;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.jdt.annotation.NonNull;
import org.eclipse.jdt.annotation.Nullable;
import org.eclipse.ocl.codegen.generator.AbstractGenModelHelper;
import org.eclipse.ocl.codegen.genmodel.OCLGenModelUtil;
import org.eclipse.ocl.pivot.AnyType;
import org.eclipse.ocl.pivot.AssociativityKind;
import org.eclipse.ocl.pivot.BagType;
import org.eclipse.ocl.pivot.BooleanType;
import org.eclipse.ocl.pivot.CompleteClass;
import org.eclipse.ocl.pivot.Constraint;
import org.eclipse.ocl.pivot.EntryType;
import org.eclipse.ocl.pivot.Enumeration;
import org.eclipse.ocl.pivot.EnumerationLiteral;
import org.eclipse.ocl.pivot.InvalidType;
import org.eclipse.ocl.pivot.IterableType;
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
import org.eclipse.ocl.pivot.PivotPackage;
import org.eclipse.ocl.pivot.Precedence;
import org.eclipse.ocl.pivot.PrimitiveType;
import org.eclipse.ocl.pivot.Property;
import org.eclipse.ocl.pivot.SelfType;
import org.eclipse.ocl.pivot.SequenceType;
import org.eclipse.ocl.pivot.SetType;
import org.eclipse.ocl.pivot.TemplateArgument;
import org.eclipse.ocl.pivot.TemplateParameter;
import org.eclipse.ocl.pivot.TemplateableElement;
import org.eclipse.ocl.pivot.TupleType;
import org.eclipse.ocl.pivot.Type;
import org.eclipse.ocl.pivot.TypedElement;
import org.eclipse.ocl.pivot.VoidType;
import org.eclipse.ocl.pivot.flat.FlatClass;
import org.eclipse.ocl.pivot.flat.FlatFragment;
import org.eclipse.ocl.pivot.ids.TypeId;
import org.eclipse.ocl.pivot.internal.library.PartialStandardLibrary;
import org.eclipse.ocl.pivot.internal.manager.Orphanage;
import org.eclipse.ocl.pivot.internal.plugin.CompletePackageIdRegistryReader;
import org.eclipse.ocl.pivot.types.TemplateParameters;
import org.eclipse.ocl.pivot.utilities.AbstractTables;
import org.eclipse.ocl.pivot.utilities.AbstractTables.BuiltInModel;
import org.eclipse.ocl.pivot.utilities.ClassUtil;
import org.eclipse.ocl.pivot.utilities.NameUtil;
import org.eclipse.ocl.pivot.utilities.PivotUtil;

import com.google.common.collect.Iterables;
import com.google.common.collect.Lists;

public class OCLinEcoreTables extends OCLinEcoreTablesUtils
{
	/**
	 * Process a nested <%...%> to return its equivalent string and request any necessary imports.
	 */
	private class NestedImport
	{
		private @NonNull StringBuilder result = new StringBuilder();

		public int process(@NonNull String constants, int startIndex) {
			int iMax = constants.length();
			String nestedString = null;
			int i = startIndex;
			int iStart = -1;
			int iEnd = -1;
			while (i < iMax) {
				char c = constants.charAt(i++);
				if ((c == '<') && (i < iMax) && (constants.charAt(i) == '%')) {
					if (nestedString != null) {
						result.append(constants.substring(startIndex, iStart));
						result.append(nestedString);
						result.append(constants.substring(iEnd, i-1));
						i -= 2;
						break;
					}
					iStart = i-1;
					NestedImport nestedImport = new NestedImport();
					i = iEnd = nestedImport.process(constants, ++i);
					nestedString = nestedImport.toString();
				}
				else if ((c == '%') && (i < iMax) && (constants.charAt(i) == '>')) {
					String possibleClassName = iStart >= 0 ? constants.substring(startIndex, iStart) + constants.substring(iEnd, i-1) : constants.substring(startIndex, i-1);
					if (Character.isJavaIdentifierStart(possibleClassName.charAt(0))) {
						String importName = s.addImport(null, possibleClassName);
						if (!importName.equals(possibleClassName)) {
							if (nestedString != null) {
								result.append(nestedString);
							}
							result.append(importName);
							return ++i;
						}
					}
					result.append(constants.substring(startIndex, iStart));
					result.append(nestedString);
					result.append(constants.substring(iEnd, i-1));
					return ++i;
				}
			}
			while (i < iMax) {
				char c = constants.charAt(i++);
				if ((c == '<') && (i < iMax) && (constants.charAt(i) == '%')) {
					NestedImport nestedImport = new NestedImport();
					i = nestedImport.process(constants, ++i);
					result.append(nestedImport.toString());
				}
				else if ((c == '%') && (i < iMax) && (constants.charAt(i) == '>')) {
					return ++i;
				}
				else {
					result.append(c);
				}
			}
			return i;
		}

		@Override
		public @NonNull String toString() {
			return result.toString();
		}
	}
	private final @Nullable String tablesPostamble;
	private @Nullable String precedingPackageName = null;		// Initialization linkage
	private @Nullable String currentPackageName = null;			// Initialization linkage
	protected final @NonNull ImportManager importManager;
	private final @NonNull Set<@NonNull CompleteClass> allInstancesCompleteClasses = new HashSet<>();
	private final @NonNull Set<@NonNull Property> implicitOppositeProperties = new HashSet<>();

	public OCLinEcoreTables(@NonNull GenPackage genPackage) {
		super(genPackage);
		GenModel genModel = ClassUtil.requireNonNull(genPackage.getGenModel());
		this.tablesPostamble = OCLinEcoreGenModelGeneratorAdapter.tablesPostamble(genModel);
		this.importManager = new ImportManager(getTablesPackageName());
	}

	public void analyzeExpressions() {
		environmentFactory.analyzeExpressions(asPackage, allInstancesCompleteClasses, implicitOppositeProperties);
	}

	public void appendClassSuperClassName(org.eclipse.ocl.pivot.@NonNull Class asClass, org.eclipse.ocl.pivot.@NonNull Class asSuperClass) {
		asClass.accept(emitDeclaredName);
		s.append("__");
		s.appendUnscopedTypeName(asSuperClass);
	}

	protected void appendConstants(@NonNull String constants) {
		s.append("	/**\n");
		s.append("	 *	Constants used by auto-generated code.\n");
		s.append("	 */\n");
		int i = 0;
		int iMax = constants.length();
		if (OCLGenModelUtil.INSTANCE.useNestedImports()) {
			while (i < iMax) {
				char c = constants.charAt(i++);
				if ((c == '<') && (i < iMax) && (constants.charAt(i) == '%')) {
					NestedImport nestedImport = new NestedImport();
					i = nestedImport.process(constants, ++i);
					s.append(nestedImport.toString());
				}
				else {
					s.append(c);
				}
			}
		}
		else {
			while (i < iMax) {
				int j = constants.indexOf("<%", i);
				if (j >= 0) {
					int k = constants.indexOf("%>", j+2);
					if (k >= 0) {
						s.append(constants.substring(i, j));
						Boolean isRequired = null;
						String longClassName;
						int atStart = constants.indexOf("@", j+2);
						if ((0 <= atStart) && (atStart <= k)) {
							int atEnd = constants.indexOf(" ", atStart);
							String longAnnotationName = constants.substring(atStart+1, atEnd);
							if (NonNull.class.getName().equals(longAnnotationName)) {
								isRequired = true;
							}
							else if (Nullable.class.getName().equals(longAnnotationName)) {
								isRequired = false;
							}
							longClassName = constants.substring(j+2, atStart) + constants.substring(atEnd+1, k);
						}
						else {
							longClassName = constants.substring(j+2,  k);
						}
						s.appendClassReference(isRequired, longClassName);
						i = k+2;
					}
					else {
						break;
					}
				}
				else {
					break;
				}
			}
			s.append(constants.substring(i));
		}
	}

	protected void appendInitializationStart(@NonNull String name) {
		emitReferencedElement.setNestedClassName(name);
		currentPackageName = name;
		s.append("\t\tstatic {\n");
		//		s.append("\t\t\tSystem.out.println(\"" + getTablesClassName() + "::" + currentPackageName + " Start\");\n");
		s.append("\t\t\tInit.initStart();\n");
		if (precedingPackageName != null) {
			s.append("\t\t\t" + precedingPackageName + ".init();\n");
		}
		s.append("\t\t}\n");
	}

	protected void appendInitializationEnd(boolean isContinuation) {
		if (!isContinuation) {
			s.append("\n");
			s.append("\t\tstatic {\n");
		}
		s.append("\t\t\tInit.initEnd();\n");
		//		s.append("\t\t\tSystem.out.println(\"" + getTablesClassName() + "::" + currentPackageName + " End\");\n");
		s.append("\t\t}\n");
		s.append("\n");
		s.append("\t\t/**\n");
		s.append("\t\t * Force initialization of the fields of " + getTablesClassName() + "::" + currentPackageName + " and all preceding sub-packages.\n");
		s.append("\t\t */\n");
		s.append("\t\tpublic static void init() {}\n");
		precedingPackageName = currentPackageName;
		emitReferencedElement.setNestedClassName(null);
	}

	protected void appendParameterDescriptorsName(@NonNull ParameterDescriptors parameterDescriptors) {	// Workaround deprecated _ name
		s.append("Parameters.");
		s.append(getParameterDescriptorsName(parameterDescriptors));
	}

	protected void appendTypeFlags(@NonNull Type type) {
		if (type instanceof OrderedSetType) {
			s.appendClassReference(null, FlatClass.class);
			s.append(".ORDERED | ");
			s.appendClassReference(null, FlatClass.class);
			s.append(".UNIQUE");
		}
		else if (type instanceof SetType) {
			s.appendClassReference(null, FlatClass.class);
			s.append(".UNIQUE");
		}
		else if (type instanceof SequenceType) {
			s.appendClassReference(null, FlatClass.class);
			s.append(".ORDERED");
		}
		else {
			s.append("0");
		}
		if ((type instanceof org.eclipse.ocl.pivot.Class) && ((org.eclipse.ocl.pivot.Class)type).isIsAbstract()) {
			s.append(" | ");
			s.appendClassReference(null, FlatClass.class);
			s.append(".ABSTRACT");
		}
	}

	protected @NonNull String atNonNull() {
		if (useNullAnnotations) {
			//	s.addClassReference("NonNull", "org.eclipse.jdt.annotation.NonNull");
			s.addClassReference(null, NonNull.class);
			return "@NonNull";
		}
		else {
			return "/*@NonNull*/";
		}
	}

	protected @NonNull String atNullable() {
		if (useNullAnnotations) {
			//	s.addClassReference("NonNull", "org.eclipse.jdt.annotation.NonNull");
			s.addClassReference(null, Nullable.class);
			return "@Nullable";
		}
		else {
			return "/*@Nullable*/";
		}
	}

	protected @NonNull LinkedHashMap<org.eclipse.ocl.pivot.@NonNull Class, @NonNull LinkedHashMap<org.eclipse.ocl.pivot.@NonNull Class, @NonNull List<@NonNull Operation>>> computeFragmentOperations() {
		LinkedHashMap<org.eclipse.ocl.pivot.@NonNull Class, @NonNull LinkedHashMap<org.eclipse.ocl.pivot.@NonNull Class, @NonNull List<@NonNull Operation>>> fragmentOperations = new LinkedHashMap<>();
		for (org.eclipse.ocl.pivot.@NonNull Class pClass : activeClassesSortedByName) {
			LinkedHashMap<org.eclipse.ocl.pivot.@NonNull Class, @NonNull List<@NonNull Operation>> classOperations = new LinkedHashMap<>();
			fragmentOperations.put(pClass, classOperations);
			List<@NonNull Operation> sortedOperations = new ArrayList<>(getOperations(pClass));
			Collections.sort(sortedOperations, signatureComparator);
			classOperations.put(pClass, sortedOperations);
			for (org.eclipse.ocl.pivot.@NonNull Class pSuperClass : getAllProperSuperClassesSortedByName(pClass)) {
				List<@NonNull Operation> sortedSuperOperations = new ArrayList<>(getOperations(pSuperClass));
				Collections.sort(sortedSuperOperations, signatureComparator);
				classOperations.put(pSuperClass, sortedSuperOperations);
			}
		}
		return fragmentOperations;
	}

	protected @NonNull LinkedHashMap<org.eclipse.ocl.pivot.@NonNull Class, @NonNull List<@NonNull Property>> computeFragmentProperties() {
		LinkedHashMap<org.eclipse.ocl.pivot.@NonNull Class, @NonNull List<@NonNull Property>> fragmentProperties = new LinkedHashMap<>();
		for (org.eclipse.ocl.pivot.@NonNull Class pClass : activeClassesSortedByName) {
			Set<@NonNull Property> allProperties = new HashSet<>();
			for (org.eclipse.ocl.pivot.@NonNull Class pSuperClass : getAllSuperClassesSortedByName(pClass)) {
				for (/*@NonNull*/ Property prop : getMemberPropertiesSortedByName(pSuperClass)) {
					assert prop != null;
					if (isProperty(prop) && !prop.isIsImplicit()) {			// FIXME maybe implicits too
						allProperties.add(prop);
					}
				}
			}
			List<@NonNull Property> sortedProperties = new ArrayList<>(allProperties);
			Collections.sort(sortedProperties, propertyComparator);
			fragmentProperties.put(pClass, sortedProperties);
		}
		return fragmentProperties;
	}

	protected void declareAllInstances() {
		if (allInstancesCompleteClasses.size() > 0) {
			List<@NonNull EClass> allInstancesEClasses = new ArrayList<>();
			for (@NonNull CompleteClass completeClass : allInstancesCompleteClasses) {
				EObject esObject = completeClass.getPrimaryClass().getESObject();
				if (esObject instanceof EClass) {
					allInstancesEClasses.add((EClass)esObject);
				}
			}
			Collections.sort(allInstancesEClasses, NameUtil.ENAMED_ELEMENT_COMPARATOR);
			s.append("\n");
			s.append("	/*\n");
			s.append("	 * The EClasses whose instances should be cached to support allInstances().\n");
			s.append("	 */\n");
			s.append("	@SuppressWarnings(\"null\")\n");
			s.append("	private static final ");
			s.appendClassReference(true, EClass.class);
			s.append(" allInstancesEClasses " + atNonNull() + " [] = {\n");
			boolean isFirst = true;
			for (@NonNull EClass eClass : allInstancesEClasses) {
				if (!isFirst) {
					s.append(",\n");
				}
				s.append("		");
				s.addImport(null, genModelHelper.getQualifiedEcorePackage(eClass));
				s.append(genModelHelper.getQualifiedEcoreLiteralName(eClass));
				isFirst = false;
			}
			s.append("\n");
			s.append("	};\n");
			s.append("\n");
			s.append("	@Override\n");
			s.append("	public ");
			s.appendClassReference(true, EClass.class);
			s.append(" " + atNonNull() + " [] basicGetAllInstancesClasses() {\n");
			s.append("		return allInstancesEClasses;\n");
			s.append("	}\n");
		}
	}

	protected void declareConstraints() {
		boolean hasConstraints = false;
		for (org.eclipse.ocl.pivot.@NonNull Class pClass : activeClassesSortedByName) {
			if (!getMemberConstraintsSortedByName(pClass).isEmpty()) {
				hasConstraints = true;
				break;
			}
		}
		if (!hasConstraints) {
			return;
		}
		s.append("\n");
		s.append("	/**\n");
		s.append("	 *	The invariant descriptors for each invariant of each type.\n");
		s.append("	 *\n");
		s.append("	 * @noextend This class is not intended to be subclassed by clients.\n");
		s.append("	 * @noinstantiate This class is not intended to be instantiated by clients.\n");
		s.append("	 * @noreference This class is not intended to be referenced by clients.\n");
		s.append("	 */\n");
		s.append("	public static class " + AbstractGenModelHelper.CONSTRAINTS_PACKAGE_NAME + " {\n");
		appendInitializationStart(AbstractGenModelHelper.CONSTRAINTS_PACKAGE_NAME);

		boolean isFirstClass = true;
		for (org.eclipse.ocl.pivot.@NonNull Class pClass : activeClassesSortedByName) {
			boolean isFirstConstraint = true;
			Iterable<@NonNull Constraint> sortedConstraints = getMemberConstraintsSortedByName(pClass);
			for (@NonNull Constraint constraint : sortedConstraints) {
				if (constraint.eContainer() != pClass) {
					continue;
				}
				EOperation eOperation = (EOperation)constraint.getESObject();
				String literalName = genModelHelper.basicGetQualifiedEcoreLiteralName(eOperation);
				s.append("\n");
				if (isFirstClass) {
					isFirstClass = false;
					isFirstConstraint = false;
				}
				else if (isFirstConstraint) {
					s.append("\n");
					isFirstConstraint = false;
				}
				s.append("		public static final ");
				s.appendClassReference(true, Constraint.class);
				s.append(" ");
				constraint.accept(emitDeclaredName);
				s.append(" = LIBRARY.createConstraint(");
				pClass.accept(emitReferencedElement);
				s.append(", ");
				s.append(literalName);
				s.append(", ");
				s.appendString(constraint.getName());
				s.append(", " );
				s.appendString(constraint.getOwnedSpecification().getBody());
				s.append(");" );
			}
		}
		if (!isFirstClass) {
			s.append("\n");
		}
		appendInitializationEnd(false);
		s.append("	}\n");
	}

	protected void declareEnumerationLiterals() {
		s.append("	/**\n");
		s.append("	 *	The lists of enumeration literals for each enumeration.\n");
		s.append("	 */\n");
		s.append("	public static class " + AbstractGenModelHelper.ENUMERATION_LITERALS_PACKAGE_NAME + " {\n");
		appendInitializationStart(AbstractGenModelHelper.ENUMERATION_LITERALS_PACKAGE_NAME);
		for (org.eclipse.ocl.pivot.@NonNull Class asClass : activeClassesSortedByName) {
			EClassifier eClassifier = ClassUtil.requireNonNull((EClassifier)asClass.getESObject());
			if (asClass instanceof Enumeration) {
				s.append("\n");
				List<EnumerationLiteral> asEnumerationLiterals = ((Enumeration)asClass).getOwnedLiterals();
				for (int i = 0; i < asEnumerationLiterals.size(); i++) {
					EnumerationLiteral asEnumerationLiteral = ClassUtil.requireNonNull(asEnumerationLiterals.get(i));
					s.append("		public static final ");
					s.appendClassReference(true, EnumerationLiteral.class);
					s.append(" ");
					asEnumerationLiteral.accept(emitDeclaredName);
					s.append(" = LIBRARY.createEnumerationLiteral(");
					s.append(genModelHelper.getQualifiedEcoreLiteralName(eClassifier));
					s.append(".getEEnumLiteral(");
					s.appendString(PivotUtil.getName(asEnumerationLiteral));
					s.append("), ");
					asClass.accept(emitReferencedElement);
					s.append(", " + i + ");\n");
				}
				s.append("		private static final ");
				s.appendClassReference(true, EnumerationLiteral.class);
				s.append(" " + atNonNull() + " [] ");
				asClass.accept(emitDeclaredName);
				s.append(" = {");
				for (int i = 0; i < asEnumerationLiterals.size(); i++) {
					EnumerationLiteral asEnumerationLiteral = ClassUtil.requireNonNull(asEnumerationLiterals.get(i));
					if (i > 0) {
						s.append(",");
					}
					s.append("\n");
					s.append("			");
					asEnumerationLiteral.accept(emitDeclaredName);
				}
				s.append("\n");
				s.append("		};\n");
			}
		}
		s.append("\n");
		s.append("		/**\n");
		s.append("		 *	Install the enumeration literals in the enumerations.\n");
		s.append("		 */\n");
		s.append("		static {\n");
		for (org.eclipse.ocl.pivot.@NonNull Class asClass : activeClassesSortedByName) {
			if (asClass instanceof Enumeration) {
				s.append("			LIBRARY.initLiterals(");
				asClass.accept(emitReferencedElement);
				s.append(", ");
				asClass.accept(emitDeclaredName);
				s.append(");\n");
			}
		}
		s.append("\n");
		appendInitializationEnd(true);
		s.append("	}\n");
	}

	protected void declareFragments() {
		s.append("	/**\n");
		s.append("	 *	The fragment descriptors for the local elements of each type and its supertypes.\n");
		s.append("	 */\n");
		s.append("	public static class " + AbstractGenModelHelper.FRAGMENTS_PACKAGE_NAME + " {\n");
		appendInitializationStart(AbstractGenModelHelper.FRAGMENTS_PACKAGE_NAME);
		for (org.eclipse.ocl.pivot.@NonNull Class asClass : activeClassesSortedByName) {
			s.append("\n");
			List<org.eclipse.ocl.pivot.@NonNull Class> allSuperClassesSortedByName = getAllSuperClassesSortedByName(asClass);
			for (org.eclipse.ocl.pivot.@NonNull Class asSuperClass : allSuperClassesSortedByName) {
				s.append("		private static final ");
				s.appendClassReference(true, FlatFragment.class);
				s.append(" ");
				appendClassSuperClassName(asClass, asSuperClass);
				s.append(" = LIBRARY.createFragment(");
				asClass.accept(emitReferencedElement);
				s.append(", ");
				asSuperClass.accept(emitReferencedElement);
				s.append(");\n");
			}
		}
		appendInitializationEnd(false);
		s.append("	}\n");
	}

	protected void declareFragmentOperations(@NonNull List<@NonNull LinkedHashMap<org.eclipse.ocl.pivot.@NonNull Class, @NonNull LinkedHashMap<org.eclipse.ocl.pivot.@NonNull Class, @NonNull List<@NonNull Operation>>>> paginatedFragmentOperations) {
		s.append("	/**\n");
		s.append("	 *	The lists of local operations or local operation overrides for each fragment of each type.\n");
		s.append("	 */\n");
		int page = 1;
		int pageMax = paginatedFragmentOperations.size();
		for (@NonNull LinkedHashMap<org.eclipse.ocl.pivot.@NonNull Class, @NonNull LinkedHashMap<org.eclipse.ocl.pivot.@NonNull Class, @NonNull List<@NonNull Operation>>> fragmentOperations : paginatedFragmentOperations) {
			String pagedName = getPagedName(AbstractGenModelHelper.FRAGMENT_OPERATIONS_PACKAGE_NAME, page, pageMax);
			s.append("	public static class " + pagedName);
			s.append(" {\n");
			appendInitializationStart(pagedName);
			for (org.eclipse.ocl.pivot.@NonNull Class asClass : fragmentOperations.keySet()) {
				s.append("\n");
				LinkedHashMap<org.eclipse.ocl.pivot.@NonNull Class, @NonNull List<@NonNull Operation>> classOperations = fragmentOperations.get(asClass);
				assert classOperations != null;
				for (/*@NonNull*/ org.eclipse.ocl.pivot.Class asSuperClass : classOperations.keySet()) {
					assert asSuperClass != null;
					List<@NonNull Operation> sortedOperations = classOperations.get(asSuperClass);
					assert sortedOperations != null;
					s.append("		private static final ");
					s.appendClassReference(true, Operation.class);
					s.append(" " + atNonNull() + " [] ");
					appendClassSuperClassName(asClass, asSuperClass);
					s.append(" /* ");
					s.append(getSignature(asClass));
					s.append(" */");
					s.append(" = ");
					if (sortedOperations.size() <= 0) {
						s.append("{};\n");
					}
					else {
						s.append("{");
						for (int i = 0; i < sortedOperations.size(); i++) {
							Operation op = ClassUtil.requireNonNull(sortedOperations.get(i));
							Operation overloadOp = getOverloadOp(asClass, op);
							if (i > 0) {
								s.append(",");
							}
							s.append("\n");
							s.append("			");
							overloadOp.accept(emitReferencedElement);
							s.append(" /* ");
							s.append(getSignature(overloadOp));
							s.append(" */");
						}
						s.append("\n");
						s.append("		};\n");
					}
				}
			}
			s.append("\n");
			s.append("		/*\n");
			s.append("		 *	Install the operation descriptors in the fragment descriptors.\n");
			s.append("		 */\n");
			s.append("		static {\n");
			for (org.eclipse.ocl.pivot.@NonNull Class pClass : fragmentOperations.keySet()) {
				for (org.eclipse.ocl.pivot.@NonNull Class pSuperClass : getAllSuperClassesSortedByName(pClass)) {
					s.append("			" + AbstractGenModelHelper.FRAGMENTS_PACKAGE_NAME + ".");
					appendClassSuperClassName(pClass, pSuperClass);
					s.append(".initOperations(");
					appendClassSuperClassName(pClass, pSuperClass);
					s.append(");\n");
				}
				s.append("\n");
			}
			appendInitializationEnd(true);
			s.append("	}\n");
			s.append("\n");
			page++;
		}
	}

	protected void declareFragmentProperties(@NonNull List<@NonNull LinkedHashMap<org.eclipse.ocl.pivot.@NonNull Class, @NonNull List<@NonNull Property>>> paginatedFragmentProperties) {
		s.append("	/**\n");
		s.append("	 *	The lists of local properties for the local fragment of each type.\n");
		s.append("	 */\n");
		int page = 1;
		int pageMax = paginatedFragmentProperties.size();
		for (@NonNull LinkedHashMap<org.eclipse.ocl.pivot.@NonNull Class, @NonNull List<@NonNull Property>> fragmentProperties : paginatedFragmentProperties) {
			String pagedName = getPagedName(AbstractGenModelHelper.FRAGMENT_PROPERTIES_PACKAGE_NAME, page, pageMax);
			s.append("	public static class " + pagedName);
			s.append(" {\n");
			appendInitializationStart(pagedName);
			for (org.eclipse.ocl.pivot.@NonNull Class asClass : fragmentProperties.keySet()) {
				List<@NonNull Property> sortedProperties = fragmentProperties.get(asClass);
				assert sortedProperties != null;
				s.append("\n");
				s.append("		private static final ");
				s.appendClassReference(true, Property.class);
				s.append(" " + atNonNull() + " [] ");
				asClass.accept(emitDeclaredName);
				s.append(" = ");
				if (sortedProperties.size() <= 0) {
					s.append("{};\n");
				}
				else {
					s.append("{");
					for (int i = 0; i < sortedProperties.size(); i++) {
						Property prop = sortedProperties.get(i);
						if (i > 0) {
							s.append(",");
						}
						s.append("\n");
						s.append("			");
						prop.accept(emitReferencedElement);
					}
					s.append("\n");
					s.append("		};\n");
				}
			}
			s.append("\n");
			s.append("		/**\n");
			s.append("		 *	Install the property descriptors in the fragment descriptors.\n");
			s.append("		 */\n");
			//		s.append("		static {\n");
			//		s.append("		}\n");
			//		s.append("\n");
			s.append("		static {\n");
			for (org.eclipse.ocl.pivot.@NonNull Class asClass : fragmentProperties.keySet()) {
				s.append("			" + AbstractGenModelHelper.FRAGMENTS_PACKAGE_NAME + ".");
				appendClassSuperClassName(asClass, asClass);
				s.append(".initProperties(");
				asClass.accept(emitDeclaredName);
				s.append(");\n");
			}
			s.append("\n");
			appendInitializationEnd(true);
			s.append("	}\n");
			s.append("\n");
			page++;
		}
	}

	protected void declareImplicitOpposites() {
		if (implicitOppositeProperties.size() > 0) {
			List<@NonNull EReference> implicitOppositeEReferences = new ArrayList<>();
			for (@NonNull Property implicitOppositeProperty : implicitOppositeProperties) {
				EObject esObject = implicitOppositeProperty.getESObject();
				if (esObject instanceof EReference) {
					implicitOppositeEReferences.add((EReference)esObject);
				}
			}
			Collections.sort(implicitOppositeEReferences, NameUtil.ENAMED_ELEMENT_COMPARATOR);	// Qualified
			s.append("\n");
			s.append("	/*\n");
			s.append("	 * The EReferences whose opposites should be cached to support implicit opposite navigation.\n");
			s.append("	 */\n");
			s.append("	private static final ");
			s.appendClassReference(true, EReference.class);
			s.append(" implicitOppositeEReferences " + atNonNull() + " [] = {\n");
			boolean isFirst = true;
			for (@NonNull EReference eReference : implicitOppositeEReferences) {
				if (!isFirst) {
					s.append(",\n");
				}
				s.append("		");
				s.append(genModelHelper.getQualifiedEcoreLiteralName(eReference));
				isFirst = false;
			}
			s.append("\n");
			s.append("	};\n");
			s.append("\n");
			s.append("	@Override\n");
			s.append("	public ");
			s.appendClassReference(true, EReference.class);
			s.append(" " + atNonNull() + " [] basicGetImplicitOpposites() {\n");
			s.append("		return implicitOppositeEReferences;\n");
			s.append("	}\n");
		}
	}

	protected void declareInit(boolean hasPostInit) {
		s.append("	/**\n");
		s.append("	 * The multiple packages above avoid problems with the Java 65536 byte limit but introduce a difficulty in ensuring that\n");
		s.append("	 * static construction occurs in the disciplined order of the packages when construction may start in any of the packages.\n");
		s.append("	 * The problem is resolved by ensuring that the static construction of each package first initializes its immediate predecessor.\n");
		s.append("	 * On completion of predecessor initialization, the residual packages are initialized by starting an initialization in the last package.\n");
		s.append("	 * This class maintains a count so that the various predecessors can distinguish whether they are the starting point and so\n");
		s.append("	 * ensure that residual construction occurs just once after all predecessors.\n");
		s.append("	 */\n");
		s.append("	private static class Init {\n");
		s.append("		/**\n");
		s.append("		 * Counter of nested static constructions. On return to zero residual construction starts. -ve once residual construction started.\n");
		s.append("		 */\n");
		s.append("		private static int initCount = 0;\n");
		s.append("\n");
		s.append("		/**\n");
		s.append("		 * Invoked at the start of a static construction to defer residual construction until primary constructions complete.\n");
		s.append("		 */\n");
		s.append("		private static void initStart() {\n");
		s.append("			if (initCount >= 0) {\n");
		s.append("				initCount++;\n");
		//		s.append("				System.out.println(\"" + getTablesClassName() + "::initStart \" + initCount);\n");
		s.append("			}\n");
		s.append("		}\n");
		s.append("\n");
		s.append("		/**\n");
		s.append("		 * Invoked at the end of a static construction to activate residual construction once primary constructions complete.\n");
		s.append("		 */\n");
		s.append("		private static void initEnd() {\n");
		s.append("			if (initCount > 0) {\n");
		//		s.append("				System.out.println(\"" + getTablesClassName() + "::initEnd \" + initCount);\n");
		s.append("				if (--initCount == 0) {\n");
		s.append("					initCount = -1;\n");
		s.append("					" + precedingPackageName + ".init();\n");
		if (hasPostInit) {
			s.append("					" + AbstractGenModelHelper.OPERATIONS_PACKAGE_NAME + ".postInit();\n");
		}
		s.append("					LIBRARY.freeze(RESOURCE);\n");
		s.append("				}\n");
		s.append("			}\n");
		s.append("		}\n");
		s.append("	}\n");
	}

	protected boolean declareOperations() {
		s.append("	/**\n");
		s.append("	 *	The operation descriptors for each operation of each type.\n");
		s.append("	 *\n");
		s.append("	 * @noextend This class is not intended to be subclassed by clients.\n");
		s.append("	 * @noinstantiate This class is not intended to be instantiated by clients.\n");
		s.append("	 * @noreference This class is not intended to be referenced by clients.\n");
		s.append("	 */\n");
		s.append("	public static class " + AbstractGenModelHelper.OPERATIONS_PACKAGE_NAME + " {\n");
		appendInitializationStart(AbstractGenModelHelper.OPERATIONS_PACKAGE_NAME);
		List<@NonNull Operation> deferredSetReturnTypes = new ArrayList<>();
		List<@NonNull Operation> deferredSetParameters = new ArrayList<>();
		for (org.eclipse.ocl.pivot.@NonNull Class pClass : activeClassesSortedByName) {
			List<@NonNull Operation> sortedOperations = new ArrayList<>(getOperations(pClass));
			Collections.sort(sortedOperations, signatureComparator);
			for (int i = 0; i < sortedOperations.size(); i++) {
				if (i == 0) {
					s.append("\n");
				}
				Operation op = sortedOperations.get(i);
				Iteration it = op instanceof Iteration ? (Iteration)op : null;
				boolean hasAccumulator = (it != null) && (it.getOwnedAccumulator() != null);
				Precedence precedence = op.getPrecedence();
				EOperation eOperation = (EOperation)op.getESObject();
				@NonNull String name;
				@NonNull String originalName;
				if (eOperation != null) {
					name = ClassUtil.requireNonNull(eOperation.getName());
					originalName = ClassUtil.requireNonNull(NameUtil.getOriginalName(eOperation));
				}
				else {
					originalName = name = ClassUtil.requireNonNull(op.getName());
				}
				String literalName = genModelHelper.basicGetQualifiedEcoreLiteralName(eOperation);
				StringBuilder sFlags = new StringBuilder();
				sFlags.append(i);
				if (op.isIsInvalidating()) {
					sFlags.append(" | IsInvalidating");
				}
				if (op.isIsRequired()) {
					sFlags.append(" | IsRequired");
				}
				if (op.isIsStatic()) {
					sFlags.append(" | IsStatic");
				}
				if (op.isIsTransient()) {
					sFlags.append(" | IsTransient");
				}
				if (op.isIsTypeof()) {
					sFlags.append(" | IsTypeof");
				}
				if (op.isIsValidating()) {
					sFlags.append(" | IsValidating");
				}
				if (hasAccumulator) {
					sFlags.append(" | HasAccumulator");
				}
				s.append("		public static final ");
				s.appendClassReference(true, it != null ? Iteration.class : Operation.class);
				s.append(" ");
				op.accept(emitDeclaredName);
				s.append(" = LIBRARY.create");
				s.append(it != null ? "Iteration" : "Operation");
				s.append("(");
				op.getOwningClass().accept(emitReferencedElement);
				s.append(", " );
				if ((literalName != null) && (name.equals(originalName))) {
					s.append(literalName);
				}
				else {
					s.appendString(originalName);
					if (it == null) {
						s.append(", ");
						if (precedence != null) {
							precedence.accept(emitReferencedElement);
						}
						else {
							s.append("null");
						}
					}
				}
				s.append(", ");
				if (it != null) {
					ParameterDescriptors iteratorTypes = new ParameterDescriptors(getIteratorsAndAccumulator(it));
					appendParameterDescriptorsName(iteratorTypes);
					s.append(", ");
				}
				Iterable<@NonNull Parameter> asParameters = PivotUtil.getOwnedParameters(op);
				if (usesOperationTemplateParameter(asParameters)) {
					s.append("null");
					deferredSetParameters.add(op);
				}
				else {
					appendParameterDescriptorsName(new ParameterDescriptors(asParameters));
				}
				s.append(", ");
				Type resultType = op.getType();
				if ((resultType instanceof TemplateableElement) && isNestedSpecialization((TemplateableElement)resultType)) {
					deferredSetReturnTypes.add(op);
					standardLibrary.getOclInvalidType().accept(emitReferencedElement);
					//	emitReferencedElementVisitor.appendTablesSubackageQualification(AbstractGenModelHelper.TYPES_PACKAGE_NAME);
				//	OclInemitScopedLiteralVisitor.appendTablesSubackageQualification(AbstractGenModelHelper.TYPES_PACKAGE_NAME);
				//	s.append("_OclInvalid");
				}
				else {
					resultType.accept(emitTypeExpression);
				}
				s.append(",\n			" + sFlags.toString() + ", ");
				Iterable<@NonNull TemplateParameter> asTemplateParameters = op.basicGetOwnedTemplateParameters();
				if (asTemplateParameters == null) {
					s.appendClassReference(null, TemplateParameters.class);
					s.append(".EMPTY_LIST");
				}
				else {
					s.append("new ");
					s.appendClassReference(null, TemplateParameters.class);
					s.append("(");
					boolean first = true;
					for (TemplateParameter parameter : asTemplateParameters) {
						if (!first) {
							s.append(", ");
						}
						parameter.accept(emitReferencedElement);
						first = false;
					}
					s.append(")");
				}
				s.append(", ");
				s.append(getImplementationName(op));
				s.append(");\n");
			}
		/*	s.append("\n");
			s.append("\t\tprivate static final @NonNull Operation ");
			pClass.accept(emitDeclaredName);
			s.append("_eOperationID2asOperation[] = {");
			for (int i = 0; i < sortedOperations.size(); i++) {
				if (i != 0) {
					s.append(",");
				}
				Operation op = sortedOperations.get(i);
				EObject esObject = op.getESObject();
				s.append("\n\t\t\t");
				s.append("/ * " + (esObject != null ? ((EOperation)esObject).getOperationID() : "-1") + " * / ");
				op.accept(emitDeclaredName);
			}
			s.append("\n\t\t};\n"); */
		}
		boolean hasPostInit = deferredSetReturnTypes.size() + deferredSetParameters.size() > 0;
		if (hasPostInit) {
			s.append("\n");
			s.append("		/*\n");
			s.append("		 * Deferred initialization for operations with a return type involving a nested specialization\n");
			s.append("		 * or a parameter whose type references an Operation TemplateParameter.\n");
			s.append("		 */\n");
			s.append("		public static void postInit() {");
			for (Operation op : deferredSetReturnTypes) {
				Type resultType = op.getType();
				s.append("\n");
				s.append("\t\t\t");
				op.accept(emitDeclaredName);
				s.append(".setType(");
				resultType.accept(emitTypeExpression);
				s.append(");\n");
			}
			for (Operation op : deferredSetParameters) {
				s.append("\n");
				emitReferencedElement.setNamespace(op);
				s.append("\t\t\tLIBRARY.setParameters(");
				op.accept(emitDeclaredName);
				for (Parameter parameter : PivotUtil.getOwnedParameters(op)) {
					s.append(", ");
					Type type = parameter.getType();
					type.accept(emitTypeExpression);
				}
				s.append(");\n");
				emitReferencedElement.setNamespace(null);
			}
			s.append("		}\n");
		}
		appendInitializationEnd(false);
		s.append("	}\n");
		return hasPostInit;
	}

	protected void declareParameterLists() {
		Map<@NonNull String, @NonNull LambdaParameter> name2lambdaParameter = new HashMap<>();
		Map<@NonNull ParameterDescriptors, @NonNull String> parameterDescriptors2name = new HashMap<>();
		Map<@NonNull ParameterDescriptor, @NonNull String> parameterDescriptor2name = new HashMap<>();
		for (org.eclipse.ocl.pivot.@NonNull Class pClass : activeClassesSortedByName) {
			for (@NonNull Operation operation : getOperations(pClass)) {
				if ("addElements".equals(operation.getName())) {
					getClass();			// XXX
				}
				declareParameterLists_ParameterDescriptors(parameterDescriptor2name, name2lambdaParameter, parameterDescriptors2name, PivotUtil.getOwnedParameters(operation));
				if (operation instanceof Iteration) {
					declareParameterLists_ParameterDescriptors(parameterDescriptor2name, name2lambdaParameter, parameterDescriptors2name, getIteratorsAndAccumulator((Iteration)operation));
				}
			}
		}
		s.append("	/**\n");
		s.append("	 *	The parameter lists shared by operations.\n");
		s.append("	 *\n");
		s.append("	 * @noextend This class is not intended to be subclassed by clients.\n");
		s.append("	 * @noinstantiate This class is not intended to be instantiated by clients.\n");
		s.append("	 * @noreference This class is not intended to be referenced by clients.\n");
		s.append("	 */\n");
		s.append("	public static class " + AbstractGenModelHelper.PARAMETERS_PACKAGE_NAME + " {\n");
		appendInitializationStart(AbstractGenModelHelper.PARAMETERS_PACKAGE_NAME);
		if (name2lambdaParameter.size() > 0) {
			List<@NonNull String> sortedNames = new ArrayList<>(name2lambdaParameter.keySet());
			Collections.sort(sortedNames);
			for (@NonNull String name : sortedNames) {
				LambdaParameter lambdaParameter = name2lambdaParameter.get(name);
				assert lambdaParameter != null;
				s.append("		public static final ");
				s.appendClassReference(true, TypedElement.class);
				s.append(" ");
				s.append(name);
				s.append(" = LIBRARY.createLambdaParameter(");
				s.appendString(PivotUtil.getName(lambdaParameter));
				s.append(", ");
				lambdaParameter.getType().accept(emitTypeExpression);
				s.append(", ");
				s.append(lambdaParameter.isIsRequired() ? "true" : "false");
				s.append(");\n");
			}
		}
		if (parameterDescriptor2name.size() > 0) {
			Map<@NonNull String, @NonNull ParameterDescriptor> name2parameterDescriptor = new HashMap<>();
			List<@NonNull String> sortedNames = new ArrayList<>();
			for (@NonNull Entry<@NonNull ParameterDescriptor, @NonNull String> entry : parameterDescriptor2name.entrySet()) {
				ParameterDescriptor old = name2parameterDescriptor.put(entry.getValue(), entry.getKey());
				assert old == null;
				sortedNames.add(entry.getValue());
			}
			Collections.sort(sortedNames);
			s.append("\n");
			for (@NonNull String name : sortedNames) {
				ParameterDescriptor parameterDescriptor = name2parameterDescriptor.get(name);
				assert parameterDescriptor != null;
				s.append("		public static final ");
				s.appendClassReference(true, ParameterDescriptor.class);
				s.append(" ");
				s.append(parameterDescriptor2name.get(parameterDescriptor));
				s.append(" = new ");
				s.appendClassReference(null, ParameterDescriptor.class);
				s.append("(");
			//	s.appendString(parameterDescriptor.getName());
			//	s.append(", ");
				Type type = parameterDescriptor.getType();
				type.accept(emitTypeExpression);
				s.append(", ");
				s.append(String.valueOf(parameterDescriptor.isRequired()));
				s.append(", ");
				s.append(String.valueOf(parameterDescriptor.isTypeof()));
				s.append(");\n");
			}
		}
		if (parameterDescriptors2name.size() > 0) {
			Map<@NonNull String, @NonNull ParameterDescriptors> name2parameterDescriptors = new HashMap<>();
			List<@NonNull String> sortedNames = new ArrayList<>();
			for (@NonNull Entry<@NonNull ParameterDescriptors, @NonNull String> entry : parameterDescriptors2name.entrySet()) {
				ParameterDescriptors old = name2parameterDescriptors.put(entry.getValue(), entry.getKey());
				assert old == null;
				sortedNames.add(entry.getValue());
			}
			Collections.sort(sortedNames);
			s.append("\n");
			for (@NonNull String name : sortedNames) {
				ParameterDescriptors parameterDescriptors = name2parameterDescriptors.get(name);
				assert parameterDescriptors != null;
				s.append("		public static final ");
				s.appendClassReference(true, ParameterDescriptor.class);
				s.append(" ");
				s.append("[]");			// @NonNull
				s.append(" ");
				s.append(name);
				s.append(" = new ");
				s.appendClassReference(true, ParameterDescriptor.class);
				s.append("[] {");
				for (int i = 0; i < parameterDescriptors.size(); i++) {
					if (i > 0) {
						s.append(", ");
					}
					s.append(parameterDescriptor2name.get(parameterDescriptors.get(i)));
				}
				s.append("};\n");
			}
		}
		appendInitializationEnd(false);
		s.append("	}\n");
	}

	private void declareParameterLists_ParameterDescriptors(@NonNull Map<@NonNull ParameterDescriptor, @NonNull String> parameterDescriptor2name,
			@NonNull Map<@NonNull String, @NonNull LambdaParameter> name2lambdaParameter,
			@NonNull Map<@NonNull ParameterDescriptors, @NonNull String> parameterDescriptors2name, @NonNull Iterable<@NonNull Parameter> parameters) {
		if (usesOperationTemplateParameter(parameters)) {
			return;					// Cannot pre-declare since operation TemplateParameter is not yet owned.
		}
		if (Iterables.size(parameters) <= 0) {
			getClass();		// XXX
		}
		{
			for (@NonNull Parameter parameter : parameters) {
				ParameterDescriptor parameterDescriptor = new ParameterDescriptor(parameter);
				StringBuilder s = new StringBuilder();
				s.append("__");
				getParameterDescriptorName(s, parameterDescriptor.getType(), parameterDescriptor.isRequired(), parameterDescriptor.isTypeof());
				String name = s.toString();
				parameterDescriptor2name.put(parameterDescriptor, name);
			}
		}
		ParameterDescriptors parameterDescriptors = new ParameterDescriptors(parameters);
		String name = getParameterDescriptorsName(parameterDescriptors);
		parameterDescriptors2name.put(parameterDescriptors, name);
		for (@NonNull Parameter parameter : parameters) {
			Type parameterDescriptor = parameter.getType();
			if (parameterDescriptor instanceof LambdaType) {
				LambdaType lambdaType = (LambdaType)parameterDescriptor;
				LambdaParameter contextParameter = PivotUtil.getOwnedContext(lambdaType);
				name2lambdaParameter.put(getLambdaParameterName(contextParameter), contextParameter);		// Any one of a multiple is ok
				for (@NonNull LambdaParameter lambdaParameter : PivotUtil.getOwnedParameters(lambdaType)) {
					name2lambdaParameter.put(getLambdaParameterName(lambdaParameter), lambdaParameter);		// Any one of a multiple is ok
				}
				LambdaParameter resultParameter = PivotUtil.getOwnedResult(lambdaType);
				name2lambdaParameter.put(getLambdaParameterName(resultParameter), resultParameter);		// Any one of a multiple is ok
			}
		}
	}

	protected void declarePrecedences() {
		if (!(asPackage instanceof Library)) {
			return;
		}
		List<Precedence> asPrecedences = ((Library)asPackage).getOwnedPrecedences();
		if ((asPrecedences == null) || asPrecedences.isEmpty()) {
			return;
		}
		s.append("\n");
		s.append("	/**\n");
		s.append("	 *	The precedences for the library operations.\n");
		s.append("	 *\n");
		s.append("	 * @noextend This class is not intended to be subclassed by clients.\n");
		s.append("	 * @noinstantiate This class is not intended to be instantiated by clients.\n");
		s.append("	 * @noreference This class is not intended to be referenced by clients.\n");
		s.append("	 */\n");
		s.append("	public static class " + AbstractGenModelHelper.PRECEDENCES_PACKAGE_NAME + " {\n");
		appendInitializationStart(AbstractGenModelHelper.PRECEDENCES_PACKAGE_NAME);
		boolean isFirstPrecedence = true;
		for (Precedence asPrecedence : asPrecedences) {
			assert asPrecedence != null;
			String name = PivotUtil.getName(asPrecedence);
			if (isFirstPrecedence) {
				s.append("\n");
				isFirstPrecedence = false;
			}
			s.append("		public static final ");
			s.appendClassReference(true, Precedence.class);
			s.append(" ");
			asPrecedence.accept(emitDeclaredName);
			s.append(" = LIBRARY.createPrecedence(PACKAGE, ");
			s.appendString(name);
			s.append(", ");
			s.appendClassReference(null, AssociativityKind.class);
			s.append(".");
			s.append(asPrecedence.getAssociativity().getLiteral().toUpperCase());		// Why is case wrong?
			s.append(");\n");
		}
		appendInitializationEnd(false);
		s.append("	}\n");
	}

	protected void declareProperties() {
		s.append("	/**\n");
		s.append("	 *	The property descriptors for each property of each type.\n");
		s.append("	 *\n");
		s.append("	 * @noextend This class is not intended to be subclassed by clients.\n");
		s.append("	 * @noinstantiate This class is not intended to be instantiated by clients.\n");
		s.append("	 * @noreference This class is not intended to be referenced by clients.\n");
		s.append("	 */\n");
		s.append("	public static class " + AbstractGenModelHelper.PROPERTIES_PACKAGE_NAME + " {\n");
		appendInitializationStart(AbstractGenModelHelper.PROPERTIES_PACKAGE_NAME);
		boolean isFirstClass = true;
		for (org.eclipse.ocl.pivot.@NonNull Class pClass : activeClassesSortedByName) {
			boolean isFirstProperty = true;
			List<@NonNull Property> sortedProperties = getMemberPropertiesSortedByName(pClass);
			for (int i = 0; i < sortedProperties.size(); i++) {
				Property prop = ClassUtil.requireNonNull(sortedProperties.get(i));
				if (isProperty(prop)) {
					s.append("\n");
					if (isFirstClass) {
						isFirstClass = false;
						isFirstProperty = false;
					}
					else if (isFirstProperty) {
						s.append("\n");
						isFirstProperty = false;
					}
					StringBuilder sFlags = new StringBuilder();
					sFlags.append(i);
					if (prop.isIsComposite()) {
						sFlags.append(" | IsComposite");
					}
					if (prop.isIsDerived()) {
						sFlags.append(" | IsDerived");
					}
					if (prop.isIsID()) {
						sFlags.append(" | IsID");
					}
					if (prop.isIsImplicit()) {
						sFlags.append(" | IsImplicit");
					}
					if (prop.isIsReadOnly()) {
						sFlags.append(" | IsReadOnly");
					}
					if (prop.isIsRequired()) {
						sFlags.append(" | IsRequired");
					}
					if (prop.isIsResolveProxies()) {
						sFlags.append(" | IsResolveProxies");
					}
					if (prop.isIsStatic()) {
						sFlags.append(" | IsStatic");
					}
					if (prop.isIsTransient()) {
						sFlags.append(" | IsTransient");
					}
					if (prop.isIsUnsettable()) {
						sFlags.append(" | IsUnsettable");
					}
					if (prop.isIsVolatile()) {
						sFlags.append(" | IsVolatile");
					}
					s.append("		public static final ");
					s.appendClassReference(true, Property.class);
					s.append(" ");
					prop.accept(emitDeclaredName);
					s.append(" = LIBRARY.create");
					String name = PivotUtil.getName(prop);
					if (prop.getImplementationClass() != null) {
						s.append("Property(");
						pClass.accept(emitReferencedElement);
						s.append(", " );
						s.appendString(name);
						s.append(", " );
						prop.getType().accept(emitTypeExpression);
						s.append(", " + sFlags.toString() + ", ");
						s.append(prop.getImplementationClass());
						s.append(".INSTANCE)");
					}
					else if (hasEcore(prop)) {
						EStructuralFeature eStructuralFeature = ClassUtil.requireNonNull((EStructuralFeature)prop.getESObject());
						s.append("Property(");
						pClass.accept(emitReferencedElement);
						s.append(", " );
						s.append(genModelHelper.getQualifiedEcoreLiteralName(eStructuralFeature));
						s.append(", " );
						prop.getType().accept(emitTypeExpression);
						s.append(", " + sFlags.toString() + ")");
						//						}
					} else {
						Property opposite = prop.getOpposite();
						if ((opposite != null) && hasEcore(opposite)) {
							s.append("OppositeProperty(");
							pClass.accept(emitReferencedElement);
							s.append(", " );
							s.appendString(name);
							s.append(", " );
							prop.getType().accept(emitTypeExpression);
							s.append(", " + sFlags.toString());
							s.append(")");
						}
						else {
							s.append("Property(");
							pClass.accept(emitReferencedElement);
							s.append(", " );
							s.appendString(name);
							s.append(", " );
							prop.getType().accept(emitTypeExpression);
							s.append(", " + sFlags.toString() + ", null)");
						}
					}
					s.append(";");
				}
			}
		/*	s.append("\n\n");
			s.append("\t\tprivate static final @NonNull Property ");
			pClass.accept(emitDeclaredName);
			s.append("_eFeatureID2asProperty[] = {");
			for (int i = 0; i < sortedProperties.size(); i++) {
				if (i != 0) {
					s.append(",");
				}
				Property prop = sortedProperties.get(i);
				EObject esObject = prop.getESObject();
				s.append("\n\t\t\t");
				s.append("/ * " + (esObject != null ? ((EStructuralFeatureImpl)esObject).getFeatureID() : "-1") + " * / ");
				prop.accept(emitDeclaredName);
			}
			s.append("\n\t\t};"); */
		}
		isFirstClass = true;
		for (org.eclipse.ocl.pivot.@NonNull Class pClass : activeClassesSortedByName) {
			boolean isFirstProperty = true;
			List<@NonNull Property> sortedProperties = getMemberPropertiesSortedByName(pClass);
			for (int i = 0; i < sortedProperties.size(); i++) {
				Property prop = ClassUtil.requireNonNull(sortedProperties.get(i));
				if (isProperty(prop)) {
					if (isFirstClass) {
						s.append("\n\n");
						s.append("		static {\n");
						isFirstClass = false;
						isFirstProperty = false;
					}
					else if (isFirstProperty) {
						s.append("\n");
						isFirstProperty = false;
					}
					String defaultValueString = prop.getDefaultValueString();
					if (defaultValueString != null) {
						s.append("			");
						prop.accept(emitDeclaredName);
						s.append(".setDefaultValueString(");
						s.appendString(defaultValueString);
						s.append(");\n");
					}
					Property opposite = prop.getOpposite();
					if (opposite != null) {
						s.append("			");
						if (!Orphanage.isOrphan(opposite)) {
							prop.accept(emitDeclaredName);
							s.append(".setOpposite(");
							opposite.accept(emitReferencedElement);
							s.append(");\n");
						}
						else {
							opposite.accept(emitReferencedElement);
							s.append(";\n");
						}
					}
				}
			}
		}
		if (!isFirstClass) {
			s.append("\n");
		}
		appendInitializationEnd(!isFirstClass);
		s.append("	}\n");
	}

	protected void declareType(org.eclipse.ocl.pivot.@NonNull Class asClass) {
		EClass eClass = getEcoreExecutorClass(asClass);
	//	assert typeClass == asClass.getClass();
		EClassifier eClassifier = ClassUtil.requireNonNull((EClassifier)asClass.getESObject());
		s.append("		public static final ");
		if (asClass instanceof Enumeration) {
			s.appendClassReference(true, Enumeration.class);
		}
		else {
			s.appendClassReference(true, org.eclipse.ocl.pivot.Class.class);
		}
		s.append(" ");
		asClass.accept(emitDeclaredName);
		s.append(" = LIBRARY.create");
		if (asClass instanceof Enumeration) {
			s.append("Enumeration");
		}
		else {
			s.append("Class");
		}
		s.append("(");
		if (asClass instanceof Enumeration) {
		}
		else {
			String qualifiedEcoreLiteralName = genModelHelper.getFullyQualifiedEcoreLiteralName(eClass);
			int lastIndex = qualifiedEcoreLiteralName.lastIndexOf(".");
			int lastLastIndex = qualifiedEcoreLiteralName.substring(0, lastIndex).lastIndexOf(".",lastIndex);
			s.appendClassReference(null, qualifiedEcoreLiteralName.substring(0, lastLastIndex));
			s.append(qualifiedEcoreLiteralName.substring(lastLastIndex));
			s.append(", ");
		}
	/*	if (!hasEcore(asClass) || (asClass instanceof AnyType) || (asClass instanceof IterableType) || (asClass instanceof VoidType) || (asClass instanceof InvalidType)) {
			s.append("new ");
			s.appendClassReference(null, typeClass);
			s.append("(");
			if (isBuiltInType(asClass)) {
				s.appendClassReference(null, TypeId.class);
				s.append(".");
				s.append(genModelHelper.getEcoreLiteralName(eClassifier));
			}
			else {
				s.appendString(PivotUtil.getName(asClass));
			}
		}
		else { */
			s.append(genModelHelper.getQualifiedEcoreLiteralName(eClassifier));
	//	}
		if (!(asClass instanceof Enumeration)) {
			s.append(", ");
			if (asClass.getInstanceClassName() != null) {
				s.appendString(asClass.getInstanceClassName());
			}
			else {
				s.append("null");
			}
			s.append(", ");
			if (isBuiltInType(asClass)) {
				s.appendClassReference(null, TypeId.class);
				s.append(".");
				s.append(genModelHelper.basicGetEcoreLiteralName(eClassifier));
				s.append(", ");
			}
			else {
				s.append("null, ");
			}
			appendTypeFlags(asClass);
			Iterable<@NonNull TemplateParameter> asTemplateParameters = asClass.basicGetOwnedTemplateParameters();
			if (asTemplateParameters != null) {
				for (@NonNull TemplateParameter asTemplateParameter : asTemplateParameters) {
					s.append(", ");
					asTemplateParameter.accept(emitReferencedElement);
					//	s.append(AbstractGenModelHelper.TYPE_PARAMETERS_PACKAGE_NAME);
					//	s.append(".");
					//	s.append(getTemplateParameterName(asTemplateParameter));
				}
			}
		}
		s.append(");\n");
	}

	protected void declareTypes(@NonNull List<@NonNull LinkedHashMap<org.eclipse.ocl.pivot.@NonNull Class, @NonNull LinkedHashMap<org.eclipse.ocl.pivot.@NonNull Class, @NonNull List<@NonNull Operation>>>> paginatedFragmentOperations, @NonNull List<@NonNull LinkedHashMap<org.eclipse.ocl.pivot.@NonNull Class, @NonNull List<@NonNull Property>>> paginatedFragmentProperties) {
		s.append("	/**\n");
		s.append("	 *	The type descriptors for each type.\n");
		s.append("	 */\n");
		s.append("	public static class " + AbstractGenModelHelper.TYPES_PACKAGE_NAME + " {\n");
		appendInitializationStart(AbstractGenModelHelper.TYPES_PACKAGE_NAME);
		s.append("\n");
		for (org.eclipse.ocl.pivot.@NonNull Class pClass : activeClassesSortedByName) {
			declareType(pClass);
		}
		s.append("\n");
		List<org.eclipse.ocl.pivot.@Nullable Class> activeClassesSortedByClassifierID = getAllClassesSortedByClassifierID(asPackage);
	/*	Collections.sort(activeClassesSortedByClassifierID, new Comparator<org.eclipse.ocl.pivot.@NonNull Class>()
			{
				@Override
				public int compare(org.eclipse.ocl.pivot.@NonNull Class o1, org.eclipse.ocl.pivot.@NonNull Class o2) {
					int i1 = ((EClassifier)o1.getESObject()).getClassifierID();
					int i2 = ((EClassifier)o2.getESObject()).getClassifierID();
					return i1 - i2;
				}
			}); */
		s.append("		/*\n");
		s.append("		 * AS Class indexed by EClassifier.getClassifierID().\n");
		s.append("		 */\n");
		s.append("		private static final ");
		s.appendClassReference(false, org.eclipse.ocl.pivot.Class.class);
		s.append(" " + atNonNull() + " [] eClassifierID2asClass = {");
		int index = 0;
		for (org.eclipse.ocl.pivot.@Nullable Class asClass : activeClassesSortedByClassifierID) {
		//	EClassifier eClassifier = (EClassifier) asClass.getESObject();
		//	int classifierID = eClassifier.getClassifierID();
		//	assert index == classifierID;
			if (index > 0) {
				s.append(",");
			}
			s.append("\n");
			s.append("			");
			s.append("/* " + index + " */ ");
			if (asClass != null) {
				asClass.accept(emitReferencedElement);
			}
			else {
				s.append("null");
			}
			index++;
		}
		s.append("\n");
		s.append("		};\n");
		s.append("\n");
		s.append("		/*\n");
		s.append("		 *	Install the type descriptors in the package descriptor.\n");
		s.append("		 */\n");
		s.append("		static {\n");
		s.append("			LIBRARY.initPackage(MODEL, PACKAGE, eClassifierID2asClass");
		Orphanage orphanage = standardLibrary.getOrphanage();
		for (int i = 0; true; i++) {
			NormalizedTemplateParameter normalizedTemplateParameter = Orphanage.basicGetNormalizedTemplateParameter(orphanage, i) ;
			if (normalizedTemplateParameter == null) {
				break;
			}
			s.append(", ");
			normalizedTemplateParameter.accept(emitTypeExpression);
		}
		s.append(");\n");
		for (org.eclipse.ocl.pivot.@NonNull Class asClass : activeClassesSortedByName) {
			if (asClass.getInstanceClassName() != null) {
				s.append("			");
				asClass.accept(emitReferencedElement);
				s.append(".setInstanceClassName(");
				s.appendString(asClass.getInstanceClassName());
				s.append(");\n");
			}
		}
		org.eclipse.ocl.pivot.Package extendedPackage = getExtendedPackage(asPackage);
		if (extendedPackage != null) {
			GenPackage genPackage = genModelHelper.basicGetGenPackage(extendedPackage);
			s.append("			LIBRARY.addExtension(");
			s.appendClassReference(null, getQualifiedTablesClassName(genPackage));
			s.append(".PACKAGE, PACKAGE);\n");
		}
		appendInitializationEnd(true);
		s.append("	}\n");
	}

	protected void declareTypeFragments() {
		s.append("	/**\n");
		s.append("	 *	The fragments for all base types in depth order: OclAny first, OclSelf last.\n");
		s.append("	 */\n");
		s.append("	public static class " + AbstractGenModelHelper.TYPE_FRAGMENTS_PACKAGE_NAME + " {\n");
		appendInitializationStart(AbstractGenModelHelper.TYPE_FRAGMENTS_PACKAGE_NAME);
		for (org.eclipse.ocl.pivot.@NonNull Class asClass : activeClassesSortedByName) {
			if ("Class".equals(asClass.getName())) {
				getClass();			// XXX
			}
			final Map<org.eclipse.ocl.pivot.@NonNull Class, @NonNull Integer> class2depth = new HashMap<>();
			int myDepth = getSuperClassDepth(class2depth, asClass);
			int[] classesPerDepth = new int[myDepth+1];
			for (int i = 0; i <= myDepth; i++) {
				classesPerDepth[i] = 0;
			}
			for (Integer aDepth : class2depth.values()) {
				classesPerDepth[aDepth]++;
			}
			int startIndex = 0;
			int[] startIndexesPerDepth = new int[myDepth+2];
			for (int i = 0; i <= myDepth; i++) {
				startIndexesPerDepth[i] = startIndex;
				startIndex += classesPerDepth[i];
			}
			startIndexesPerDepth[myDepth+1] = startIndex;


			List<org.eclipse.ocl.pivot.@NonNull Class> superClasses = new ArrayList<>(class2depth.keySet());
			Collections.sort(superClasses, new Comparator<org.eclipse.ocl.pivot.@NonNull Class>()
			{
				@Override
				public int compare(org.eclipse.ocl.pivot.@NonNull Class o1, org.eclipse.ocl.pivot.@NonNull Class o2) {
					Integer d1 = class2depth.get(o1);
					Integer d2 = class2depth.get(o2);
					assert (d1 != null) && (d2 != null);
					if (d1 != d2) {
						return d1.compareTo(d2);
					}
					String n1 = o1.getName();
					String n2 = o2.getName();
					return n1.compareTo(n2);
				}
			});
			s.append("\n");
			s.append("		private static final ");
			s.appendClassReference(true, FlatFragment.class);
			s.append(" " + atNonNull() + " [] ");
			asClass.accept(emitDeclaredName);
			s.append(" =\n");
			s.append("			{");
			boolean isFirst = true;
			for (/*@NonNull*/ Type asSuperClass : superClasses) {
				assert asSuperClass != null;
				if (!isFirst) {
					s.append(",");
				}
				s.append("\n");
				s.append("				" + AbstractGenModelHelper.FRAGMENTS_PACKAGE_NAME + ".");
				asClass.accept(emitDeclaredName);
				s.append("__");
				s.appendUnscopedTypeName(asSuperClass);
				s.append(" /* " + class2depth.get(asSuperClass) + " */");
				isFirst = false;
			}
			s.append("\n");
			s.append("			};\n");
			s.append("		private static final int " + atNonNull() + " [] _");
			asClass.accept(emitDeclaredName);
			s.append(" = { ");
			for (int i = 0; i <= myDepth; i++) {
				if (i > 0) {
					s.append(",");
				}
				s.append(Integer.toString(startIndexesPerDepth[i]));
			}
			s.append(" };\n");
		}
		s.append("\n");
		s.append("		/**\n");
		s.append("		 *	Install the fragment descriptors in the class descriptors.\n");
		s.append("		 */\n");
		s.append("		static {\n");
		for (org.eclipse.ocl.pivot.@NonNull Class asClass : activeClassesSortedByName) {
			if ("Class".equals(asClass.getName())) {
				getClass();			// XXX
			}
			Map<org.eclipse.ocl.pivot.@NonNull Class, @NonNull Integer> superClasses2depth = new HashMap<>();
			int classDepth = getSuperClassDepth(superClasses2depth, asClass);
			Map<org.eclipse.ocl.pivot.@NonNull Class, @NonNull Integer> transitiveSuperClasses2depth = new HashMap<>();
			for (Map.Entry<org.eclipse.ocl.pivot.@NonNull Class, @NonNull Integer> entry : superClasses2depth.entrySet()) {
				int superDepth = entry.getValue();
				if (superDepth == classDepth-1) {
					org.eclipse.ocl.pivot.@NonNull Class superClass = entry.getKey();
					getSuperClassDepth(transitiveSuperClasses2depth, superClass);
				//	transitiveSuperClasses2depth.remove(superClass);
				}
			}
			Set<org.eclipse.ocl.pivot.@NonNull Class> distantSuperClasses = new HashSet<>(superClasses2depth.keySet());
			distantSuperClasses.remove(asClass);
			distantSuperClasses.removeAll(transitiveSuperClasses2depth.keySet());



			s.append("			");
			asClass.accept(emitReferencedElement);
			s.append(".initFragments(");
			asClass.accept(emitDeclaredName);
			s.append(", _");
			asClass.accept(emitDeclaredName);
			if (distantSuperClasses.size() > 0) {
				Iterable<org.eclipse.ocl.pivot.@NonNull Class> sortedDistantSuperClasses = distantSuperClasses;
				if (distantSuperClasses.size() > 1) {
					List<org.eclipse.ocl.pivot.@NonNull Class> sortedDistantSuperClasses2 = new ArrayList<>(distantSuperClasses);
					Collections.sort(sortedDistantSuperClasses2, NameUtil.NAMEABLE_COMPARATOR);
					sortedDistantSuperClasses = sortedDistantSuperClasses2;
				}
				for (org.eclipse.ocl.pivot.@NonNull Class distantSuperClass : sortedDistantSuperClasses) {
					s.append(", ");
					distantSuperClass.accept(emitReferencedElement);
				}
			}
			s.append(");\n");
		}
		s.append("\n");
		appendInitializationEnd(true);
		s.append("	}\n");
	}

	protected void declareTypeParameters() {
		Map<@NonNull String, @NonNull TemplateParameter> name2templateParameter = new HashMap<>();
		for (org.eclipse.ocl.pivot.@NonNull Class asClass : activeClassesSortedByName) {
			@Nullable Iterable<@NonNull TemplateParameter> templateParameters1 = asClass.basicGetOwnedTemplateParameters();
			if (templateParameters1 != null) {
				declareTypeParameters(name2templateParameter, asClass);
			}
			for (@NonNull Operation asOperation : getMemberOperationsSortedBySignature(asClass)) {
				@Nullable Iterable<@NonNull TemplateParameter> templateParameters2 = asOperation.basicGetOwnedTemplateParameters();
				if (templateParameters2 != null) {
					declareTypeParameters(name2templateParameter, asOperation);
				}
			}
		}
		Orphanage orphanage = standardLibrary.getOrphanage();
		List<@NonNull NormalizedTemplateParameter> normalizedTemplateParameters = new ArrayList<>();
		NormalizedTemplateParameter normalizedTemplateParameter;
		while ((normalizedTemplateParameter = Orphanage.basicGetNormalizedTemplateParameter(orphanage, normalizedTemplateParameters.size())) != null) {
			normalizedTemplateParameters.add(normalizedTemplateParameter);
		}
		List<@NonNull String> names = new ArrayList<>(name2templateParameter.keySet());
		Collections.sort(names);
		s.append("	/**\n");
		s.append("	 *	The type parameters for templated types and operations.\n");
		s.append("	 */\n");
		s.append("	public static class " + AbstractGenModelHelper.TYPE_PARAMETERS_PACKAGE_NAME + " {\n");
		appendInitializationStart(AbstractGenModelHelper.TYPE_PARAMETERS_PACKAGE_NAME);
		if (normalizedTemplateParameters.size() > 0) {
			s.append("\n");
			for (@NonNull NormalizedTemplateParameter asNormalizedTemplateParameter : normalizedTemplateParameters) {
				s.append("		public static final ");
				s.appendClassReference(true, NormalizedTemplateParameter.class);
				s.append(" ");
				s.append(asNormalizedTemplateParameter.getName());
				s.append(" = LIBRARY.create");
				s.appendClassReference(null, NormalizedTemplateParameter.class);
				s.append("(");
				s.append(Integer.toString(asNormalizedTemplateParameter.getIndex()));
				s.append(", ");
				s.appendString(PivotUtil.getName(asNormalizedTemplateParameter));
				s.append(");\n");
			}
		}
		if (names.size() > 0) {
			s.append("\n");
			for (@NonNull String name : names) {
				TemplateParameter templateParameter = name2templateParameter.get(name);
				assert templateParameter != null;
				s.append("		private static final ");
				s.appendClassReference(true, TemplateParameter.class);
				s.append(" ");
				s.append(name);
				s.append(" = LIBRARY.create");
				s.appendClassReference(null, TemplateParameter.class);
				s.append("(");
				s.appendString(PivotUtil.getName(templateParameter));
				s.append(");\n");
			}
		}
		appendInitializationEnd(false);
		s.append("	}\n");
	}

	protected void declareTypeParameters(@NonNull Map<@NonNull String, @NonNull TemplateParameter> name2templateParameter, @NonNull TemplateableElement templateableElement) {
		Iterable<@NonNull TemplateParameter> asTemplateParameters = templateableElement.basicGetOwnedTemplateParameters();
		if (asTemplateParameters != null) {
			Orphanage orphanage = standardLibrary.getOrphanage();
			for (@NonNull TemplateParameter asTemplateParameter : asTemplateParameters) {
				Orphanage.getNormalizedTemplateParameter(orphanage, asTemplateParameter/*.getTemplateParameterId().getIndex()*/);
				String baseName = getTemplateParameterNameCandidate(asTemplateParameter);
				String name = baseName;
				int disambiguator = 0;
				while (name2templateParameter.containsKey(name)) {
					name = baseName + "_" + disambiguator++;
				}
				name2templateParameter.put(name, asTemplateParameter);
				templateParameter2name.put(asTemplateParameter, name);
			}
		}
	}

	protected String deresolveFileName(@Nullable String uri) {
		if (uri != null) {
			String modelProjectDirectory = genPackage.getGenModel().getModelProjectDirectory();
			int index = uri.indexOf(modelProjectDirectory);
			if (index >= 0) {
				uri = uri.substring(index);
			}
		}
		return uri;
	}

	public @NonNull String generateTablesClass(@Nullable String constants) {
		String tablesClassName = getTablesClassName();
		LinkedHashMap<org.eclipse.ocl.pivot.@NonNull Class, @NonNull LinkedHashMap<org.eclipse.ocl.pivot.@NonNull Class, @NonNull List<@NonNull Operation>>> fragmentOperations = computeFragmentOperations();
		LinkedHashMap<org.eclipse.ocl.pivot.@NonNull Class, @NonNull List<@NonNull Property>> fragmentProperties = computeFragmentProperties();
		List<@NonNull LinkedHashMap<org.eclipse.ocl.pivot.@NonNull Class, @NonNull LinkedHashMap<org.eclipse.ocl.pivot.@NonNull Class, @NonNull List<@NonNull Operation>>>> paginatedFragmentOperations = paginateFragmentOperations(fragmentOperations);
		List<@NonNull LinkedHashMap<org.eclipse.ocl.pivot.@NonNull Class, @NonNull List<@NonNull Property>>> paginatedFragmentProperties = paginateFragmentProperties(fragmentProperties);
		s.append("/**\n");
		s.append(" * " + tablesClassName + " provides the dispatch tables for the " + asPackage.getName() + " for use by the OCL dispatcher.\n");
		s.append(" *\n");
		s.append(" * In order to ensure correct static initialization, a top level class element must be accessed\n");
		s.append(" * before any nested class element. Therefore an access to PACKAGE.getClass() is recommended.\n");
		s.append(" */\n");
		//		s.append("@SuppressWarnings(\"nls\")\n");
		emitReferencedElement.setTablesClassPath(getTablesPackageName() + "." + tablesClassName);
		s.append("public class " + tablesClassName + " extends ");
		s.appendClassReference(null, AbstractTables.class);
		s.append("\n");
		s.append("{\n");
		s.append("	static {\n");
		//		s.append("		System.out.println(\"" + getTablesClassName() + " Start\");\n");
		s.append("		Init.initStart();\n");
		s.append("	}\n");
		s.append("\n");
		s.append("	/**\n");
		s.append("	 *	The overall library of all packages and types.\n");
		s.append("	 */\n");
		s.append("	public static final ");
		s.appendClassReference(true, PartialStandardLibrary.class);
		s.append(" LIBRARY = ");
		if (hasSharedLibrary()) {
			s.appendClassReference(null, getSharedLibrary());
			s.append(".LIBRARY");
		}
		else {
			s.append("new ");
			s.appendClassReference(null, PartialStandardLibrary.class);
			s.append("()");
		}
		s.append(";\n");
		s.append("\n");
		s.append("	/**\n");
		s.append("	 *	The AS package for the " + getGenPackagePrefix() + "Package.eINSTANCE EPackage.\n");
		s.append("	 */\n");
		s.append("	public static final ");
		s.appendClassReference(true, org.eclipse.ocl.pivot.Package.class);
		s.append(" PACKAGE = LIBRARY.createPackage(" + getGenPackagePrefix() + "Package.eINSTANCE);\n");
		s.append("\n");
		s.append("	/**\n");
		s.append("	 *	The AS model for the AS package and its additional orphans.\n");
		s.append("	 */\n");
		s.append("	public static final ");
		s.appendClassReference(true, BuiltInModel.class);
		s.append(" MODEL = LIBRARY.createModel(PACKAGE);\n");
		s.append("\n");
		s.append("	/**\n");
		s.append("	 *	The EMF Resource containing the AS model, its AS package and its additional orphans.\n");
		s.append("	 */\n");
		s.append("	public static final ");
		s.appendClassReference(true, Resource.class);
		s.append(" RESOURCE = LIBRARY.createResource(MODEL);\n");
		s.append("\n");
		s.append("	/**\n");
		s.append("	 * A <code>Descriptor</code> may be used by the {@link BuiltInASResourceFactory.Registry}\n");
		s.append("	 * to defer loading of a built-in model until needed.\n");
		s.append("	 *\n");
		s.append("	 * @since 7.0\n");
		s.append("	 */\n");
		s.append("	public static class Descriptor implements ");
		s.appendClassReference(null, CompletePackageIdRegistryReader.Descriptor.class);
		s.append("\n");
		s.append("	{\n");
		s.append("		@Override\n");
		s.append("		public ");
		s.appendClassReference(true, Model.class);
		s.append(" getModel() {\n");
		s.append("			return MODEL;\n");
		s.append("		}\n");
		s.append("	}\n");

		if (constants != null) {
			s.append("\n");
			appendConstants(constants);
		}

		precedingPackageName = getTablesClassName();
		s.append("\n");
		declareTypeParameters();
		s.append("\n");
		declareTypes(paginatedFragmentOperations, paginatedFragmentProperties);
		s.append("\n");
		declareFragments();
		s.append("\n");
		declareParameterLists();
		declareConstraints();
		declarePrecedences();
		s.append("\n");
		boolean hasPostInit = declareOperations();
		s.append("\n");
		declareProperties();
		s.append("\n");
		declareTypeFragments();
		s.append("\n");
		declareFragmentOperations(paginatedFragmentOperations);
		//		s.append("\n");
		declareFragmentProperties(paginatedFragmentProperties);
		//		s.append("\n");
		declareEnumerationLiterals();
		s.append("\n");
		declareInit(hasPostInit);
		s.append("\n");
		s.append("	static {\n");
		s.append("		Init.initEnd();\n");
		//		s.append("		System.out.println(\"" + getTablesClassName() + " End\");\n");
		s.append("	}\n");
		s.append("\n");
		s.append("	/*\n");
		s.append("	 * Force initialization of outer fields. Inner fields are lazily initialized.\n");
		s.append("	 */\n");
		s.append("	public static void init() {\n");
		s.append("		new " + tablesClassName + "();\n");
		s.append("	}\n");
		s.append("\n");
		s.append("	private " + tablesClassName + "() {\n");
		s.append("		super(" + getGenPackagePrefix() + "Package.eNS_URI);\n");
		s.append("	}\n");
		declareAllInstances();
		declareImplicitOpposites();
		if (tablesPostamble != null) {
			s.append(tablesPostamble);
		}
		s.append("}\n");
		emitReferencedElement.setTablesClassPath(null);
		return s.toString();
	}

	protected String getGenPackagePrefix() {
		return genPackage.getPrefix();
	}

	@SuppressWarnings("null")
	protected @NonNull EClass getEcoreExecutorClass(org.eclipse.ocl.pivot.@NonNull Class asClass) {
		if (asClass instanceof AnyType) {
			return PivotPackage.Literals.ANY_TYPE;
		}
		else if (asClass instanceof IterableType) {
			if (asClass instanceof BagType) {
				return PivotPackage.Literals.BAG_TYPE;
			}
			else if (asClass instanceof MapType) {
				return PivotPackage.Literals.MAP_TYPE;
			}
			else if (asClass instanceof OrderedSetType) {
				return PivotPackage.Literals.ORDERED_SET_TYPE;
			}
			else if (asClass instanceof SequenceType) {
				return PivotPackage.Literals.SEQUENCE_TYPE;
			}
			else if (asClass instanceof SetType) {
				return PivotPackage.Literals.SET_TYPE;
			}
			else {
				return PivotPackage.Literals.COLLECTION_TYPE;
			}
		}
		else if (asClass instanceof EntryType) {
			return PivotPackage.Literals.ENTRY_TYPE;
		}
		else if (asClass instanceof Enumeration) {
			return PivotPackage.Literals.ENUMERATION;
		}
		else if (asClass instanceof InvalidType) {
			return PivotPackage.Literals.INVALID_TYPE;
		}
		else if (asClass instanceof PrimitiveType) {
			if (asClass instanceof BooleanType) {
				return PivotPackage.Literals.BOOLEAN_TYPE;
			}
			else {
				return PivotPackage.Literals.PRIMITIVE_TYPE;
			}
		}
		else if (asClass instanceof SelfType) {
			return PivotPackage.Literals.SELF_TYPE;
		}
		else if (asClass instanceof VoidType) {
			return PivotPackage.Literals.VOID_TYPE;
		}
		return PivotPackage.Literals.CLASS;
	}

	private @NonNull Iterable<@NonNull Parameter> getIteratorsAndAccumulator(@NonNull Iteration iteration) {
		Iterable<@NonNull Parameter> ownedIterators = PivotUtil.getOwnedIterators(iteration);
		Parameter ownedAccumulator = iteration.getOwnedAccumulator();
		if (ownedAccumulator == null) {
			return ownedIterators;
		}
		else {
			List<@NonNull Parameter> list = Lists.newArrayList(ownedIterators);
			list.add(ownedAccumulator);
			return list;
		}
	}

	public @NonNull String getTablesClassName() {
		return getTablesClassName(genPackage);
	}

	protected String getTablesPackageName() {
		return genPackage.getReflectionPackageName();
	}

	private boolean isNestedSpecialization(@NonNull TemplateableElement asType) {
		List<@NonNull TemplateArgument> asTemplateArguments = asType.basicGetOwnedTemplateArguments();
		if (asTemplateArguments != null) {
			for (TemplateArgument asSubstitution : asTemplateArguments) {
				Type asActual = asSubstitution.getActual();
				if (asActual instanceof TupleType) {
					for (Property asProperty : ((TupleType)asActual).getOwnedProperties()) {
						Type asType2 = asProperty.getType();
						if (asType2 instanceof TemplateParameter) {
							return true;
						}
						if ((asType2 instanceof TemplateableElement) && isNestedSpecialization2((TemplateableElement)asType2)) {
							return true;
						}
					}
				}
				if ((asActual instanceof TemplateableElement) && isNestedSpecialization2((TemplateableElement)asActual)) {
					return true;
				}
			}
		}
		return false;
	}

	private boolean isNestedSpecialization2(@NonNull TemplateableElement asType) {
		List<@NonNull TemplateArgument> asTemplateArguments = asType.basicGetOwnedTemplateArguments();
		if (asTemplateArguments != null) {
			for (TemplateArgument asTemplateArgument : asTemplateArguments) {
				Type asActual = asTemplateArgument.getActual();
				if (asActual instanceof TemplateParameter) {
					return true;
				}
				if ((asActual instanceof TemplateableElement) && isNestedSpecialization2((TemplateableElement)asActual)) {
					return true;
				}
			}
		}
		return false;
	}

	protected @NonNull List<@NonNull LinkedHashMap<org.eclipse.ocl.pivot.@NonNull Class, @NonNull LinkedHashMap<org.eclipse.ocl.pivot.@NonNull Class, @NonNull List<@NonNull Operation>>>> paginateFragmentOperations(@NonNull LinkedHashMap<org.eclipse.ocl.pivot.@NonNull Class, @NonNull LinkedHashMap<org.eclipse.ocl.pivot.@NonNull Class, @NonNull List<@NonNull Operation>>> fragmentOperations) {
		List<@NonNull LinkedHashMap<org.eclipse.ocl.pivot.@NonNull Class, @NonNull LinkedHashMap<org.eclipse.ocl.pivot.@NonNull Class, @NonNull List<@NonNull Operation>>>> paginatedFragmentOperations = new ArrayList<>();
		LinkedHashMap<org.eclipse.ocl.pivot.@NonNull Class, @NonNull LinkedHashMap<org.eclipse.ocl.pivot.@NonNull Class, @NonNull List<@NonNull Operation>>> pageOfFragmentOperations = null;
		int size = 0;
		for (org.eclipse.ocl.pivot.@NonNull Class pClass : fragmentOperations.keySet()) {
			LinkedHashMap<org.eclipse.ocl.pivot.@NonNull Class, @NonNull List<@NonNull Operation>> line = fragmentOperations.get(pClass);
			assert line != null;
			int lineSize = 0;
			for (List<@NonNull Operation> operations : line.values()) {
				lineSize += operations.size();
			}
			if ((pageOfFragmentOperations == null) || size+lineSize > 4000) {
				pageOfFragmentOperations = new LinkedHashMap<>();
				size = 0;
				paginatedFragmentOperations.add(pageOfFragmentOperations);
			}
			pageOfFragmentOperations.put(pClass, line);
			size += lineSize;
		}
		return paginatedFragmentOperations;
	}

	protected @NonNull List<@NonNull LinkedHashMap<org.eclipse.ocl.pivot.@NonNull Class, @NonNull List<@NonNull Property>>> paginateFragmentProperties(@NonNull LinkedHashMap<org.eclipse.ocl.pivot.@NonNull Class, @NonNull List<@NonNull Property>> fragmentProperties) {
		List<@NonNull LinkedHashMap<org.eclipse.ocl.pivot.@NonNull Class, @NonNull List<@NonNull Property>>> paginatedFragmentProperties = new ArrayList<>();
		LinkedHashMap<org.eclipse.ocl.pivot.@NonNull Class, @NonNull List<@NonNull Property>> pageOfFragmentProperties = null;
		int size = 0;
		for (org.eclipse.ocl.pivot.@NonNull Class pClass : fragmentProperties.keySet()) {
			List<@NonNull Property> line = fragmentProperties.get(pClass);
			assert line != null;
			int lineSize = line.size();
			if ((pageOfFragmentProperties == null) || size+lineSize > 4000) {
				pageOfFragmentProperties = new LinkedHashMap<>();
				size = 0;
				paginatedFragmentProperties.add(pageOfFragmentProperties);
			}
			pageOfFragmentProperties.put(pClass, line);
			size += lineSize;
		}
		return paginatedFragmentProperties;
	}

	@Override
	public @NonNull String toString() {
		String tablesPackageName = getTablesPackageName();
		int tablesPackageNameLength = tablesPackageName.length();
		String copyright = genPackage.getCopyright(" * ");
		StringBuilder s1 = new StringBuilder();
		s1.append("/*******************************************************************************\n");
		if (copyright != null) {
			String copyrightText = " * " + copyright.replace("\r", "") + "\n";
			s1.append(copyrightText.replaceAll("\\s+\\n", "\n"));
		}
		s1.append(" *************************************************************************\n");
		s1.append(" * This code is 100% auto-generated\n");
		s1.append(" * from:\n");
		for (org.eclipse.ocl.pivot.@NonNull Package asPackage : completeModel.getPartialPackages(asPackage)) {
			EObject eRoot = asPackage.eContainer();
			if (eRoot instanceof Model) {
				s1.append(" *   " + deresolveFileName(((Model)eRoot).getExternalURI()) + "\n");
			}
		}
		s1.append(" * using:\n");
		s1.append(" *   " + deresolveFileName(genPackage.eResource().getURI().toString()) + "\n");
		s1.append(" *   " + getClass().getName() + "\n");
		s1.append(" *\n");
		s1.append(" * Do not edit it.\n");
		s1.append(" *******************************************************************************/\n");

		s1.append("package ");
		s1.append(tablesPackageName);
		s1.append(";\n");

		s1.append("\n");
		for (@NonNull String classReference : s.getClassReferences()) {
			if (classReference.startsWith(tablesPackageName) && (classReference.indexOf('.', tablesPackageNameLength+1) < 0)) {
				s1.append("// ");
			}
			s1.append("import ");
			s1.append(classReference);
			s1.append(";\n");
		}
		s1.append("\n");
		s1.append(s.toString());
		return s1.toString();
	}

	private boolean usesOperationTemplateParameter(@NonNull Iterable<@NonNull Parameter >parameters) {
		for (@NonNull Parameter parameter : parameters) {
			if (usesOperationTemplateParameter(PivotUtil.getType(parameter))) {
				return true;
			}
		}
		return false;
	}

	private boolean usesOperationTemplateParameter(@NonNull Type type) {
		if (type instanceof TemplateableElement) {
			List<@NonNull TemplateArgument> asTemplateArguments = ((TemplateableElement)type).basicGetOwnedTemplateArguments();
			if (asTemplateArguments != null) {
				for (@NonNull TemplateArgument asTemplateArgument : asTemplateArguments) {
					Type actual = PivotUtil.getActual(asTemplateArgument);
					if (actual instanceof TemplateParameter) {
						if (PivotUtil.basicGetContainingOperation(actual) != null) {
							return true;
						}
					}
					if (usesOperationTemplateParameter(actual)) {
						return true;
					}
				}
			}
		}
		return false;
	}
}
