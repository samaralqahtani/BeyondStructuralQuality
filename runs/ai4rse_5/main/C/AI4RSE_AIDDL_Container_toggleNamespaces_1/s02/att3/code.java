public void toggleNamespaces(boolean flag) {
	Map<Term, Substitution> substitutions = collectNamespaceSubstitutions(flag);

	for (int i = moduleList.size() - 1; i >= 0; i--) {
		applyNamespaces(moduleList.get(i), substitutions);
	}
}

private Map<Term, Substitution> collectNamespaceSubstitutions(boolean enabled) {
	Map<Term, Substitution> substitutions = new HashMap<>();

	for (int i = moduleList.size() - 1; i >= 0; i--) {
		Module module = moduleList.get(i);
		Substitution substitution = module.getNamespaceSubstitution();
		substitutions.put(
				module.getName(),
				enabled ? substitution : substitution.inverse());
	}

	return substitutions;
}

private void applyNamespaces(
		Module module,
		Map<Term, Substitution> moduleSubstitutions) {
	Substitution combined = new Substitution(true);

	addNamespaces(module, "#namespace", combined, moduleSubstitutions);
	addNamespaces(module, "#nms", combined, moduleSubstitutions);

	module.substitute(combined);
}

private void addNamespaces(
		Module module,
		String namespaceType,
		Substitution combined,
		Map<Term, Substitution> moduleSubstitutions) {
	Collection<Entry> namespaces = getMatchingEntries(
			module.getName(), Term.sym(namespaceType), null);

	for (Entry namespace : namespaces) {
		addNamespace(module, namespace, combined, moduleSubstitutions);
	}
}

private void addNamespace(
		Module module,
		Entry namespace,
		Substitution combined,
		Map<Term, Substitution> moduleSubstitutions) {
	Term namespaceTerm = namespace.getValue();

	if (namespaceTerm instanceof TupleTerm) {
		addTupleNamespace(module, namespaceTerm, combined);
	} else if (namespaceTerm instanceof SymbolicTerm) {
		addDeprecatedNamespace(
				module, namespace, combined, moduleSubstitutions);
	} else {
		addResolvedNamespace(module, namespace, namespaceTerm, combined);
	}
}

private void addTupleNamespace(
		Module module,
		Term namespaceTerm,
		Substitution combined) {
	Term namespaceName = namespaceTerm.get(0);
	Term namespaceTable = resolveReference(namespaceTerm.get(1).asRef());
	Substitution substitution = new Substitution();

	for (Term entry : namespaceTable.asCollection()) {
		substitution.add(entry.get(namespaceName), entry.get(0));
	}

	if (!combined.add(substitution)) {
		System.err.println("Namespace term: " + namespaceTerm);
		System.err.println("Substitution before: " + combined);
		System.err.println("Substitution failed: " + substitution);
		throw namespaceConflict(module);
	}
}

private void addDeprecatedNamespace(
		Module module,
		Entry namespace,
		Substitution combined,
		Map<Term, Substitution> moduleSubstitutions) {
	System.out.println(
			"[Warning] Deprecated #nms/#namespace usage: "
					+ namespace
					+ ". Use (reference to) set of key-values instead.");

	Term namespaceModule = resolveModuleAlias(
			module.getName(), namespace.getName());
	Substitution substitution = moduleSubstitutions.get(namespaceModule);

	if (!combined.add(substitution)) {
		System.err.println(moduleSubstitutions);
		System.err.println(namespace);
		System.err.println(combined);
		System.err.println(namespaceModule);
		System.err.println(substitution);
		throw namespaceConflict(module);
	}
}

private void addResolvedNamespace(
		Module module,
		Entry namespace,
		Term namespaceTerm,
		Substitution combined) {
	Substitution substitution =
			new Substitution(namespaceTerm.resolve(this));

	if (!combined.add(substitution)) {
		System.err.println(namespace);
		System.err.println(combined);
		throw new IllegalStateException(
				"Name space " + namespace.getName()
						+ " creates conflict in module: " + module.getName()
						+ "\nConsider using #req instead of #namespace "
						+ "and use references or use a different namespace.");
	}
}

private IllegalStateException namespaceConflict(Module module) {
	return new IllegalStateException(
			"Name space conflict in module: " + module.getName()
					+ "\nConsider using #req instead of #namespace "
					+ "and use references.");
}