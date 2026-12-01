public void toggleNamespaces(boolean flag) {
	List<Module> modulesInReverseOrder = new ArrayList<Module>(moduleList);
	Collections.reverse(modulesInReverseOrder);

	final Map<Term, Substitution> moduleSubstitutions =
			createModuleSubstitutions(modulesInReverseOrder, flag);

	modulesInReverseOrder.forEach(module ->
			module.substitute(createNamespaceSubstitution(
					module, moduleSubstitutions)));
}

private Map<Term, Substitution> createModuleSubstitutions(
		List<Module> modules,
		boolean namespacesEnabled) {
	final Map<Term, Substitution> substitutions =
			new HashMap<Term, Substitution>();

	modules.forEach(module -> substitutions.put(
			module.getName(),
			selectNamespaceSubstitution(module, namespacesEnabled)));

	return substitutions;
}

private Substitution selectNamespaceSubstitution(
		Module module,
		boolean namespacesEnabled) {
	Substitution substitution = module.getNamespaceSubstitution();
	return namespacesEnabled ? substitution : substitution.inverse();
}

private Substitution createNamespaceSubstitution(
		Module module,
		Map<Term, Substitution> moduleSubstitutions) {
	final Substitution result = new Substitution(true);

	getNamespaceEntries(module).forEach(namespace ->
			addNamespace(
					result,
					namespace,
					module,
					moduleSubstitutions));

	return result;
}

private Collection<Entry> getNamespaceEntries(Module module) {
	Collection<Entry> namespaces = new ArrayList<Entry>();
	namespaces.addAll(getMatchingEntries(
			module.getName(), Term.sym("#namespace"), null));
	namespaces.addAll(getMatchingEntries(
			module.getName(), Term.sym("#nms"), null));
	return namespaces;
}

private void addNamespace(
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
		addDeprecatedNamespace(
				target, namespace, module, moduleSubstitutions);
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
	final Substitution namespaceSubstitution = new Substitution();

	namespaceTable.asCollection().forEach(entry ->
			namespaceSubstitution.add(
					entry.get(namespaceName),
					entry.get(0)));

	addOrThrow(
			target,
			namespaceSubstitution,
			namespaceConflict(module),
			"Namespace term: " + namespaceTerm,
			"Substitution before: " + target,
			"Substitution failed: " + namespaceSubstitution);
}

private void addDeprecatedNamespace(
		Substitution target,
		Entry namespace,
		Module module,
		Map<Term, Substitution> moduleSubstitutions) {
	System.out.println(
			"[Warning] Deprecated #nms/#namespace usage: "
					+ namespace
					+ ". Use (reference to) set of key-values instead.");

	Term namespaceModule =
			resolveModuleAlias(module.getName(), namespace.getName());
	Substitution namespaceSubstitution =
			moduleSubstitutions.get(namespaceModule);

	addOrThrow(
			target,
			namespaceSubstitution,
			namespaceConflict(module),
			moduleSubstitutions,
			namespace,
			target,
			namespaceModule,
			namespaceSubstitution);
}

private void addResolvedNamespace(
		Substitution target,
		Entry namespace,
		Module module) {
	Substitution namespaceSubstitution =
			new Substitution(namespace.getValue().resolve(this));

	addOrThrow(
			target,
			namespaceSubstitution,
			resolvedNamespaceConflict(namespace, module),
			namespace,
			target);
}

private void addOrThrow(
		Substitution target,
		Substitution addition,
		IllegalStateException exception,
		Object... diagnostics) {
	if (target.add(addition)) {
		return;
	}

	Arrays.asList(diagnostics).forEach(System.err::println);
	throw exception;
}

private IllegalStateException namespaceConflict(Module module) {
	return new IllegalStateException(
			"Name space conflict in module: "
					+ module.getName()
					+ "\nConsider using #req instead of #namespace "
					+ "and use references.");
}

private IllegalStateException resolvedNamespaceConflict(
		Entry namespace,
		Module module) {
	return new IllegalStateException(
			"Name space "
					+ namespace.getName()
					+ " creates conflict in module: "
					+ module.getName()
					+ "\nConsider using #req instead of #namespace "
					+ "and use references or use a different namespace.");
}