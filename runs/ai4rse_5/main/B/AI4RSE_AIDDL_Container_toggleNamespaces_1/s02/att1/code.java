public void toggleNamespaces(boolean flag) {
	Map<Term, Substitution> moduleSubstitutions = createModuleSubstitutions(flag);

	for (int i = moduleList.size() - 1; i >= 0; i--) {
		Module module = moduleList.get(i);
		module.substitute(createNamespaceSubstitution(module, moduleSubstitutions));
	}
}

private Map<Term, Substitution> createModuleSubstitutions(boolean enableNamespaces) {
	Map<Term, Substitution> substitutions = new HashMap<>();

	for (int i = moduleList.size() - 1; i >= 0; i--) {
		Module module = moduleList.get(i);
		Substitution substitution = module.getNamespaceSubstitution();
		substitutions.put(
				module.getName(),
				enableNamespaces ? substitution : substitution.inverse());
	}

	return substitutions;
}

private Substitution createNamespaceSubstitution(
		Module module,
		Map<Term, Substitution> moduleSubstitutions) {
	Substitution result = new Substitution(true);

	for (Entry namespace : getNamespaceEntries(module)) {
		addNamespaceSubstitution(result, namespace, module, moduleSubstitutions);
	}

	return result;
}

private Collection<Entry> getNamespaceEntries(Module module) {
	Collection<Entry> namespaces = new ArrayList<>();
	namespaces.addAll(getMatchingEntries(
			module.getName(), Term.sym("#namespace"), null));
	namespaces.addAll(getMatchingEntries(
			module.getName(), Term.sym("#nms"), null));
	return namespaces;
}

private void addNamespaceSubstitution(
		Substitution target,
		Entry namespace,
		Module module,
		Map<Term, Substitution> moduleSubstitutions) {
	Term namespaceTerm = namespace.getValue();

	if (namespaceTerm instanceof TupleTerm) {
		addTupleNamespace(target, namespaceTerm, module);
		return;
	}

	if (namespaceTerm instanceof SymbolicTerm) {
		addDeprecatedNamespace(target, namespace, module, moduleSubstitutions);
		return;
	}

	addResolvedNamespace(target, namespace, module);
}

private void addTupleNamespace(
		Substitution target,
		Term namespaceTerm,
		Module module) {
	Term namespaceName = namespaceTerm.get(0);
	Term namespaceTable = resolveReference(namespaceTerm.get(1).asRef());
	Substitution namespaceSubstitution = new Substitution();

	for (Term entry : namespaceTable.asCollection()) {
		namespaceSubstitution.add(entry.get(namespaceName), entry.get(0));
	}

	if (!target.add(namespaceSubstitution)) {
		System.err.println("Namespace term: " + namespaceTerm);
		System.err.println("Substitution before: " + target);
		System.err.println("Substitution failed: " + namespaceSubstitution);
		throw namespaceConflict(module);
	}
}

private void addDeprecatedNamespace(
		Substitution target,
		Entry namespace,
		Module module,
		Map<Term, Substitution> moduleSubstitutions) {
	System.out.println(
			"[Warning] Deprecated #nms/#namespace usage: " + namespace
					+ ". Use (reference to) set of key-values instead.");

	Term namespaceModule = resolveModuleAlias(
			module.getName(), namespace.getName());
	Substitution namespaceSubstitution = moduleSubstitutions.get(namespaceModule);

	if (!target.add(namespaceSubstitution)) {
		System.err.println(moduleSubstitutions);
		System.err.println(namespace);
		System.err.println(target);
		System.err.println(namespaceModule);
		System.err.println(namespaceSubstitution);
		throw namespaceConflict(module);
	}
}

private void addResolvedNamespace(
		Substitution target,
		Entry namespace,
		Module module) {
	Term resolvedNamespace = namespace.getValue().resolve(this);
	Substitution namespaceSubstitution = new Substitution(resolvedNamespace);

	if (!target.add(namespaceSubstitution)) {
		System.err.println(namespace);
		System.err.println(target);
		throw new IllegalStateException(
				"Name space " + namespace.getName()
						+ " creates conflict in module: " + module.getName()
						+ "\nConsider using #req instead of #namespace and use "
						+ "references or use a different namespace.");
	}
}

private IllegalStateException namespaceConflict(Module module) {
	return new IllegalStateException(
			"Name space conflict in module: " + module.getName()
					+ "\nConsider using #req instead of #namespace and use references.");
}