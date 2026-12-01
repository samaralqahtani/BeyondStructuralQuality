public void toggleNamespaces(boolean flag) {
    Map<Term, Substitution> subMap = createNamespaceSubstitutionMap(flag);

    for (int i = moduleList.size() - 1; i >= 0; i--) {
        Module module = moduleList.get(i);
        Collection<Entry> namespaces = collectNamespaceEntries(module);

        Substitution combinedSubstitution = new Substitution(true);
        for (Entry namespace : namespaces) {
            processNamespaceEntry(module, namespace, subMap, combinedSubstitution);
        }

        module.substitute(combinedSubstitution);
    }
}

private Map<Term, Substitution> createNamespaceSubstitutionMap(boolean flag) {
    Map<Term, Substitution> subMap = new HashMap<>();
    for (int i = moduleList.size() - 1; i >= 0; i--) {
        Module module = moduleList.get(i);
        Substitution namespaceSub = module.getNamespaceSubstitution();
        if (!flag) {
            namespaceSub = namespaceSub.inverse();
        }
        subMap.put(module.getName(), namespaceSub);
    }
    return subMap;
}

private Collection<Entry> collectNamespaceEntries(Module module) {
    Collection<Entry> namespaces = this.getMatchingEntries(module.getName(), Term.sym("#namespace"), null);
    namespaces.addAll(this.getMatchingEntries(module.getName(), Term.sym("#nms"), null));
    return namespaces;
}

private void processNamespaceEntry(Module module, Entry namespace, Map<Term, Substitution> subMap, Substitution combinedSubstitution) {
    Term namespaceTerm = namespace.getValue();

    if (namespaceTerm instanceof TupleTerm) {
        processTupleNamespace(module, namespace, combinedSubstitution);
    } else if (namespaceTerm instanceof SymbolicTerm) {
        processSymbolicNamespace(module, namespace, subMap, combinedSubstitution);
    } else {
        processDefaultNamespace(module, namespace, combinedSubstitution);
    }
}

private void processTupleNamespace(Module module, Entry namespace, Substitution combinedSubstitution) {
    Term namespaceTerm = namespace.getValue();
    Term namespaceName = namespaceTerm.get(0);
    Term namespaceTable = this.resolveReference(namespaceTerm.get(1).asRef());

    Substitution namespaceSubstitution = createNamespaceSubstitution(namespaceName, namespaceTable);

    if (!combinedSubstitution.add(namespaceSubstitution)) {
        handleNamespaceConflict(module, namespaceTerm, combinedSubstitution, namespaceSubstitution);
    }
}

private Substitution createNamespaceSubstitution(Term namespaceName, Term namespaceTable) {
    Substitution namespaceSubstitution = new Substitution();
    for (Term entry : namespaceTable.asCollection()) {
        namespaceSubstitution.add(entry.get(namespaceName), entry.get(0));
    }
    return namespaceSubstitution;
}

private void processSymbolicNamespace(Module module, Entry namespace, Map<Term, Substitution> subMap, Substitution combinedSubstitution) {
    System.out.println("[Warning] Deprecated #nms/#namespace usage: " + namespace + ". Use (reference to) set of key-values instead.");
    Term namespaceModuleName = this.resolveModuleAlias(module.getName(), namespace.getName());

    if (!combinedSubstitution.add(subMap.get(namespaceModuleName))) {
        handleNamespaceConflict(module, namespace, combinedSubstitution, subMap.get(namespaceModuleName));
    }
}

private void processDefaultNamespace(Module module, Entry namespace, Substitution combinedSubstitution) {
    Term resolvedNamespaceTerm = namespace.getValue().resolve(this);
    Substitution namespaceSubstitution = new Substitution(resolvedNamespaceTerm);

    if (!combinedSubstitution.add(namespaceSubstitution)) {
        handleNamespaceConflict(module, namespace, combinedSubstitution, namespaceSubstitution);
    }
}

private void handleNamespaceConflict(Module module, Object namespace, Substitution combinedSubstitution, Substitution conflictingSubstitution) {
    System.err.println("Namespace conflict detected:");
    System.err.println("Namespace: " + namespace);
    System.err.println("Combined Substitution: " + combinedSubstitution);
    System.err.println("Conflicting Substitution: " + conflictingSubstitution);
    throw new IllegalStateException("Namespace conflict in module: " + module.getName() +
            "\nConsider using #req instead of #namespace and use references.");
}