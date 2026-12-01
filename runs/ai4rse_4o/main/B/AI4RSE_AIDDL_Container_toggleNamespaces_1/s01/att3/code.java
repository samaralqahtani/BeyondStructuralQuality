public void toggleNamespaces(boolean flag) {
    Map<Term, Substitution> namespaceSubstitutions = prepareNamespaceSubstitutions(flag);

    for (Module module : moduleList) {
        Substitution combinedSubstitution = buildCombinedSubstitution(module, namespaceSubstitutions);
        module.substitute(combinedSubstitution);
    }
}

private Map<Term, Substitution> prepareNamespaceSubstitutions(boolean flag) {
    Map<Term, Substitution> substitutions = new HashMap<>();
    for (Module module : moduleList) {
        Substitution substitution = flag ? module.getNamespaceSubstitution() : module.getNamespaceSubstitution().inverse();
        substitutions.put(module.getName(), substitution);
    }
    return substitutions;
}

private Substitution buildCombinedSubstitution(Module module, Map<Term, Substitution> namespaceSubstitutions) {
    Collection<Entry> namespaceEntries = collectNamespaceEntries(module);
    Substitution combinedSubstitution = new Substitution(true);

    for (Entry entry : namespaceEntries) {
        processNamespaceEntry(module, entry, namespaceSubstitutions, combinedSubstitution);
    }
    return combinedSubstitution;
}

private Collection<Entry> collectNamespaceEntries(Module module) {
    Collection<Entry> entries = new ArrayList<>();
    entries.addAll(getMatchingEntries(module.getName(), Term.sym("#namespace"), null));
    entries.addAll(getMatchingEntries(module.getName(), Term.sym("#nms"), null));
    return entries;
}

private void processNamespaceEntry(Module module, Entry entry, Map<Term, Substitution> namespaceSubstitutions, Substitution combinedSubstitution) {
    Term namespaceTerm = entry.getValue();

    if (namespaceTerm instanceof TupleTerm) {
        handleTupleNamespace(namespaceTerm, combinedSubstitution);
    } else if (namespaceTerm instanceof SymbolicTerm) {
        handleSymbolicNamespace(module, entry, namespaceSubstitutions, combinedSubstitution);
    } else {
        handleGenericNamespace(entry, combinedSubstitution);
    }
}

private void handleTupleNamespace(Term namespaceTerm, Substitution combinedSubstitution) {
    Term namespaceName = namespaceTerm.get(0);
    Term namespaceTable = resolveReference(namespaceTerm.get(1).asRef());
    Substitution namespaceSubstitution = buildSubstitutionFromTable(namespaceName, namespaceTable);

    validateAndAddSubstitution(namespaceSubstitution, combinedSubstitution, "tuple namespace", namespaceTerm);
}

private Substitution buildSubstitutionFromTable(Term namespaceName, Term namespaceTable) {
    Substitution substitution = new Substitution();
    for (Term entry : namespaceTable.asCollection()) {
        substitution.add(entry.get(namespaceName), entry.get(0));
    }
    return substitution;
}

private void handleSymbolicNamespace(Module module, Entry entry, Map<Term, Substitution> namespaceSubstitutions, Substitution combinedSubstitution) {
    System.out.println("[Warning] Deprecated #nms/#namespace usage: " + entry + ". Use (reference to) set of key-values instead.");
    Term resolvedModuleName = resolveModuleAlias(module.getName(), entry.getName());
    Substitution namespaceSubstitution = namespaceSubstitutions.get(resolvedModuleName);

    validateAndAddSubstitution(namespaceSubstitution, combinedSubstitution, "symbolic namespace", entry);
}

private void handleGenericNamespace(Entry entry, Substitution combinedSubstitution) {
    Term resolvedTerm = entry.getValue().resolve(this);
    Substitution namespaceSubstitution = new Substitution(resolvedTerm);

    validateAndAddSubstitution(namespaceSubstitution, combinedSubstitution, "generic namespace", entry);
}

private void validateAndAddSubstitution(Substitution newSubstitution, Substitution combinedSubstitution, String type, Object context) {
    if (!combinedSubstitution.add(newSubstitution)) {
        logNamespaceConflict(type, context, combinedSubstitution, newSubstitution);
        throw new IllegalStateException("Namespace conflict detected. Consider using #req instead of #namespace and use references.");
    }
}

private void logNamespaceConflict(String type, Object context, Substitution combinedSubstitution, Substitution conflictingSubstitution) {
    System.err.println("Namespace conflict detected in " + type + ": " + context);
    System.err.println("Current substitution: " + combinedSubstitution);
    System.err.println("Conflicting substitution: " + conflictingSubstitution);
}