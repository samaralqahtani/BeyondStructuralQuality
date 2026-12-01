public void toggleNamespaces(boolean flag) {
    List<Module> modulesInDependencyOrder = new ArrayList<>(moduleList);
    Collections.reverse(modulesInDependencyOrder);

    final Map<Term, Substitution> moduleSubstitutions = new HashMap<>();
    modulesInDependencyOrder.forEach(module -> {
        Substitution substitution = module.getNamespaceSubstitution();
        moduleSubstitutions.put(
                module.getName(),
                flag ? substitution : substitution.inverse()
        );
    });

    modulesInDependencyOrder.forEach(module ->
            module.substitute(buildNamespaceSubstitution(
                    module,
                    moduleSubstitutions
            ))
    );
}

private Substitution buildNamespaceSubstitution(
        Module module,
        Map<Term, Substitution> moduleSubstitutions) {

    Collection<Entry> namespaces = new ArrayList<>(
            getMatchingEntries(module.getName(), Term.sym("#namespace"), null)
    );
    namespaces.addAll(
            getMatchingEntries(module.getName(), Term.sym("#nms"), null)
    );

    final Substitution result = new Substitution(true);
    namespaces.forEach(namespace ->
            mergeNamespace(
                    module,
                    namespace,
                    result,
                    moduleSubstitutions
            )
    );
    return result;
}

private void mergeNamespace(
        Module module,
        Entry namespace,
        Substitution target,
        Map<Term, Substitution> moduleSubstitutions) {

    Term namespaceValue = namespace.getValue();

    if (namespaceValue instanceof TupleTerm) {
        final Term namespaceName = namespaceValue.get(0);
        Term table = resolveReference(namespaceValue.get(1).asRef());
        final Substitution source = new Substitution();

        table.asCollection().forEach(entry ->
                source.add(entry.get(namespaceName), entry.get(0))
        );

        mergeOrThrow(
                module,
                namespace,
                target,
                source,
                "Name space conflict in module: " + module.getName()
                        + "\nConsider using #req instead of #namespace "
                        + "and use references."
        );
        return;
    }

    if (namespaceValue instanceof SymbolicTerm) {
        System.out.println(
                "[Warning] Deprecated #nms/#namespace usage: " + namespace
                        + ". Use (reference to) set of key-values instead."
        );

        Term namespaceModule = resolveModuleAlias(
                module.getName(),
                namespace.getName()
        );

        mergeOrThrow(
                module,
                namespace,
                target,
                moduleSubstitutions.get(namespaceModule),
                "Name space conflict in module: " + module.getName()
                        + "\nConsider using #req instead of #namespace "
                        + "and use references."
        );
        return;
    }

    mergeOrThrow(
            module,
            namespace,
            target,
            new Substitution(namespaceValue.resolve(this)),
            "Name space " + namespace.getName()
                    + " creates conflict in module: " + module.getName()
                    + "\nConsider using #req instead of #namespace and use "
                    + "references or use a different namespace."
    );
}

private void mergeOrThrow(
        Module module,
        Entry namespace,
        Substitution target,
        Substitution source,
        String message) {

    if (!target.add(source)) {
        System.err.println("Module: " + module.getName());
        System.err.println("Namespace: " + namespace);
        System.err.println("Substitution before: " + target);
        System.err.println("Substitution failed: " + source);
        throw new IllegalStateException(message);
    }
}