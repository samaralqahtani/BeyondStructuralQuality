public void toggleNamespaces(boolean flag) {
	Map<Term, Substitution> namespaceSubstitutions = new HashMap<>();

	java.util.stream.IntStream.range(0, moduleList.size())
			.map(index -> moduleList.size() - index - 1)
			.mapToObj(moduleList::get)
			.forEachOrdered(module -> {
				Substitution substitution = module.getNamespaceSubstitution();
				namespaceSubstitutions.put(
						module.getName(),
						flag ? substitution : substitution.inverse());
			});

	java.util.stream.IntStream.range(0, moduleList.size())
			.map(index -> moduleList.size() - index - 1)
			.mapToObj(moduleList::get)
			.forEachOrdered(module -> {
				Substitution target = new Substitution(true);

				java.util.stream.Stream.concat(
						getMatchingEntries(
								module.getName(), Term.sym("#namespace"), null).stream(),
						getMatchingEntries(
								module.getName(), Term.sym("#nms"), null).stream())
						.forEachOrdered(namespace -> addNamespace(
								module, namespace, namespaceSubstitutions, target));

				module.substitute(target);
			});
}

private void addNamespace(
		Module module,
		Entry namespace,
		Map<Term, Substitution> namespaceSubstitutions,
		Substitution target) {

	Substitution addition = createNamespaceSubstitution(
			module, namespace, namespaceSubstitutions);

	if (!target.add(addition)) {
		System.err.println("Namespace entry: " + namespace);
		System.err.println("Substitution before: " + target);
		System.err.println("Substitution failed: " + addition);
		throw new IllegalStateException(
				"Name space conflict in module: " + module.getName()
						+ "\nConsider using #req instead of #namespace "
						+ "and use references or a different namespace.");
	}
}

private Substitution createNamespaceSubstitution(
		Module module,
		Entry namespace,
		Map<Term, Substitution> namespaceSubstitutions) {

	Term namespaceTerm = namespace.getValue();

	if (namespaceTerm instanceof TupleTerm) {
		Term namespaceName = namespaceTerm.get(0);
		Term namespaceTable = resolveReference(namespaceTerm.get(1).asRef());
		Substitution substitution = new Substitution();

		namespaceTable.asCollection().forEach(entry ->
				substitution.add(entry.get(namespaceName), entry.get(0)));

		return substitution;
	}

	if (namespaceTerm instanceof SymbolicTerm) {
		System.out.println(
				"[Warning] Deprecated #nms/#namespace usage: "
						+ namespace
						+ ". Use (reference to) set of key-values instead.");

		Term moduleName = resolveModuleAlias(
				module.getName(), namespace.getName());
		return namespaceSubstitutions.get(moduleName);
	}

	return new Substitution(namespaceTerm.resolve(this));
}