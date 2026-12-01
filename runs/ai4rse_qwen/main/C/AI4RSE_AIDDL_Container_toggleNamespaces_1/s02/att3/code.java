public void toggleNamespaces(boolean flag) {
    Map<Term, Substitution> substitutionMap = createSubstitutionMap(flag);
    processModulesInReverseOrder(substitutionMap);
}

private Map<Term, Substitution> createSubstitutionMap(boolean flag) {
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

private void processModulesInReverseOrder(Map<Term, Substitution> substitutionMap) {
    for (int i = moduleList.size() - 1; i >= 0; i--) {
        Module module = moduleList.get(i);
        Substitution moduleSubstitution = createModuleSubstitution(module, substitutionMap);
        module.substitute(moduleSubstitution);
    }
}

private Substitution createModuleSubstitution(Module module, Map<Term, Substitution> substitutionMap) {
    Substitution resultSubstitution = new Substitution(true);
    Collection<Entry> namespaces = getNamespaceEntries(module);
    
    for (Entry namespaceEntry : namespaces) {
        addToSubstitution(resultSubstitution, namespaceEntry, module, substitutionMap);
    }
    return resultSubstitution;
}

private Collection<Entry> getNamespaceEntries(Module module) {
    Collection<Entry> namespaces = getMatchingEntries(module.getName(), Term.sym("#namespace"), null);
    namespaces.addAll(getMatchingEntries(module.getName(), Term.sym("#nms"), null));
    return namespaces;
}

private void addToSubstitution(Substitution resultSubstitution, Entry namespaceEntry, 
                              Module module, Map<Term, Substitution> substitutionMap) {
    Term namespaceValue = namespaceEntry.getValue();
    
    if (namespaceValue instanceof TupleTerm) {
        handleTupleNamespace(resultSubstitution, namespaceEntry, module);
    } else if (namespaceValue instanceof SymbolicTerm) {
        handleSymbolicNamespace(resultSubstitution, namespaceEntry, module, substitutionMap);
    } else {
        handleDefaultNamespace(resultSubstitution, namespaceEntry, module);
    }
}

private void handleTupleNamespace(Substitution resultSubstitution, Entry namespaceEntry, Module module) {
    TupleTerm tupleTerm = (TupleTerm) namespaceEntry.getValue();
    Term namespaceName = tupleTerm.get(0);
    Term namespaceTableReference = tupleTerm.get(1);
    
    Term resolvedTable = resolveReference(namespaceTableReference.asRef());
    Substitution namespaceSubstitution = buildSubstitutionFromTable(resolvedTable, namespaceName);
    
    if (!resultSubstitution.add(namespaceSubstitution)) {
        handleNamespaceConflict(namespaceEntry.getValue(), resultSubstitution, 
                               namespaceSubstitution, module.getName());
    }
}

private Substitution buildSubstitutionFromTable(Term table, Term namespaceName) {
    Substitution substitution = new Substitution();
    for (Term entry : table.asCollection()) {
        substitution.add(entry.get(namespaceName), entry.get(0));
    }
    return substitution;
}

private void handleSymbolicNamespace(Substitution resultSubstitution, Entry namespaceEntry, 
                                   Module module, Map<Term, Substitution> substitutionMap) {
    System.out.println("[Warning] Deprecated #nms/#namespace usage: " + namespaceEntry + 
                      ". Use (reference to) set of key-values instead.");
    
    Term targetModuleName = resolveModuleAlias(module.getName(), namespaceEntry.getName());
    Substitution targetSubstitution = substitutionMap.get(targetModuleName);
    
    if (!resultSubstitution.add(targetSubstitution)) {
        handleDeprecatedNamespaceConflict(substitutionMap, namespaceEntry, resultSubstitution, 
                                         targetModuleName, module.getName());
    }
}

private void handleDefaultNamespace(Substitution resultSubstitution, Entry namespaceEntry, Module module) {
    Term resolvedTerm = namespaceEntry.getValue().resolve(this);
    Substitution namespaceSubstitution = new Substitution(resolvedTerm);
    
    if (!resultSubstitution.add(namespaceSubstitution)) {
        handleDefaultNamespaceConflict(namespaceEntry, resultSubstitution, module.getName());
    }
}

private void handleNamespaceConflict(Term namespaceTerm, Substitution currentSubstitution, 
                                   Substitution failedSubstitution, Term moduleName) {
    System.err.println("Namespace term: " + namespaceTerm);
    System.err.println("Substitution before: " + currentSubstitution);
    System.err.println("Substitution failed: " + failedSubstitution);
    throw new IllegalStateException("Name space conflict in module: " + moduleName + 
                                  "\nConsider using #req instead of #namespace and use references.");
}

private void handleDeprecatedNamespaceConflict(Map<Term, Substitution> substitutionMap, Entry namespaceEntry, 
                                              Substitution currentSubstitution, Term targetModuleName, 
                                              Term moduleName) {
    System.err.println(substitutionMap);
    System.err.println(namespaceEntry);
    System.err.println(currentSubstitution);
    System.err.println(targetModuleName);
    System.err.println(substitutionMap.get(targetModuleName));
    throw new IllegalStateException("Name space conflict in module: " + moduleName + 
                                  "\nConsider using #req instead of #namespace and use references.");
}

private void handleDefaultNamespaceConflict(Entry namespaceEntry, Substitution currentSubstitution, 
                                          Term moduleName) {
    System.err.println(namespaceEntry);
    System.err.println(currentSubstitution);
    throw new IllegalStateException("Name space " + namespaceEntry.getName() + 
                                  " creates conflict in module: " + moduleName + 
                                  "\nConsider using #req instead of #namespace and use references " +
                                  "or use a different namespace.");
}