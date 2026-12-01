public void toggleNamespaces(boolean flag) {
    Map<Term, Substitution> namespaceSubstitutions = buildNamespaceSubstitutions(flag);

    for (int i = moduleList.size() - 1; i >= 0; i--) {
        Module module = moduleList.get(i);
        Substitution substitution = buildModuleNamespaceSubstitution(
                module,
                namespaceSubstitutions
        );
        module.substitute(substitution);
    }
}

private Map<Term, Substitution> buildNamespaceSubstitutions(boolean flag) {
    Map<Term, Substitution> substitutions = new HashMap<>();

    for (int i = moduleList.size() - 1; i >= 0; i--) {
        Module module = moduleList.get(i);
        Substitution substitution = module.getNamespaceSubstitution();

        if (!flag) {
            substitution = substitution.inverse();
        }

        substitutions.put(module.getName(), substitution);
    }

    return substitutions;
}

private Substitution buildModuleNamespaceSubstitution(
        Module module,
        Map<Term, Substitution> namespaceSubstitutions) {

    Substitution result = new Substitution(true);

    for (Entry namespace : getNamespaceEntries(module)) {
        addNamespaceSubstitution(
                module,
                namespace,
                namespaceSubstitutions,
                result
        );
    }

    return result;
}

private Collection<Entry> getNamespaceEntries(Module module) {
    Collection<Entry> namespaces = new ArrayList<>(
            getMatchingEntries(module.getName(), Term.sym("#namespace"), null)
    );
    namespaces.addAll(
            getMatchingEntries(module.getName(), Term.sym("#nms"), null)
    );
    return namespaces;
}

private void addNamespaceSubstitution(
        Module module,
        Entry namespace,
        Map<Term, Substitution> namespaceSubstitutions,
        Substitution target) {

    Term namespaceTerm = namespace.getValue();

    if (namespaceTerm instanceof TupleTerm) {
        addTupleNamespace(module, namespaceTerm, target);
        return;
    }

    if (namespaceTerm instanceof SymbolicTerm) {
        addDeprecatedNamespace(
                module,
                namespace,
                namespaceSubstitutions,
                target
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

    if (!target.add(namespaceSubstitution)) {
        System.err.println("Namespace term: " + namespaceTerm);
        System.err.println("Substitution before: " + target);
        System.err.println("Substitution failed: " + namespaceSubstitution);
        throw namespaceConflict(module);
    }
}

private void addDeprecatedNamespace(
        Module module,
        Entry namespace,
        Map<Term, Substitution> namespaceSubstitutions,
        Substitution target) {

    System.out.println(
            "[Warning] Deprecated #nms/#namespace usage: "
                    + namespace
                    + ". Use (reference to) set of key-values instead."
    );

    Term namespaceModuleName = resolveModuleAlias(
            module.getName(),
            namespace.getName()
    );
    Substitution namespaceSubstitution =
            namespaceSubstitutions.get(namespaceModuleName);

    if (!target.add(namespaceSubstitution)) {
        System.err.println(namespaceSubstitutions);
        System.err.println(namespace);
        System.err.println(target);
        System.err.println(namespaceModuleName);
        System.err.println(namespaceSubstitution);
        throw namespaceConflict(module);
    }
}

private void addResolvedNamespace(
        Module module,
        Entry namespace,
        Substitution target) {

    Term resolvedNamespace = namespace.getValue().resolve(this);
    Substitution namespaceSubstitution =
            new Substitution(resolvedNamespace);

    if (!target.add(namespaceSubstitution)) {
        System.err.println(namespace);
        System.err.println(target);
        throw new IllegalStateException(
                "Name space " + namespace.getName()
                        + " creates conflict in module: " + module.getName()
                        + "\nConsider using #req instead of #namespace and use "
                        + "references or use a different namespace."
        );
    }
}

private IllegalStateException namespaceConflict(Module module) {
    return new IllegalStateException(
            "Name space conflict in module: " + module.getName()
                    + "\nConsider using #req instead of #namespace and use references."
    );
}