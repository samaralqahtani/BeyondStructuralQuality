public void toggleNamespaces(boolean flag) {
	Map<Term, Substitution> moduleSubstitutions =
			createModuleNamespaceSubstitutions(flag);

	for (int i = moduleList.size() - 1; i >= 0; i--) {
		applyNamespaces(moduleList.get(i), moduleSubstitutions);
	}
}

private Map<Term, Substitution> createModuleNamespaceSubstitutions(boolean enabled) {
	Map<Term, Substitution> substitutions = new HashMap<>();

	for (int i = moduleList.size() - 1; i >= 0; i--) {
		Module module = moduleList.get(i);
		substitutions.put(
				module.getName(),
				getNamespaceSubstitution(module, enabled));
	}

	return substitutions;
}

private Substitution getNamespaceSubstitution(Module module, boolean enabled) {
	Substitution substitution = module.getNamespaceSubstitution();
	return enabled ? substitution : substitution.inverse();
}

private void applyNamespaces(
		Module module,
		Map<Term, Substitution> moduleSubstitutions) {
	Substitution combined = new Substitution(true);

	applyNamespaceEntries(
			module,
			getMatchingEntries(module.getName(), Term.sym("#namespace"), null),
			combined,
			moduleSubstitutions);
	applyNamespaceEntries(
			module,
			getMatchingEntries(module.getName(), Term.sym("#nms"), null),
			combined,
			moduleSubstitutions);

	module.substitute(combined);
}

private void applyNamespaceEntries(
		Module module,
		Collection<Entry> entries,
		Substitution combined,
		Map<Term, Substitution> moduleSubstitutions) {
	for (Entry entry : entries) {
		applyNamespace(module, entry, combined, moduleSubstitutions);
	}
}

private void applyNamespace(
		Module module,
		Entry namespace,
		Substitution combined,
		Map<Term, Substitution> moduleSubstitutions) {
	Term value = namespace.getValue();

	if (isTupleNamespace(value)) {
		applyTupleNamespace(module, value, combined);
		return;
	}
	if (isSymbolicNamespace(value)) {
		applyDeprecatedNamespace(
				module, namespace, combined, moduleSubstitutions);
		return;
	}
	applyResolvedNamespace(module, namespace, value, combined);
}

private boolean isTupleNamespace(Term value) {
	return value instanceof TupleTerm;
}

private boolean isSymbolicNamespace(Term value) {
	return value instanceof SymbolicTerm;
}

private void applyTupleNamespace(
		Module module,
		Term namespaceTerm,
		Substitution combined) {
	Substitution namespaceSubstitution =
			createTupleNamespaceSubstitution(namespaceTerm);

	if (combined.add(namespaceSubstitution)) {
		return;
	}

	System.err.println("Namespace term: " + namespaceTerm);
	System.err.println("Substitution before: " + combined);
	System.err.println("Substitution failed: " + namespaceSubstitution);
	throwModuleNamespaceConflict(module);
}

private Substitution createTupleNamespaceSubstitution(Term namespaceTerm) {
	Term namespaceName = namespaceTerm.get(0);
	Term namespaceTable =
			resolveReference(namespaceTerm.get(1).asRef());
	Substitution substitution = new Substitution();

	for (Term entry : namespaceTable.asCollection()) {
		substitution.add(entry.get(namespaceName), entry.get(0));
	}

	return substitution;
}

private void applyDeprecatedNamespace(
		Module module,
		Entry namespace,
		Substitution combined,
		Map<Term, Substitution> moduleSubstitutions) {
	System.out.println(
			"[Warning] Deprecated #nms/#namespace usage: "
					+ namespace
					+ ". Use (reference to) set of key-values instead.");

	Term namespaceModule =
			resolveModuleAlias(module.getName(), namespace.getName());
	Substitution namespaceSubstitution =
			moduleSubstitutions.get(namespaceModule);

	if (combined.add(namespaceSubstitution)) {
		return;
	}

	System.err.println(moduleSubstitutions);
	System.err.println(namespace);
	System.err.println(combined);
	System.err.println(namespaceModule);
	System.err.println(namespaceSubstitution);
	throwModuleNamespaceConflict(module);
}

private void applyResolvedNamespace(
		Module module,
		Entry namespace,
		Term value,
		Substitution combined) {
	Substitution namespaceSubstitution =
			new Substitution(value.resolve(this));

	if (combined.add(namespaceSubstitution)) {
		return;
	}

	System.err.println(namespace);
	System.err.println(combined);
	throw new IllegalStateException(
			"Name space " + namespace.getName()
					+ " creates conflict in module: " + module.getName()
					+ "\nConsider using #req instead of #namespace and use "
					+ "references or use a different namespace.");
}

private void throwModuleNamespaceConflict(Module module) {
	throw new IllegalStateException(
			"Name space conflict in module: " + module.getName()
					+ "\nConsider using #req instead of #namespace and use references.");
}