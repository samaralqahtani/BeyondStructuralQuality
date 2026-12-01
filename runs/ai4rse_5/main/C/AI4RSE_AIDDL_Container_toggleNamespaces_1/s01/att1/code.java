public void toggleNamespaces(boolean flag) {
    Map<Term, Substitution> moduleSubstitutions = createModuleSubstitutions(flag);

    for (int i = moduleList.size() - 1; i >= 0; i--) {
        Module module = moduleList.get(i);
        Substitution substitution = createNamespaceSubstitution(
                module,
                moduleSubstitutions
        );
        module.substitute(substitution);
    }
}

private Map<Term, Substitution> createModuleSubstitutions(boolean namespacesEnabled) {
    Map<Term, Substitution> substitutions = new HashMap<>();

    for (int i = moduleList.size() - 1; i >= 0; i--) {
        Module module = moduleList.get(i);
        Substitution substitution = module.getNamespaceSubstitution();

        if (!namespacesEnabled) {
            substitution = substitution.inverse();
        }
        substitutions.put(module.getName(), substitution);
    }

    return substitutions;
}

private Substitution createNamespaceSubstitution(
        Module module,
        Map<Term, Substitution> moduleSubstitutions) {
    Collection<Entry> namespaces = getNamespaceEntries(module.getName());
    Substitution result = new Substitution(true);

    for (Entry namespace : namespaces) {
        addNamespaceSubstitution(
                module,
                namespace,
                result,
                moduleSubstitutions
        );
    }

    return result;
}

private Collection<Entry> getNamespaceEntries(Term moduleName) {
    Collection<Entry> namespaces = getMatchingEntries(
            moduleName,
            Term.sym("#namespace"),
            null
    );
    namespaces.addAll(getMatchingEntries(
            moduleName,
            Term.sym("#nms"),
            null
    ));
    return namespaces;
}

private void addNamespaceSubstitution(
        Module module,
        Entry namespace,
        Substitution target,
        Map<Term, Substitution> moduleSubstitutions) {
    Term namespaceTerm = namespace.getValue();

    if (namespaceTerm instanceof TupleTerm) {
        addTupleNamespace(module, namespaceTerm, target);
        return;
    }

    if (namespaceTerm instanceof SymbolicTerm) {
        addDeprecatedNamespace(
                module,
                namespace,
                target,
                moduleSubstitutions
        );
        return;
    }

    addResolvedNamespace(module, namespace, target);
}

private void addTupleNamespace(
        Module module,
        Term namespaceTerm,
        Substitution target) {
    Term namespaceName = namespaceTerm.get(0);
    Term namespaceTable = resolveReference(namespaceTerm.get(1).asRef());
    Substitution namespaceSubstitution = new Substitution();

    for (Term entry : namespaceTable.asCollection()) {
        namespaceSubstitution.add(entry.get(namespaceName), entry.get(0));
    }

    if (target.add(namespaceSubstitution)) {
        return;
    }

    System.err.println("Namespace term: " + namespaceTerm);
    System.err.println("Substitution before: " + target);
    System.err.println("Substitution failed: " + namespaceSubstitution);
    throw namespaceConflict(module);
}

private void addDeprecatedNamespace(
        Module module,
        Entry namespace,
        Substitution target,
        Map<Term, Substitution> moduleSubstitutions) {
    System.out.println(
            "[Warning] Deprecated #nms/#namespace usage: "
                    + namespace
                    + ". Use (reference to) set of key-values instead."
    );

    Term namespaceModule = resolveModuleAlias(
            module.getName(),
            namespace.getName()
    );
    Substitution namespaceSubstitution = moduleSubstitutions.get(namespaceModule);

    if (target.add(namespaceSubstitution)) {
        return;
    }

    System.err.println(moduleSubstitutions);
    System.err.println(namespace);
    System.err.println(target);
    System.err.println(namespaceModule);
    System.err.println(namespaceSubstitution);
    throw namespaceConflict(module);
}

private void addResolvedNamespace(
        Module module,
        Entry namespace,
        Substitution target) {
    Term resolvedNamespace = namespace.getValue().resolve(this);
    Substitution namespaceSubstitution = new Substitution(resolvedNamespace);

    if (target.add(namespaceSubstitution)) {
        return;
    }

    System.err.println(namespace);
    System.err.println(target);
    throw new IllegalStateException(
            "Name space " + namespace.getName()
                    + " creates conflict in module: " + module.getName()
                    + "\nConsider using #req instead of #namespace and use "
                    + "references or use a different namespace."
    );
}

private IllegalStateException namespaceConflict(Module module) {
    return new IllegalStateException(
            "Name space conflict in module: " + module.getName()
                    + "\nConsider using #req instead of #namespace and use references."
    );
}