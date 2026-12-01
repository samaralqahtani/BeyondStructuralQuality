public void toggleNamespaces(boolean flag) {
    Map<Term, Substitution> subMap = createNamespaceSubstitutionMap(flag);

    for (Module module : reverse(moduleList)) {
        Collection<Entry> namespaces = collectNamespaceEntries(module);
        Substitution combinedSubstitution = processNamespaces(module, namespaces, subMap);
        module.substitute(combinedSubstitution);
    }
}

private Map<Term, Substitution> createNamespaceSubstitutionMap(boolean flag) {
    Map<Term, Substitution> subMap = new HashMap<>();
    for (Module module : reverse(moduleList)) {
        Substitution namespaceSub = module.getNamespaceSubstitution();
        subMap.put(module.getName(), flag ? namespaceSub : namespaceSub.inverse());
    }
    return subMap;
}

private Collection<Entry> collectNamespaceEntries(Module module) {
    Collection<Entry> namespaces = this.getMatchingEntries(module.getName(), Term.sym("#namespace"), null);
    namespaces.addAll(this.getMatchingEntries(module.getName(), Term.sym("#nms"), null));
    return namespaces;
}

private Substitution processNamespaces(Module module, Collection<Entry> namespaces, Map<Term, Substitution> subMap) {
    Substitution combinedSubstitution = new Substitution(true);
    for (Entry namespace : namespaces) {
        processNamespaceEntry(module, namespace, subMap, combinedSubstitution);
    }
    return combinedSubstitution;
}

private void processNamespaceEntry(Module module, Entry namespace, Map<Term, Substitution> subMap, Substitution combinedSubstitution) {
    Term namespaceTerm = namespace.getValue();

    if (namespaceTerm instanceof TupleTerm) {
        handleTupleNamespace(module, namespaceTerm, combinedSubstitution);
    } else if (namespaceTerm instanceof SymbolicTerm) {
        handleSymbolicNamespace(module, namespace, subMap, combinedSubstitution);
    } else {
        handleDefaultNamespace(module, namespace, combinedSubstitution);
    }
}

private void handleTupleNamespace(Module module, Term namespaceTerm, Substitution combinedSubstitution) {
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

private void handleSymbolicNamespace(Module module, Entry namespace, Map<Term, Substitution> subMap, Substitution combinedSubstitution) {
    System.out.println("[Warning] Deprecated #nms/#namespace usage: " + namespace + ". Use (reference to) set of key-values instead.");
    Term namespaceModuleName = this.resolveModuleAlias(module.getName(), namespace.getName());

    if (!combinedSubstitution.add(subMap.get(namespaceModuleName))) {
        throwNamespaceConflict(module, namespace, combinedSubstitution, subMap.get(namespaceModuleName));
    }
}

private void handleDefaultNamespace(Module module, Entry namespace, Substitution combinedSubstitution) {
    Term resolvedNamespaceTerm = namespace.getValue().resolve(this);
    Substitution namespaceSubstitution = new Substitution(resolvedNamespaceTerm);

    if (!combinedSubstitution.add(namespaceSubstitution)) {
        throwNamespaceConflict(module, namespace, combinedSubstitution, namespaceSubstitution);
    }
}

private void throwNamespaceConflict(Module module, Object namespace, Substitution combinedSubstitution, Substitution conflictingSubstitution) {
    System.err.println("Namespace conflict detected:");
    System.err.println("Namespace: " + namespace);
    System.err.println("Combined Substitution: " + combinedSubstitution);
    System.err.println("Conflicting Substitution: " + conflictingSubstitution);
    throw new IllegalStateException("Namespace conflict in module: " + module.getName() +
            "\nConsider using #req instead of #namespace and use references.");
}

private List<Module> reverse(List<Module> modules) {
    List<Module> reversed = new ArrayList<>(modules);
    Collections.reverse(reversed);
    return reversed;
}