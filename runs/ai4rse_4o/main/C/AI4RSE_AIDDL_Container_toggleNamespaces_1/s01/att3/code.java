public void toggleNamespaces(boolean flag) {
    Map<Term, Substitution> substitutionMap = prepareSubstitutionMap(flag);

    for (Module module : moduleList) {
        Substitution combinedSubstitution = buildCombinedSubstitution(module, substitutionMap);
        module.substitute(combinedSubstitution);
    }
}

private Map<Term, Substitution> prepareSubstitutionMap(boolean flag) {
    Map<Term, Substitution> substitutionMap = new HashMap<>();
    for (Module module : moduleList) {
        Substitution namespaceSubstitution = module.getNamespaceSubstitution();
        substitutionMap.put(module.getName(), flag ? namespaceSubstitution : namespaceSubstitution.inverse());
    }
    return substitutionMap;
}

private Substitution buildCombinedSubstitution(Module module, Map<Term, Substitution> substitutionMap) {
    Collection<Entry> namespaces = getAllNamespaces(module);
    Substitution combinedSubstitution = new Substitution(true);

    for (Entry namespaceEntry : namespaces) {
        Term namespaceTerm = namespaceEntry.getValue();
        if (namespaceTerm instanceof TupleTerm) {
            processTupleNamespace(module, namespaceTerm, combinedSubstitution);
        } else if (namespaceTerm instanceof SymbolicTerm) {
            processSymbolicNamespace(module, namespaceEntry, substitutionMap, combinedSubstitution);
        } else {
            processGenericNamespace(module, namespaceEntry, combinedSubstitution);
        }
    }
    return combinedSubstitution;
}

private Collection<Entry> getAllNamespaces(Module module) {
    Collection<Entry> namespaces = new ArrayList<>();
    namespaces.addAll(getMatchingEntries(module.getName(), Term.sym("#namespace"), null));
    namespaces.addAll(getMatchingEntries(module.getName(), Term.sym("#nms"), null));
    return namespaces;
}

private void processTupleNamespace(Module module, Term namespaceTerm, Substitution combinedSubstitution) {
    Term namespaceName = namespaceTerm.get(0);
    Term namespaceTable = resolveReference(namespaceTerm.get(1).asRef());
    Substitution namespaceSubstitution = createSubstitutionFromTable(namespaceName, namespaceTable);

    validateAndAddSubstitution(module, namespaceTerm, combinedSubstitution, namespaceSubstitution);
}

private Substitution createSubstitutionFromTable(Term namespaceName, Term namespaceTable) {
    Substitution substitution = new Substitution();
    for (Term entry : namespaceTable.asCollection()) {
        substitution.add(entry.get(namespaceName), entry.get(0));
    }
    return substitution;
}

private void processSymbolicNamespace(Module module, Entry namespaceEntry, Map<Term, Substitution> substitutionMap, Substitution combinedSubstitution) {
    System.out.println("[Warning] Deprecated #nms/#namespace usage: " + namespaceEntry + ". Use (reference to) set of key-values instead.");
    Term resolvedModuleName = resolveModuleAlias(module.getName(), namespaceEntry.getName());
    Substitution namespaceSubstitution = substitutionMap.get(resolvedModuleName);

    validateAndAddSubstitution(module, namespaceEntry, combinedSubstitution, namespaceSubstitution);
}

private void processGenericNamespace(Module module, Entry namespaceEntry, Substitution combinedSubstitution) {
    Term resolvedNamespaceTerm = namespaceEntry.getValue().resolve(this);
    Substitution namespaceSubstitution = new Substitution(resolvedNamespaceTerm);

    validateAndAddSubstitution(module, namespaceEntry, combinedSubstitution, namespaceSubstitution);
}

private void validateAndAddSubstitution(Module module, Object namespace, Substitution combinedSubstitution, Substitution newSubstitution) {
    if (!combinedSubstitution.add(newSubstitution)) {
        logNamespaceConflict(module, namespace, combinedSubstitution, newSubstitution);
        throw new IllegalStateException("Namespace conflict in module: " + module.getName() +
            "\nConsider using #req instead of #namespace and use references.");
    }
}

private void logNamespaceConflict(Module module, Object namespace, Substitution combinedSubstitution, Substitution conflictingSubstitution) {
    System.err.println("Namespace conflict in module: " + module.getName());
    System.err.println("Namespace: " + namespace);
    System.err.println("Current Substitution: " + combinedSubstitution);
    System.err.println("Conflicting Substitution: " + conflictingSubstitution);
}