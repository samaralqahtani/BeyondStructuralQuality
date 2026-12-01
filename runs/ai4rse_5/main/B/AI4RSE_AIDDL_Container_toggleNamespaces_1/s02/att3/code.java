public void toggleNamespaces(boolean flag) {
	List<Module> modules = new ArrayList<Module>(moduleList);
	Collections.reverse(modules);

	Map<Term, Substitution> substitutions = new HashMap<Term, Substitution>();
	modules.forEach(module -> {
		Substitution substitution = module.getNamespaceSubstitution();
		substitutions.put(
				module.getName(),
				flag ? substitution : substitution.inverse());
	});

	modules.forEach(module -> {
		Collection<Entry> namespaces = new ArrayList<Entry>();
		namespaces.addAll(getMatchingEntries(
				module.getName(), Term.sym("#namespace"), null));
		namespaces.addAll(getMatchingEntries(
				module.getName(), Term.sym("#nms"), null));

		Substitution combined = new Substitution(true);
		namespaces.forEach(namespace -> {
			Term namespaceTerm = namespace.getValue();

			if (namespaceTerm instanceof TupleTerm) {
				Term namespaceName = namespaceTerm.get(0);
				Term namespaceTable =
						resolveReference(namespaceTerm.get(1).asRef());
				Substitution addition = new Substitution();

				namespaceTable.asCollection().forEach(entry ->
						addition.add(
								entry.get(namespaceName),
								entry.get(0)));

				addNamespaceOrThrow(
						combined,
						addition,
						"Name space conflict in module: "
								+ module.getName()
								+ "\nConsider using #req instead of #namespace "
								+ "and use references.",
						"Namespace term: " + namespaceTerm,
						"Substitution before: " + combined,
						"Substitution failed: " + addition);
			} else if (namespaceTerm instanceof SymbolicTerm) {
				System.out.println(
						"[Warning] Deprecated #nms/#namespace usage: "
								+ namespace
								+ ". Use (reference to) set of key-values instead.");

				Term namespaceModule = resolveModuleAlias(
						module.getName(), namespace.getName());
				Substitution addition = substitutions.get(namespaceModule);

				addNamespaceOrThrow(
						combined,
						addition,
						"Name space conflict in module: "
								+ module.getName()
								+ "\nConsider using #req instead of #namespace "
								+ "and use references.",
						substitutions,
						namespace,
						combined,
						namespaceModule,
						addition);
			} else {
				Substitution addition =
						new Substitution(namespaceTerm.resolve(this));

				addNamespaceOrThrow(
						combined,
						addition,
						"Name space "
								+ namespace.getName()
								+ " creates conflict in module: "
								+ module.getName()
								+ "\nConsider using #req instead of #namespace "
								+ "and use references or use a different namespace.",
						namespace,
						combined);
			}
		});

		module.substitute(combined);
	});
}

private void addNamespaceOrThrow(
		Substitution target,
		Substitution addition,
		String message,
		Object... diagnostics) {
	if (!target.add(addition)) {
		Arrays.asList(diagnostics).forEach(System.err::println);
		throw new IllegalStateException(message);
	}
}