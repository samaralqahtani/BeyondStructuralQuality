public void toggleNamespaces(boolean flag) {
	Map<Term, Substitution> moduleSubstitutions = new HashMap<>();

	for (int i = moduleList.size() - 1; i >= 0; i--) {
		Module module = moduleList.get(i);
		Substitution substitution = module.getNamespaceSubstitution();
		moduleSubstitutions.put(
				module.getName(),
				flag ? substitution : substitution.inverse());
	}

	for (int i = moduleList.size() - 1; i >= 0; i--) {
		Module module = moduleList.get(i);
		Substitution combined = new Substitution(true);
		Collection<Entry> namespaces = new ArrayList<>();

		namespaces.addAll(getMatchingEntries(
				module.getName(), Term.sym("#namespace"), null));
		namespaces.addAll(getMatchingEntries(
				module.getName(), Term.sym("#nms"), null));

		for (Entry namespace : namespaces) {
			Term value = namespace.getValue();

			if (value instanceof TupleTerm) {
				Term namespaceName = value.get(0);
				Term namespaceTable = resolveReference(value.get(1).asRef());
				Substitution substitution = new Substitution();

				for (Term entry : namespaceTable.asCollection()) {
					substitution.add(entry.get(namespaceName), entry.get(0));
				}

				addNamespaceSubstitution(
						combined,
						substitution,
						"Name space conflict in module: " + module.getName()
								+ "\nConsider using #req instead of #namespace and use references.",
						"Namespace term: " + value,
						"Substitution before: " + combined,
						"Substitution failed: " + substitution);
			} else if (value instanceof SymbolicTerm) {
				System.out.println(
						"[Warning] Deprecated #nms/#namespace usage: "
								+ namespace
								+ ". Use (reference to) set of key-values instead.");

				Term namespaceModule = resolveModuleAlias(
						module.getName(), namespace.getName());
				Substitution substitution =
						moduleSubstitutions.get(namespaceModule);

				addNamespaceSubstitution(
						combined,
						substitution,
						"Name space conflict in module: " + module.getName()
								+ "\nConsider using #req instead of #namespace and use references.",
						String.valueOf(moduleSubstitutions),
						String.valueOf(namespace),
						String.valueOf(combined),
						String.valueOf(namespaceModule),
						String.valueOf(substitution));
			} else {
				Substitution substitution =
						new Substitution(value.resolve(this));

				addNamespaceSubstitution(
						combined,
						substitution,
						"Name space " + namespace.getName()
								+ " creates conflict in module: "
								+ module.getName()
								+ "\nConsider using #req instead of #namespace and use references or use a different namespace.",
						String.valueOf(namespace),
						String.valueOf(combined));
			}
		}

		module.substitute(combined);
	}
}

private void addNamespaceSubstitution(
		Substitution target,
		Substitution addition,
		String conflictMessage,
		String... diagnostics) {
	if (target.add(addition)) {
		return;
	}

	for (String diagnostic : diagnostics) {
		System.err.println(diagnostic);
	}

	throw new IllegalStateException(conflictMessage);
}