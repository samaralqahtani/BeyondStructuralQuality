public void toggleNamespaces(boolean flag) {
    Map<Term, Substitution> substitutionMap = buildSubstitutionMap(flag);
    processModules(substitutionMap);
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

private void processModules(Map<Term, Substitution> substitutionMap) {
    for (int i = moduleList.size() - 1; i >= 0; i--) {
        Module module = moduleList.get(i);
        Substitution moduleSubstitution = createModuleSubstitution(module, substitutionMap);
        module.substitute(moduleSubstitution);
    }
}

private Substitution createModuleSubstitution(Module module, Map<Term, Substitution> substitutionMap) {
    Collection<Entry> namespaces = getNamespaceEntries(module);
    Substitution resultSubstitution = new Substitution(true);
    
    for (Entry namespaceEntry : namespaces) {
        processNamespaceEntry(namespaceEntry, module, substitutionMap, resultSubstitution);
    }
    
    return resultSubstitution;
}

private Collection<Entry> getNamespaceEntries(Module module) {
    Collection<Entry> namespaces = this.getMatchingEntries(module.getName(), Term.sym("#namespace"), null);
    namespaces.addAll(this.getMatchingEntries(module.getName(), Term.sym("#nms"), null));
    return namespaces;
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
    
    Substitution namespaceSubstitution = buildNamespaceSubstitution(namespaceTable, namespaceName);
    
    if (!resultSubstitution.add(namespaceSubstitution)) {
        handleNamespaceConflict(namespaceEntry, resultSubstitution, namespaceSubstitution, module);
    }
}

private Substitution buildNamespaceSubstitution(Term namespaceTable, Term namespaceName) {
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
        handleSymbolicNamespaceConflict(substitutionMap, namespaceEntry, resultSubstitution, 
                                       mappedSubstitution, resolvedModuleName, module);
    }
}

private void processDefaultNamespace(Entry namespaceEntry, Module module, Substitution resultSubstitution) {
    Term resolvedTerm = namespaceEntry.getValue().resolve(this);
    Substitution namespaceSubstitution = new Substitution(resolvedTerm);
    
    if (!resultSubstitution.add(namespaceSubstitution)) {
        handleDefaultNamespaceConflict(namespaceEntry, resultSubstitution, module);
    }
}

private void handleNamespaceConflict(Entry namespaceEntry, Substitution resultSubstitution,
                                   Substitution namespaceSubstitution, Module module) {
    System.err.println("Namespace term: " + namespaceEntry.getValue());
    System.err.println("Substitution before: " + resultSubstitution);
    System.err.println("Substitution failed: " + namespaceSubstitution);
    throw new IllegalStateException("Name space conflict in module: " + module.getName() +
                                  "\nConsider using #req instead of #namespace and use references.");
}

private void handleSymbolicNamespaceConflict(Map<Term, Substitution> substitutionMap, Entry namespaceEntry,
                                           Substitution resultSubstitution, Substitution mappedSubstitution,
                                           Term resolvedModuleName, Module module) {
    System.err.println(substitutionMap);
    System.err.println(namespaceEntry);
    System.err.println(resultSubstitution);
    System.err.println(resolvedModuleName);
    System.err.println(mappedSubstitution);
    throw new IllegalStateException("Name space conflict in module: " + module.getName() +
                                  "\nConsider using #req instead of #namespace and use references.");
}

private void handleDefaultNamespaceConflict(Entry namespaceEntry, Substitution resultSubstitution, Module module) {
    System.err.println(namespaceEntry);
    System.err.println(resultSubstitution);
    throw new IllegalStateException("Name space " + namespaceEntry.getName() + " creates conflict in module: " + 
                                  module.getName() + "\nConsider using #req instead of #namespace and use references or use a different namespace.");
}