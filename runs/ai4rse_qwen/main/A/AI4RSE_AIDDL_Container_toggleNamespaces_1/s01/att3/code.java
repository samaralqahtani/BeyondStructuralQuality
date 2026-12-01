public void toggleNamespaces(boolean flag) {
    Map<Term, Substitution> substitutionMap = createNamespaceSubstitutionMap(flag);
    
    for (int i = moduleList.size() - 1; i >= 0; i--) {
        Module module = moduleList.get(i);
        Substitution moduleSubstitution = buildModuleSubstitution(module, substitutionMap);
        module.substitute(moduleSubstitution);
    }
}

private Map<Term, Substitution> createNamespaceSubstitutionMap(boolean flag) {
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

private Substitution buildModuleSubstitution(Module module, Map<Term, Substitution> substitutionMap) {
    Collection<Entry> namespaces = getModuleNamespaces(module);
    Substitution resultSubstitution = new Substitution(true);
    
    for (Entry namespaceEntry : namespaces) {
        processNamespaceEntry(namespaceEntry, resultSubstitution, substitutionMap, module);
    }
    
    return resultSubstitution;
}

private Collection<Entry> getModuleNamespaces(Module module) {
    Collection<Entry> namespaces = getMatchingEntries(module.getName(), Term.sym("#namespace"), null);
    namespaces.addAll(getMatchingEntries(module.getName(), Term.sym("#nms"), null));
    return namespaces;
}

private void processNamespaceEntry(Entry namespaceEntry, Substitution resultSubstitution, 
                                  Map<Term, Substitution> substitutionMap, Module module) {
    Term namespaceTerm = namespaceEntry.getValue();
    
    if (namespaceTerm instanceof TupleTerm) {
        handleTupleNamespace(namespaceEntry, resultSubstitution, module);
    } else if (namespaceTerm instanceof SymbolicTerm) {
        handleSymbolicNamespace(namespaceEntry, resultSubstitution, substitutionMap, module);
    } else {
        handleDefaultNamespace(namespaceEntry, resultSubstitution, module);
    }
}

private void handleTupleNamespace(Entry namespaceEntry, Substitution resultSubstitution, Module module) {
    Term namespaceTerm = namespaceEntry.getValue();
    Term namespaceName = namespaceTerm.get(0);
    Term namespaceTable = resolveReference(namespaceTerm.get(1).asRef());
    
    Substitution namespaceSubstitution = createSubstitutionFromTable(namespaceTable, namespaceName);
    
    if (!resultSubstitution.add(namespaceSubstitution)) {
        throwTupleNamespaceConflict(namespaceEntry, resultSubstitution, namespaceSubstitution, module);
    }
}

private Substitution createSubstitutionFromTable(Term namespaceTable, Term namespaceName) {
    Substitution namespaceSubstitution = new Substitution();
    for (Term entry : namespaceTable.asCollection()) {
        namespaceSubstitution.add(entry.get(namespaceName), entry.get(0));
    }
    return namespaceSubstitution;
}

private void handleSymbolicNamespace(Entry namespaceEntry, Substitution resultSubstitution, 
                                   Map<Term, Substitution> substitutionMap, Module module) {
    warnDeprecatedUsage(namespaceEntry);
    
    Term targetModuleName = resolveModuleAlias(module.getName(), namespaceEntry.getName());
    Substitution targetSubstitution = substitutionMap.get(targetModuleName);
    
    if (!resultSubstitution.add(targetSubstitution)) {
        throwSymbolicNamespaceConflict(namespaceEntry, resultSubstitution, targetSubstitution, module);
    }
}

private void handleDefaultNamespace(Entry namespaceEntry, Substitution resultSubstitution, Module module) {
    Term resolvedNamespaceTerm = namespaceEntry.getValue().resolve(this);
    Substitution namespaceSubstitution = new Substitution(resolvedNamespaceTerm);
    
    if (!resultSubstitution.add(namespaceSubstitution)) {
        throwDefaultNamespaceConflict(namespaceEntry, resultSubstitution, module);
    }
}

private void warnDeprecatedUsage(Entry namespaceEntry) {
    System.out.println("[Warning] Deprecated #nms/#namespace usage: " + namespaceEntry + 
                      ". Use (reference to) set of key-values instead.");
}

private void throwTupleNamespaceConflict(Entry namespaceEntry, Substitution resultSubstitution, 
                                        Substitution namespaceSubstitution, Module module) {
    System.err.println("Namespace term: " + namespaceEntry.getValue());
    System.err.println("Substitution before: " + resultSubstitution);
    System.err.println("Substitution failed: " + namespaceSubstitution);
    throw new IllegalStateException("Name space conflict in module: " + module.getName() + 
        "\nConsider using #req instead of #namespace and use references.");
}

private void throwSymbolicNamespaceConflict(Entry namespaceEntry, Substitution resultSubstitution, 
                                           Substitution targetSubstitution, Module module) {
    System.err.println(resultSubstitution);
    System.err.println(namespaceEntry);
    System.err.println(targetSubstitution);
    System.err.println(module.getName());
    throw new IllegalStateException("Name space conflict in module: " + module.getName() + 
        "\nConsider using #req instead of #namespace and use references.");
}

private void throwDefaultNamespaceConflict(Entry namespaceEntry, Substitution resultSubstitution, Module module) {
    System.err.println(namespaceEntry);
    System.err.println(resultSubstitution);
    throw new IllegalStateException("Name space " + namespaceEntry.getName() + 
        " creates conflict in module: " + module.getName() + 
        "\nConsider using #req instead of #namespace and use references or use a different namespace.");
}