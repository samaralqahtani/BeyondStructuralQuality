public void toggleNamespaces(boolean flag) {
    Map<Term, Substitution> namespaceSubstitutionMap = buildNamespaceSubstitutionMap(flag);

    for (Module module : reverse(moduleList)) {
        Collection<Entry> namespaceEntries = collectNamespaceEntries(module);
        Substitution combinedSubstitution = buildCombinedSubstitution(module, namespaceEntries, namespaceSubstitutionMap);
        module.substitute(combinedSubstitution);
    }
}

private Map<Term, Substitution> buildNamespaceSubstitutionMap(boolean flag) {
    Map<Term, Substitution> substitutionMap = new HashMap<>();
    for (Module module : reverse(moduleList)) {
        Substitution substitution = module.getNamespaceSubstitution();
        substitutionMap.put(module.getName(), flag ? substitution : substitution.inverse());
    }
    return substitutionMap;
}

private Collection<Entry> collectNamespaceEntries(Module module) {
    Collection<Entry> entries = new ArrayList<>();
    entries.addAll(this.getMatchingEntries(module.getName(), Term.sym("#namespace"), null));
    entries.addAll(this.getMatchingEntries(module.getName(), Term.sym("#nms"), null));
    return entries;
}

private Substitution buildCombinedSubstitution(Module module, Collection<Entry> namespaceEntries, Map<Term, Substitution> substitutionMap) {
    Substitution combinedSubstitution = new Substitution(true);
    for (Entry entry : namespaceEntries) {
        processNamespaceEntry(module, entry, substitutionMap, combinedSubstitution);
    }
    return combinedSubstitution;
}

private void processNamespaceEntry(Module module, Entry entry, Map<Term, Substitution> substitutionMap, Substitution combinedSubstitution) {
    Term namespaceTerm = entry.getValue();

    if (namespaceTerm instanceof TupleTerm) {
        processTupleNamespace(module, namespaceTerm, combinedSubstitution);
    } else if (namespaceTerm instanceof SymbolicTerm) {
        processSymbolicNamespace(module, entry, substitutionMap, combinedSubstitution);
    } else {
        processDefaultNamespace(module, entry, combinedSubstitution);
    }
}

private void processTupleNamespace(Module module, Term namespaceTerm, Substitution combinedSubstitution) {
    Term namespaceName = namespaceTerm.get(0);
    Term namespaceTable = this.resolveReference(namespaceTerm.get(1).asRef());
    Substitution namespaceSubstitution = createSubstitutionFromTable(namespaceName, namespaceTable);

    if (!combinedSubstitution.add(namespaceSubstitution)) {
        handleNamespaceConflict(module, namespaceTerm, combinedSubstitution, namespaceSubstitution);
    }
}

private Substitution createSubstitutionFromTable(Term namespaceName, Term namespaceTable) {
    Substitution substitution = new Substitution();
    for (Term entry : namespaceTable.asCollection()) {
        substitution.add(entry.get(namespaceName), entry.get(0));
    }
    return substitution;
}

private void processSymbolicNamespace(Module module, Entry entry, Map<Term, Substitution> substitutionMap, Substitution combinedSubstitution) {
    System.out.println("[Warning] Deprecated #nms/#namespace usage: " + entry + ". Use (reference to) set of key-values instead.");
    Term resolvedModuleName = this.resolveModuleAlias(module.getName(), entry.getName());

    if (!combinedSubstitution.add(substitutionMap.get(resolvedModuleName))) {
        handleNamespaceConflict(module, entry, combinedSubstitution, substitutionMap.get(resolvedModuleName));
    }
}

private void processDefaultNamespace(Module module, Entry entry, Substitution combinedSubstitution) {
    Term resolvedTerm = entry.getValue().resolve(this);
    Substitution substitution = new Substitution(resolvedTerm);

    if (!combinedSubstitution.add(substitution)) {
        handleNamespaceConflict(module, entry, combinedSubstitution, substitution);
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

private List<Module> reverse(List<Module> modules) {
    List<Module> reversedList = new ArrayList<>(modules);
    Collections.reverse(reversedList);
    return reversedList;
}