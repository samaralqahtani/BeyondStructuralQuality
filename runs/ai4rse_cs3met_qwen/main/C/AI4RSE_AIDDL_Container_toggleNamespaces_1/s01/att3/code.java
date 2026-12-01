public void toggleNamespaces(boolean flag) {
    Map<Term, Substitution> substitutionMap = buildSubstitutionMap(flag);
    processAllModules(substitutionMap);
}

private Map<Term, Substitution> buildSubstitutionMap(boolean flag) {
    Map<Term, Substitution> substitutionMap = new HashMap<>();
    for (Module module : moduleList) {
        Substitution namespaceSubstitution = module.getNamespaceSubstitution();
        if (!flag) {
            namespaceSubstitution = namespaceSubstitution.inverse();
        }
        substitutionMap.put(module.getName(), namespaceSubstitution);
    }
    return substitutionMap;
}

private void processAllModules(Map<Term, Substitution> substitutionMap) {
    // Process modules in reverse order
    for (int i = moduleList.size() - 1; i >= 0; i--) {
        Module module = moduleList.get(i);
        Substitution moduleSubstitution = processModuleNamespaces(module, substitutionMap);
        module.substitute(moduleSubstitution);
    }
}

private Substitution processModuleNamespaces(Module module, Map<Term, Substitution> substitutionMap) {
    Collection<Entry> namespaces = collectNamespaceEntries(module);
    return buildModuleSubstitution(namespaces, module, substitutionMap);
}

private Collection<Entry> collectNamespaceEntries(Module module) {
    Collection<Entry> namespaces = new ArrayList<>();
    namespaces.addAll(getMatchingEntries(module.getName(), Term.sym("#namespace"), null));
    namespaces.addAll(getMatchingEntries(module.getName(), Term.sym("#nms"), null));
    return namespaces;
}

private Substitution buildModuleSubstitution(Collection<Entry> namespaces, Module module, 
                                           Map<Term, Substitution> substitutionMap) {
    Substitution resultSubstitution = new Substitution(true);
    for (Entry namespaceEntry : namespaces) {
        addNamespaceToSubstitution(namespaceEntry, module, substitutionMap, resultSubstitution);
    }
    return resultSubstitution;
}

private void addNamespaceToSubstitution(Entry namespaceEntry, Module module, 
                                      Map<Term, Substitution> substitutionMap, 
                                      Substitution resultSubstitution) {
    Term namespaceTerm = namespaceEntry.getValue();
    
    if (namespaceTerm instanceof TupleTerm) {
        handleTupleNamespace(namespaceEntry, module, resultSubstitution);
    } else if (namespaceTerm instanceof SymbolicTerm) {
        handleSymbolicNamespace(namespaceEntry, module, substitutionMap, resultSubstitution);
    } else {
        handleDefaultNamespace(namespaceEntry, module, resultSubstitution);
    }
}

private void handleTupleNamespace(Entry namespaceEntry, Module module, Substitution resultSubstitution) {
    try {
        Term namespaceTerm = namespaceEntry.getValue();
        Term namespaceName = namespaceTerm.get(0);
        Term namespaceTable = this.resolveReference(namespaceTerm.get(1).asRef());
        
        Substitution namespaceSubstitution = createSubstitutionFromTable(namespaceTable, namespaceName);
        
        if (!resultSubstitution.add(namespaceSubstitution)) {
            reportAndThrowNamespaceConflict(namespaceEntry, resultSubstitution, 
                                          namespaceSubstitution, module);
        }
    } catch (Exception e) {
        throw new IllegalStateException("Failed to process tuple namespace in module: " + 
                                      module.getName(), e);
    }
}

private Substitution createSubstitutionFromTable(Term namespaceTable, Term namespaceName) {
    Substitution namespaceSubstitution = new Substitution();
    for (Term entry : namespaceTable.asCollection()) {
        namespaceSubstitution.add(entry.get(namespaceName), entry.get(0));
    }
    return namespaceSubstitution;
}

private void handleSymbolicNamespace(Entry namespaceEntry, Module module, 
                                   Map<Term, Substitution> substitutionMap, 
                                   Substitution resultSubstitution) {
    System.out.println("[Warning] Deprecated #nms/#namespace usage: " + namespaceEntry + 
                      ". Use (reference to) set of key-values instead.");
    
    Term resolvedModuleName = this.resolveModuleAlias(module.getName(), namespaceEntry.getName());
    Substitution mappedSubstitution = substitutionMap.get(resolvedModuleName);
    
    if (mappedSubstitution != null && !resultSubstitution.add(mappedSubstitution)) {
        reportAndThrowNamespaceConflict(namespaceEntry, resultSubstitution, 
                                      mappedSubstitution, module);
    }
}

private void handleDefaultNamespace(Entry namespaceEntry, Module module, Substitution resultSubstitution) {
    try {
        Term resolvedNamespaceTerm = namespaceEntry.getValue().resolve(this);
        Substitution namespaceSubstitution = new Substitution(resolvedNamespaceTerm);
        
        if (!resultSubstitution.add(namespaceSubstitution)) {
            reportAndThrowNamespaceConflict(namespaceEntry, resultSubstitution, 
                                           namespaceSubstitution, module);
        }
    } catch (Exception e) {
        throw new IllegalStateException("Failed to process default namespace " + 
                                      namespaceEntry.getName() + " in module: " + 
                                      module.getName(), e);
    }
}

private void reportAndThrowNamespaceConflict(Entry namespaceEntry, Substitution currentSubstitution, 
                                           Substitution conflictingSubstitution, Module module) {
    System.err.println("Namespace term: " + namespaceEntry.getValue());
    System.err.println("Substitution before: " + currentSubstitution);
    System.err.println("Substitution failed: " + conflictingSubstitution);
    throw new IllegalStateException("Name space conflict in module: " + module.getName() + 
                                  "\nConsider using #req instead of #namespace and use references.");
}