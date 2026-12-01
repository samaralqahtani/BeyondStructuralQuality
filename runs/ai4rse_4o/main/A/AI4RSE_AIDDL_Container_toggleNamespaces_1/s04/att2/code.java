public void toggleNamespaces(boolean flag) {
    Map<Term, Substitution> substitutionMap = createSubstitutionMap(flag);

    for (Module module : reverse(moduleList)) {
        Collection<Entry> namespaces = collectNamespaces(module);
        Substitution combinedSubstitution = processNamespaces(module, namespaces, substitutionMap);
        module.substitute(combinedSubstitution);
    }
}

private Map<Term, Substitution> createSubstitutionMap(boolean flag) {
    Map<Term, Substitution> substitutionMap = new HashMap<>();
    for (Module module : reverse(moduleList)) {
        Substitution namespaceSubstitution = module.getNamespaceSubstitution();
        substitutionMap.put(module.getName(), flag ? namespaceSubstitution : namespaceSubstitution.inverse());
    }
    return substitutionMap;
}

private Collection<Entry> collectNamespaces(Module module) {
    Collection<Entry> namespaces = this.getMatchingEntries(module.getName(), Term.sym("#namespace"), null);
    namespaces.addAll(this.getMatchingEntries(module.getName(), Term.sym("#nms"), null));
    return namespaces;
}

private Substitution processNamespaces(Module module, Collection<Entry> namespaces, Map<Term, Substitution> substitutionMap) {
    Substitution combinedSubstitution = new Substitution(true);
    for (Entry namespace : namespaces) {
        Term namespaceTerm = namespace.getValue();
        if (namespaceTerm instanceof TupleTerm) {
            processTupleNamespace(module, namespace, combinedSubstitution);
        } else if (namespaceTerm instanceof SymbolicTerm) {
            processSymbolicNamespace(module, namespace, substitutionMap, combinedSubstitution);
        } else {
            processDefaultNamespace(module, namespace, combinedSubstitution);
        }
    }
    return combinedSubstitution;
}

private void processTupleNamespace(Module module, Entry namespace, Substitution combinedSubstitution) {
    Term namespaceTerm = namespace.getValue();
    Term namespaceName = namespaceTerm.get(0);
    Term namespaceTable = this.resolveReference(namespaceTerm.get(1).asRef());

    Substitution namespaceSubstitution = createNamespaceSubstitution(namespaceName, namespaceTable);
    if (!combinedSubstitution.add(namespaceSubstitution)) {
        throwNamespaceConflict(module, namespaceTerm, combinedSubstitution, namespaceSubstitution);
    }
}

private Substitution createNamespaceSubstitution(Term namespaceName, Term namespaceTable) {
    Substitution namespaceSubstitution = new Substitution();
    for (Term entry : namespaceTable.asCollection()) {
        namespaceSubstitution.add(entry.get(namespaceName), entry.get(0));
    }
    return namespaceSubstitution;
}

private void processSymbolicNamespace(Module module, Entry namespace, Map<Term, Substitution> substitutionMap, Substitution combinedSubstitution) {
    System.out.println("[Warning] Deprecated #nms/#namespace usage: " + namespace + ". Use (reference to) set of key-values instead.");
    Term namespaceModuleName = this.resolveModuleAlias(module.getName(), namespace.getName());

    if (!combinedSubstitution.add(substitutionMap.get(namespaceModuleName))) {
        throwSymbolicNamespaceConflict(module, namespace, substitutionMap, namespaceModuleName, combinedSubstitution);
    }
}

private void processDefaultNamespace(Module module, Entry namespace, Substitution combinedSubstitution) {
    Term resolvedNamespaceTerm = namespace.getValue().resolve(this);
    Substitution namespaceSubstitution = new Substitution(resolvedNamespaceTerm);

    if (!combinedSubstitution.add(namespaceSubstitution)) {
        throwDefaultNamespaceConflict(module, namespace, combinedSubstitution);
    }
}

private void throwNamespaceConflict(Module module, Term namespaceTerm, Substitution combinedSubstitution, Substitution namespaceSubstitution) {
    logError("Namespace term: " + namespaceTerm, combinedSubstitution, namespaceSubstitution);
    throw new IllegalStateException("Name space conflict in module: " + module.getName() +
            "\nConsider using #req instead of #namespace and use references.");
}

private void throwSymbolicNamespaceConflict(Module module, Entry namespace, Map<Term, Substitution> substitutionMap, Term namespaceModuleName, Substitution combinedSubstitution) {
    logError(substitutionMap, namespace, combinedSubstitution, namespaceModuleName, substitutionMap.get(namespaceModuleName));
    throw new IllegalStateException("Name space conflict in module: " + module.getName() +
            "\nConsider using #req instead of #namespace and use references.");
}

private void throwDefaultNamespaceConflict(Module module, Entry namespace, Substitution combinedSubstitution) {
    logError(namespace, combinedSubstitution);
    throw new IllegalStateException("Name space " + namespace.getName() + " creates conflict in module: " + module.getName() +
            "\nConsider using #req instead of #namespace and use references or use a different namespace.");
}

private void logError(Object... messages) {
    for (Object message : messages) {
        System.err.println(message);
    }
}

private List<Module> reverse(List<Module> modules) {
    List<Module> reversed = new ArrayList<>(modules);
    Collections.reverse(reversed);
    return reversed;
}