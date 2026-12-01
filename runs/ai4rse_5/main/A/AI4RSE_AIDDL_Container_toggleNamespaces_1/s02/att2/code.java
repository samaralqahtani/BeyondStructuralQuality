public void toggleNamespaces(boolean flag) {
    Map<Term, Substitution> substitutions = collectNamespaceSubstitutions(flag);

    forEachModuleInReverse(module -> {
        Substitution moduleSubstitution = new Substitution(true);
        getNamespaceEntries(module).forEach(namespace ->
                mergeNamespace(module, namespace, substitutions, moduleSubstitution));
        module.substitute(moduleSubstitution);
    });
}

private Map<Term, Substitution> collectNamespaceSubstitutions(boolean enabled) {
    Map<Term, Substitution> substitutions = new HashMap<>();

    forEachModuleInReverse(module -> {
        Substitution substitution = module.getNamespaceSubstitution();
        substitutions.put(
                module.getName(),
                enabled ? substitution : substitution.inverse()
        );
    });

    return substitutions;
}

private void forEachModuleInReverse(
        java.util.function.Consumer<Module> action) {

    for (int i = moduleList.size() - 1; i >= 0; i--) {
        action.accept(moduleList.get(i));
    }
}

private Collection<Entry> getNamespaceEntries(Module module) {
    Collection<Entry> entries = getMatchingEntries(
            module.getName(),
            Term.sym("#namespace"),
            null
    );
    entries.addAll(getMatchingEntries(
            module.getName(),
            Term.sym("#nms"),
            null
    ));
    return entries;
}

private void mergeNamespace(
        Module module,
        Entry namespace,
        Map<Term, Substitution> moduleSubstitutions,
        Substitution target) {

    Substitution candidate = createNamespaceSubstitution(
            module,
            namespace,
            moduleSubstitutions
    );

    if (!target.add(candidate)) {
        System.err.println("Namespace: " + namespace);
        System.err.println("Substitution before: " + target);
        System.err.println("Substitution failed: " + candidate);
        throw namespaceConflict(module, namespace);
    }
}

private Substitution createNamespaceSubstitution(
        Module module,
        Entry namespace,
        Map<Term, Substitution> moduleSubstitutions) {

    Term namespaceTerm = namespace.getValue();

    if (namespaceTerm instanceof TupleTerm) {
        return createTableSubstitution(namespaceTerm);
    }

    if (namespaceTerm instanceof SymbolicTerm) {
        return getDeprecatedNamespaceSubstitution(
                module,
                namespace,
                moduleSubstitutions
        );
    }

    return new Substitution(namespaceTerm.resolve(this));
}

private Substitution createTableSubstitution(Term namespaceTerm) {
    Term namespaceName = namespaceTerm.get(0);
    Term namespaceTable = resolveReference(namespaceTerm.get(1).asRef());
    Substitution substitution = new Substitution();

    namespaceTable.asCollection().forEach(entry ->
            substitution.add(entry.get(namespaceName), entry.get(0))
    );

    return substitution;
}

private Substitution getDeprecatedNamespaceSubstitution(
        Module module,
        Entry namespace,
        Map<Term, Substitution> moduleSubstitutions) {

    System.out.println(
            "[Warning] Deprecated #nms/#namespace usage: "
                    + namespace
                    + ". Use (reference to) set of key-values instead."
    );

    Term moduleName = resolveModuleAlias(
            module.getName(),
            namespace.getName()
    );
    return moduleSubstitutions.get(moduleName);
}

private IllegalStateException namespaceConflict(
        Module module,
        Entry namespace) {

    return new IllegalStateException(
            "Name space " + namespace.getName()
                    + " creates conflict in module: " + module.getName()
                    + "\nConsider using #req instead of #namespace and use "
                    + "references or a different namespace."
    );
}