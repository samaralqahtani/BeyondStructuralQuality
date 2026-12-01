public void toggleNamespaces(boolean flag) {
    Map<Term, Substitution> moduleSubstitutions = new HashMap<>();

    for (int i = moduleList.size() - 1; i >= 0; i--) {
        Module module = moduleList.get(i);
        Substitution substitution = module.getNamespaceSubstitution();
        moduleSubstitutions.put(
                module.getName(),
                flag ? substitution : substitution.inverse()
        );
    }

    for (int i = moduleList.size() - 1; i >= 0; i--) {
        Module module = moduleList.get(i);
        module.substitute(buildNamespaceSubstitution(
                module,
                moduleSubstitutions
        ));
    }
}

private Substitution buildNamespaceSubstitution(
        Module module,
        Map<Term, Substitution> moduleSubstitutions) {
    Collection<Entry> namespaces = new ArrayList<>(
            getMatchingEntries(
                    module.getName(),
                    Term.sym("#namespace"),
                    null
            )
    );
    namespaces.addAll(getMatchingEntries(
            module.getName(),
            Term.sym("#nms"),
            null
    ));

    Substitution result = new Substitution(true);
    for (Entry namespace : namespaces) {
        Term value = namespace.getValue();

        if (value instanceof TupleTerm) {
            mergeTupleNamespace(module, value, result);
        } else if (value instanceof SymbolicTerm) {
            mergeDeprecatedNamespace(
                    module,
                    namespace,
                    result,
                    moduleSubstitutions
            );
        } else {
            mergeResolvedNamespace(module, namespace, result);
        }
    }
    return result;
}

private void mergeTupleNamespace(
        Module module,
        Term namespace,
        Substitution target) {
    final Term namespaceName = namespace.get(0);
    Term table = resolveReference(namespace.get(1).asRef());
    final Substitution substitution = new Substitution();

    table.asCollection().forEach(entry ->
            substitution.add(entry.get(namespaceName), entry.get(0))
    );

    mergeOrThrow(
            target,
            substitution,
            "Name space conflict in module: " + module.getName()
                    + "\nConsider using #req instead of #namespace and use references.",
            "Namespace term: " + namespace,
            "Substitution before: " + target,
            "Substitution failed: " + substitution
    );
}

private void mergeDeprecatedNamespace(
        Module module,
        Entry namespace,
        Substitution target,
        Map<Term, Substitution> moduleSubstitutions) {
    System.out.println(
            "[Warning] Deprecated #nms/#namespace usage: " + namespace
                    + ". Use (reference to) set of key-values instead."
    );

    Term namespaceModule = resolveModuleAlias(
            module.getName(),
            namespace.getName()
    );
    Substitution substitution = moduleSubstitutions.get(namespaceModule);

    mergeOrThrow(
            target,
            substitution,
            "Name space conflict in module: " + module.getName()
                    + "\nConsider using #req instead of #namespace and use references.",
            String.valueOf(moduleSubstitutions),
            String.valueOf(namespace),
            String.valueOf(target),
            String.valueOf(namespaceModule),
            String.valueOf(substitution)
    );
}

private void mergeResolvedNamespace(
        Module module,
        Entry namespace,
        Substitution target) {
    Substitution substitution = new Substitution(
            namespace.getValue().resolve(this)
    );

    mergeOrThrow(
            target,
            substitution,
            "Name space " + namespace.getName()
                    + " creates conflict in module: " + module.getName()
                    + "\nConsider using #req instead of #namespace and use "
                    + "references or use a different namespace.",
            String.valueOf(namespace),
            String.valueOf(target)
    );
}

private void mergeOrThrow(
        Substitution target,
        Substitution source,
        String message,
        String... diagnostics) {
    if (!target.add(source)) {
        for (String diagnostic : diagnostics) {
            System.err.println(diagnostic);
        }
        throw new IllegalStateException(message);
    }
}