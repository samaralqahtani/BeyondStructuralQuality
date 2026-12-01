public void toggleNamespaces(boolean flag) {
	Map<Term, Substitution> namespaceSubstitutions = createNamespaceSubstitutions(flag);

	for (int i = moduleList.size() - 1; i >= 0; i--) {
		Module module = moduleList.get(i);
		Substitution combined = createCombinedNamespaceSubstitution(
				module, namespaceSubstitutions);
		module.substitute(combined);
	}
}

private Map<Term, Substitution> createNamespaceSubstitutions(boolean enabled) {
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

private Substitution createCombinedNamespaceSubstitution(
		Module module,
		Map<Term, Substitution> namespaceSubstitutions) {
	Substitution combined = new Substitution(true);

	for (Entry namespace : getNamespaceEntries(module.getName())) {
		addNamespaceSubstitution(
				module, namespace, combined, namespaceSubstitutions);
	}

	return combined;
}

private Collection<Entry> getNamespaceEntries(Term moduleName) {
	Collection<Entry> namespaces = new ArrayList<>();
	namespaces.addAll(
			getMatchingEntries(moduleName, Term.sym("#namespace"), null));
	namespaces.addAll(
			getMatchingEntries(moduleName, Term.sym("#nms"), null));
	return namespaces;
}

private void addNamespaceSubstitution(
		Module module,
		Entry namespace,
		Substitution combined,
		Map<Term, Substitution> namespaceSubstitutions) {
	Term namespaceValue = namespace.getValue();

	if (namespaceValue instanceof TupleTerm) {
		addTupleNamespace(module, namespaceValue, combined);
		return;
	}

	if (namespaceValue instanceof SymbolicTerm) {
		addDeprecatedNamespace(
				module, namespace, combined, namespaceSubstitutions);
		return;
	}

	addResolvedNamespace(module, namespace, combined);
}

private void addTupleNamespace(
		Module module,
		Term namespaceTerm,
		Substitution combined) {
	Term namespaceName = namespaceTerm.get(0);
	Term namespaceTable = resolveReference(namespaceTerm.get(1).asRef());
	Substitution namespaceSubstitution = new Substitution();

	for (Term entry : namespaceTable.asCollection()) {
		namespaceSubstitution.add(entry.get(namespaceName), entry.get(0));
	}

	if (!combined.add(namespaceSubstitution)) {
		System.err.println("Namespace term: " + namespaceTerm);
		System.err.println("Substitution before: " + combined);
		System.err.println("Substitution failed: " + namespaceSubstitution);
		throw new IllegalStateException(
				"Name space conflict in module: " + module.getName()
						+ "\nConsider using #req instead of #namespace and use references.");
	}
}

private void addDeprecatedNamespace(
		Module module,
		Entry namespace,
		Substitution combined,
		Map<Term, Substitution> namespaceSubstitutions) {
	System.out.println(
			"[Warning] Deprecated #nms/#namespace usage: " + namespace
					+ ". Use (reference to) set of key-values instead.");

	Term namespaceModule = resolveModuleAlias(
			module.getName(), namespace.getName());
	Substitution namespaceSubstitution =
			namespaceSubstitutions.get(namespaceModule);

	if (!combined.add(namespaceSubstitution)) {
		System.err.println(namespaceSubstitutions);
		System.err.println(namespace);
		System.err.println(combined);
		System.err.println(namespaceModule);
		System.err.println(namespaceSubstitution);
		throw new IllegalStateException(
				"Name space conflict in module: " + module.getName()
						+ "\nConsider using #req instead of #namespace and use references.");
	}
}

private void addResolvedNamespace(
		Module module,
		Entry namespace,
		Substitution combined) {
	Term resolvedNamespace = namespace.getValue().resolve(this);
	Substitution namespaceSubstitution =
			new Substitution(resolvedNamespace);

	if (!combined.add(namespaceSubstitution)) {
		System.err.println(namespace);
		System.err.println(combined);
		throw new IllegalStateException(
				"Name space " + namespace.getName()
						+ " creates conflict in module: " + module.getName()
						+ "\nConsider using #req instead of #namespace and use references or use a different namespace.");
	}
}