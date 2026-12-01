public void toggleNamespaces(boolean flag) {
    Map<Term, Substitution> substitutionMap = buildSubstitutionMap(flag);
    processModulesWithNamespaces(substitutionMap);
}

private Map<Term, Substitution> buildSubstitutionMap(boolean flag) {
    Map<Term, Substitution> substitutionMap = new HashMap<>();
    for (Module module : moduleList) {
        Substitution substitution = module.getNamespaceSubstitution();
        if (!flag) {
            substitution = substitution.inverse();
        }
        substitutionMap.put(module.getName(), substitution);
    }
    return substitutionMap;
}

private void processModulesWithNamespaces(Map<Term, Substitution> substitutionMap) {
    // Process modules in reverse order
    for (int i = moduleList.size() - 1; i >= 0; i--) {
        Module module = moduleList.get(i);
        Substitution moduleSubstitution = buildModuleSubstitution(module, substitutionMap);
        module.substitute(moduleSubstitution);
    }
}

private Substitution buildModuleSubstitution(Module module, Map<Term, Substitution> substitutionMap) {
    Collection<Entry> namespaceEntries = collectNamespaceEntries(module);
    Substitution combinedSubstitution = new Substitution(true);
    
    for (Entry entry : namespaceEntries) {
        integrateNamespaceEntry(entry, module, substitutionMap, combinedSubstitution);
    }
    
    return combinedSubstitution;
}

private Collection<Entry> collectNamespaceEntries(Module module) {
    Collection<Entry> namespaces = getMatchingEntries(module.getName(), Term.sym("#namespace"), null);
    namespaces.addAll(getMatchingEntries(module.getName(), Term.sym("#nms"), null));
    return namespaces;
}

private void integrateNamespaceEntry(Entry namespaceEntry, Module module, 
                                   Map<Term, Substitution> substitutionMap, 
                                   Substitution combinedSubstitution) {
    Term value = namespaceEntry.getValue();
    
    if (value instanceof TupleTerm) {
        processTupleNamespace(namespaceEntry, module, combinedSubstitution);
    } else if (value instanceof SymbolicTerm) {
        processSymbolicNamespace(namespaceEntry, module, substitutionMap, combinedSubstitution);
    } else {
        processDefaultNamespace(namespaceEntry, module, combinedSubstitution);
    }
}

private void processTupleNamespace(Entry namespaceEntry, Module module, Substitution combinedSubstitution) {
    TupleTerm tuple = namespaceEntry.getValue().asTuple();
    Term namespaceName = tuple.get(0);
    Term tableReference = resolveReference(tuple.get(1).asRef());
    
    Substitution namespaceSubstitution = createSubstitutionFromTable(tableReference, namespaceName);
    
    if (!combinedSubstitution.add(namespaceSubstitution)) {
        handleNamespaceConflict(namespaceEntry, combinedSubstitution, namespaceSubstitution, module);
    }
}

private Substitution createSubstitutionFromTable(Term tableReference, Term namespaceName) {
    Substitution namespaceSubstitution = new Substitution();
    for (Term entry : tableReference.asCollection()) {
        namespaceSubstitution.add(entry.get(namespaceName), entry.get(0));
    }
    return namespaceSubstitution;
}

private void processSymbolicNamespace(Entry namespaceEntry, Module module,
                                    Map<Term, Substitution> substitutionMap, 
                                    Substitution combinedSubstitution) {
    System.out.println("[Warning] Deprecated #nms/#namespace usage: " + namespaceEntry + 
                      ". Use (reference to) set of key-values instead.");
    
    Term resolvedModuleName = resolveModuleAlias(module.getName(), namespaceEntry.getName());
    Substitution mappedSubstitution = substitutionMap.get(resolvedModuleName);
    
    if (!combinedSubstitution.add(mappedSubstitution)) {
        handleNamespaceConflict(namespaceEntry, combinedSubstitution, mappedSubstitution, module);
    }
}

private void processDefaultNamespace(Entry namespaceEntry, Module module, 
                                  Substitution combinedSubstitution) {
    Term resolvedTerm = namespaceEntry.getValue().resolve(this);
    Substitution namespaceSubstitution = new Substitution(resolvedTerm);
    
    if (!combinedSubstitution.add(namespaceSubstitution)) {
        handleNamespaceConflict(namespaceEntry, combinedSubstitution, namespaceSubstitution, module);
    }
}

private void handleNamespaceConflict(Entry namespaceEntry, Substitution currentSubstitution, 
                                   Substitution conflictingSubstitution, Module module) {
    System.err.println("Namespace term: " + namespaceEntry);
    System.err.println("Substitution before: " + currentSubstitution);
    System.err.println("Substitution failed: " + conflictingSubstitution);
    throw new IllegalStateException("Name space conflict in module: " + module.getName() + 
                                  "\nConsider using #req instead of #namespace and use references.");
}