public void toggleNamespaces(boolean flag) {
    Map<Term, Substitution> namespaceSubstitutions = prepareNamespaceSubstitutions(flag);
    moduleList.forEach(module -> applyNamespaceSubstitutions(module, namespaceSubstitutions));
}

private Map<Term, Substitution> prepareNamespaceSubstitutions(boolean flag) {
    Map<Term, Substitution> substitutions = new HashMap<>();
    moduleList.forEach(module -> {
        Substitution substitution = module.getNamespaceSubstitution();
        substitutions.put(module.getName(), flag ? substitution : substitution.inverse());
    });
    return substitutions;
}

private void applyNamespaceSubstitutions(Module module, Map<Term, Substitution> namespaceSubstitutions) {
    Collection<Entry> namespaces = collectNamespaces(module);
    Substitution combinedSubstitution = new Substitution(true);

    namespaces.forEach(namespace -> processNamespaceEntry(module, namespace, namespaceSubstitutions, combinedSubstitution));
    module.substitute(combinedSubstitution);
}

private Collection<Entry> collectNamespaces(Module module) {
    Collection<Entry> namespaces = new ArrayList<>();
    namespaces.addAll(this.getMatchingEntries(module.getName(), Term.sym("#namespace"), null));
    namespaces.addAll(this.getMatchingEntries(module.getName(), Term.sym("#nms"), null));
    return namespaces;
}

private void processNamespaceEntry(Module module, Entry namespace, Map<Term, Substitution> namespaceSubstitutions, Substitution combinedSubstitution) {
    Term namespaceTerm = namespace.getValue();

    if (namespaceTerm instanceof TupleTerm) {
        handleTupleNamespace(namespaceTerm, combinedSubstitution);
    } else if (namespaceTerm instanceof SymbolicTerm) {
        handleSymbolicNamespace(module, namespace, namespaceSubstitutions, combinedSubstitution);
    } else {
        handleGenericNamespace(namespace, combinedSubstitution);
    }
}

private void handleTupleNamespace(Term namespaceTerm, Substitution combinedSubstitution) {
    Term namespaceName = namespaceTerm.get(0);
    Term namespaceTable = this.resolveReference(namespaceTerm.get(1).asRef());
    Substitution substitution = createSubstitutionFromNamespaceTable(namespaceName, namespaceTable);

    if (!combinedSubstitution.add(substitution)) {
        throwNamespaceConflict(namespaceTerm, combinedSubstitution, substitution);
    }
}

private Substitution createSubstitutionFromNamespaceTable(Term namespaceName, Term namespaceTable) {
    Substitution substitution = new Substitution();
    namespaceTable.asCollection().forEach(entry -> substitution.add(entry.get(namespaceName), entry.get(0)));
    return substitution;
}

private void handleSymbolicNamespace(Module module, Entry namespace, Map<Term, Substitution> namespaceSubstitutions, Substitution combinedSubstitution) {
    System.out.println("[Warning] Deprecated #nms/#namespace usage: " + namespace + ". Use (reference to) set of key-values instead.");
    Term resolvedModuleName = this.resolveModuleAlias(module.getName(), namespace.getName());
    Substitution substitution = namespaceSubstitutions.get(resolvedModuleName);

    if (!combinedSubstitution.add(substitution)) {
        throwNamespaceConflict(namespace, combinedSubstitution, substitution);
    }
}

private void handleGenericNamespace(Entry namespace, Substitution combinedSubstitution) {
    Term resolvedNamespaceTerm = namespace.getValue().resolve(this);
    Substitution substitution = new Substitution(resolvedNamespaceTerm);

    if (!combinedSubstitution.add(substitution)) {
        throwNamespaceConflict(namespace, combinedSubstitution, substitution);
    }
}

private void throwNamespaceConflict(Object namespace, Substitution combinedSubstitution, Substitution conflictingSubstitution) {
    System.err.println("Namespace conflict detected:");
    System.err.println("Namespace: " + namespace);
    System.err.println("Current Substitution: " + combinedSubstitution);
    System.err.println("Conflicting Substitution: " + conflictingSubstitution);
    throw new IllegalStateException("Namespace conflict detected. Consider using #req instead of #namespace and use references.");
}