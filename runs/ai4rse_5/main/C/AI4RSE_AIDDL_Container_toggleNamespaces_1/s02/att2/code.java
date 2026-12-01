public void toggleNamespaces(boolean flag) {
	List<Module> orderedModules = new ArrayList<>(moduleList);
	Collections.reverse(orderedModules);

	Map<Term, Substitution> moduleSubstitutions = new HashMap<>();
	orderedModules.forEach(module -> {
		Substitution substitution = module.getNamespaceSubstitution();
		moduleSubstitutions.put(
				module.getName(),
				flag ? substitution : substitution.inverse());
	});

	orderedModules.forEach(module -> {
		Collection<Entry> namespaces = new ArrayList<>();
		namespaces.addAll(getMatchingEntries(
				module.getName(), Term.sym("#namespace"), null));
		namespaces.addAll(getMatchingEntries(
				module.getName(), Term.sym("#nms"), null));

		Substitution combined = new Substitution(true);
		namespaces.forEach(namespace -> {
			Term namespaceTerm = namespace.getValue();
			Substitution namespaceSubstitution;
			String conflictMessage;

			if (namespaceTerm instanceof TupleTerm) {
				Term namespaceName = namespaceTerm.get(0);
				Term namespaceTable =
						resolveReference(namespaceTerm.get(1).asRef());

				namespaceSubstitution = new Substitution();
				namespaceTable.asCollection().forEach(entry ->
						namespaceSubstitution.add(
								entry.get(namespaceName), entry.get(0)));

				conflictMessage =
						"Name space conflict in module: " + module.getName()
						+ "\nConsider using #req instead of #namespace "
						+ "and use references.";
			} else if (namespaceTerm instanceof SymbolicTerm) {
				System.out.println(
						"[Warning] Deprecated #nms/#namespace usage: "
						+ namespace
						+ ". Use (reference to) set of key-values instead.");

				Term namespaceModule = resolveModuleAlias(
						module.getName(), namespace.getName());
				namespaceSubstitution =
						moduleSubstitutions.get(namespaceModule);

				conflictMessage =
						"Name space conflict in module: " + module.getName()
						+ "\nConsider using #req instead of #namespace "
						+ "and use references.";
			} else {
				namespaceSubstitution =
						new Substitution(namespaceTerm.resolve(this));
				conflictMessage =
						"Name space " + namespace.getName()
						+ " creates conflict in module: " + module.getName()
						+ "\nConsider using #req instead of #namespace "
						+ "and use references or use a different namespace.";
			}

			if (!combined.add(namespaceSubstitution)) {
				System.err.println("Namespace: " + namespace);
				System.err.println("Substitution before: " + combined);
				System.err.println(
						"Substitution failed: " + namespaceSubstitution);
				throw new IllegalStateException(conflictMessage);
			}
		});

		module.substitute(combined);
	});
}