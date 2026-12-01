public void toggleNamespaces(boolean flag) {
    Map<Term, Substitution> substitutionMap = buildSubstitutionMap(flag);
    
    for (int i = moduleList.size() - 1; i >= 0; i--) {
        Module module = moduleList.get(i);
        Substitution namespaceSubstitution = processModuleNamespaces(module, substitutionMap);
        module.substitute(namespaceSubstitution);
    }
}

private Map<Term, Substitution> buildSubstitutionMap(boolean flag) {
    Map<Term, Substitution> substitutionMap = new HashMap<>();
    for (int i = moduleList.size() - 1; i >= 0; i--) {
        Module module = moduleList.get(i);
        Substitution namespaceSubstitution = module.getNamespaceSubstitution();
        if (!flag) {
            namespaceSubstitution = namespaceSubstitution.inverse();
        }
        substitutionMap.put(module.getName(), namespaceSubstitution);
    }
    return substitutionMap;
}

private Substitution processModuleNamespaces(Module module, Map<Term, Substitution> substitutionMap) {
    Collection<Entry> namespaces = new ArrayList<>();
    namespaces.addAll(getMatchingEntries(module.getName(), Term.sym("#namespace"), null));
    namespaces.addAll(getMatchingEntries(module.getName(), Term.sym("#nms"), null));
    
    Substitution resultSubstitution = new Substitution(true);
    for (Entry namespaceEntry : namespaces) {
        processNamespaceEntry(namespaceEntry, module, substitutionMap, resultSubstitution);
    }
    return resultSubstitution;
}

private void processNamespaceEntry(Entry namespaceEntry, Module module, 
                                 Map<Term, Substitution> substitutionMap, Substitution resultSubstitution) {
    Term namespaceTerm = namespaceEntry.getValue();
    
    if (namespaceTerm instanceof TupleTerm) {
        processTupleNamespace(namespaceEntry, module, resultSubstitution);
    } else if (namespaceTerm instanceof SymbolicTerm) {
        processSymbolicNamespace(namespaceEntry, module, substitutionMap, resultSubstitution);
    } else {
        processDefaultNamespace(namespaceEntry, module, resultSubstitution);
    }
}

private void processTupleNamespace(Entry namespaceEntry, Module module, Substitution resultSubstitution) {
    Term namespaceTerm = namespaceEntry.getValue();
    Term namespaceName = namespaceTerm.get(0);
    Term namespaceTable = this.resolveReference(namespaceTerm.get(1).asRef());
    
    Substitution namespaceSubstitution = createSubstitutionFromTable(namespaceTable, namespaceName);
    
    if (!resultSubstitution.add(namespaceSubstitution)) {
        handleTupleNamespaceConflict(namespaceEntry, resultSubstitution, namespaceSubstitution, module);
    }
}

private Substitution createSubstitutionFromTable(Term namespaceTable, Term namespaceName) {
    Substitution namespaceSubstitution = new Substitution();
    for (Term entry : namespaceTable.asCollection()) {
        namespaceSubstitution.add(entry.get(namespaceName), entry.get(0));
    }
    return namespaceSubstitution;
}

private void processSymbolicNamespace(Entry namespaceEntry, Module module, 
                                    Map<Term, Substitution> substitutionMap, Substitution resultSubstitution) {
    System.out.println("[Warning] Deprecated #nms/#namespace usage: " + namespaceEntry + ". Use (reference to) set of key-values instead.");
    
    Term resolvedModuleName = this.resolveModuleAlias(module.getName(), namespaceEntry.getName());
    Substitution mappedSubstitution = substitutionMap.get(resolvedModuleName);
    
    if (!resultSubstitution.add(mappedSubstitution)) {
        handleSymbolicNamespaceConflict(namespaceEntry, resultSubstitution, mappedSubstitution, module);
    }
}

private void processDefaultNamespace(Entry namespaceEntry, Module module, Substitution resultSubstitution) {
    Term resolvedNamespaceTerm = namespaceEntry.getValue().resolve(this);
    Substitution namespaceSubstitution = new Substitution(resolvedNamespaceTerm);
    
    if (!resultSubstitution.add(namespaceSubstitution)) {
        handleDefaultNamespaceConflict(namespaceEntry, resultSubstitution, namespaceSubstitution, module);
    }
}

private void handleTupleNamespaceConflict(Entry namespaceEntry, Substitution currentSubstitution, 
                                        Substitution conflictingSubstitution, Module module) {
    System.err.println("Namespace term: " + namespaceEntry.getValue());
    System.err.println("Substitution before: " + currentSubstitution);
    System.err.println("Substitution failed: " + conflictingSubstitution);
    throw createNamespaceConflictException(module);
}

private void handleSymbolicNamespaceConflict(Entry namespaceEntry, Substitution currentSubstitution, 
                                           Substitution conflictingSubstitution, Module module) {
    System.err.println(currentSubstitution);
    System.err.println(namespaceEntry);
    System.err.println(conflictingSubstitution);
    System.err.println(namespaceEntry.getName());
    System.err.println(conflictingSubstitution);
    throw createNamespaceConflictException(module);
}

private void handleDefaultNamespaceConflict(Entry namespaceEntry, Substitution currentSubstitution, 
                                          Substitution conflictingSubstitution, Module module) {
    System.err.println(namespaceEntry);
    System.err.println(currentSubstitution);
    throw createNamespaceConflictException(module);
}

private IllegalStateException createNamespaceConflictException(Module module) {
    return new IllegalStateException("Name space conflict in module: " + module.getName() + 
                                   "\nConsider using #req instead of #namespace and use references.");
}