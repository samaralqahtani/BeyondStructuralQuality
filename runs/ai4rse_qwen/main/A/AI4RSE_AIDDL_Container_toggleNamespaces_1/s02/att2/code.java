public void toggleNamespaces(boolean flag) {
    Map<Term, Substitution> substitutionMap = createSubstitutionMap(flag);
    
    for (int i = moduleList.size() - 1; i >= 0; i--) {
        Module module = moduleList.get(i);
        Substitution namespaceSubstitution = createModuleNamespaceSubstitution(module, substitutionMap);
        module.substitute(namespaceSubstitution);
    }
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

private Substitution createModuleNamespaceSubstitution(Module module, Map<Term, Substitution> substitutionMap) {
    Collection<Entry> namespaceEntries = collectNamespaceEntries(module);
    Substitution resultSubstitution = new Substitution(true);
    
    for (Entry namespaceEntry : namespaceEntries) {
        processNamespaceEntry(namespaceEntry, module, substitutionMap, resultSubstitution);
    }
    
    return resultSubstitution;
}

private Collection<Entry> collectNamespaceEntries(Module module) {
    Collection<Entry> namespaceEntries = getMatchingEntries(module.getName(), Term.sym("#namespace"), null);
    namespaceEntries.addAll(getMatchingEntries(module.getName(), Term.sym("#nms"), null));
    return namespaceEntries;
}

private void processNamespaceEntry(Entry namespaceEntry, Module module, 
                                 Map<Term, Substitution> substitutionMap, Substitution resultSubstitution) {
    Term namespaceValue = namespaceEntry.getValue();
    
    if (namespaceValue instanceof TupleTerm) {
        processTupleNamespaceEntry(namespaceEntry, module, resultSubstitution);
    } else if (namespaceValue instanceof SymbolicTerm) {
        processSymbolicNamespaceEntry(namespaceEntry, module, substitutionMap, resultSubstitution);
    } else {
        processDefaultNamespaceEntry(namespaceEntry, module, resultSubstitution);
    }
}

private void processTupleNamespaceEntry(Entry namespaceEntry, Module module, Substitution resultSubstitution) {
    TupleTerm tupleTerm = (TupleTerm) namespaceEntry.getValue();
    Term namespaceName = tupleTerm.get(0);
    Term namespaceTable = resolveReference(tupleTerm.get(1).asRef());
    
    Substitution namespaceSubstitution = createSubstitutionFromTable(namespaceName, namespaceTable);
    
    if (!resultSubstitution.add(namespaceSubstitution)) {
        handleTupleNamespaceConflict(namespaceEntry, resultSubstitution, namespaceSubstitution, module);
    }
}

private Substitution createSubstitutionFromTable(Term namespaceName, Term namespaceTable) {
    Substitution namespaceSubstitution = new Substitution();
    
    for (Term entry : namespaceTable.asCollection()) {
        namespaceSubstitution.add(entry.get(namespaceName), entry.get(0));
    }
    
    return namespaceSubstitution;
}

private void processSymbolicNamespaceEntry(Entry namespaceEntry, Module module, 
                                         Map<Term, Substitution> substitutionMap, Substitution resultSubstitution) {
    System.out.println("[Warning] Deprecated #nms/#namespace usage: " + namespaceEntry + 
                      ". Use (reference to) set of key-values instead.");
    
    Term resolvedModuleName = resolveModuleAlias(module.getName(), namespaceEntry.getName());
    Substitution mappedSubstitution = substitutionMap.get(resolvedModuleName);
    
    if (!resultSubstitution.add(mappedSubstitution)) {
        handleSymbolicNamespaceConflict(namespaceEntry, resultSubstitution, mappedSubstitution, module);
    }
}

private void processDefaultNamespaceEntry(Entry namespaceEntry, Module module, Substitution resultSubstitution) {
    Term resolvedNamespaceTerm = namespaceEntry.getValue().resolve(this);
    Substitution namespaceSubstitution = new Substitution(resolvedNamespaceTerm);
    
    if (!resultSubstitution.add(namespaceSubstitution)) {
        handleDefaultNamespaceConflict(namespaceEntry, resultSubstitution, namespaceSubstitution, module);
    }
}

private void handleTupleNamespaceConflict(Entry namespaceEntry, Substitution currentSubstitution,
                                        Substitution failedSubstitution, Module module) {
    System.err.println("Namespace term: " + namespaceEntry.getValue());
    System.err.println("Substitution before: " + currentSubstitution);
    System.err.println("Substitution failed: " + failedSubstitution);
    throw new IllegalStateException("Name space conflict in module: " + module.getName() + 
                                  "\nConsider using #req instead of #namespace and use references.");
}

private void handleSymbolicNamespaceConflict(Entry namespaceEntry, Substitution currentSubstitution,
                                           Substitution failedSubstitution, Module module) {
    System.err.println(currentSubstitution);
    System.err.println(namespaceEntry);
    System.err.println(currentSubstitution);
    System.err.println(failedSubstitution);
    System.err.println(namespaceEntry.getName());
    System.err.println(failedSubstitution);
    throw new IllegalStateException("Name space conflict in module: " + module.getName() + 
                                  "\nConsider using #req instead of #namespace and use references.");
}

private void handleDefaultNamespaceConflict(Entry namespaceEntry, Substitution currentSubstitution,
                                          Substitution failedSubstitution, Module module) {
    System.err.println(namespaceEntry);
    System.err.println(currentSubstitution);
    throw new IllegalStateException("Name space " + namespaceEntry.getName() + 
                                  " creates conflict in module: " + module.getName() + 
                                  "\nConsider using #req instead of #namespace and use references or use a different namespace.");
}