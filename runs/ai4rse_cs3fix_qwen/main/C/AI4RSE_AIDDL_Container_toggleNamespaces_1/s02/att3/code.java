public void toggleNamespaces(boolean flag) {
    Map<Term, Substitution> substitutionMap = buildSubstitutionMap(flag);
    processAllModules(substitutionMap);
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

private void processAllModules(Map<Term, Substitution> substitutionMap) {
    for (int i = moduleList.size() - 1; i >= 0; i--) {
        Module module = moduleList.get(i);
        Collection<Entry> namespaceEntries = getNamespaceEntries(module);
        Substitution moduleSubstitution = createModuleSubstitution(module, namespaceEntries, substitutionMap);
        module.substitute(moduleSubstitution);
    }
}

private Collection<Entry> getNamespaceEntries(Module module) {
    Collection<Entry> namespaces = this.getMatchingEntries(module.getName(), Term.sym("#namespace"), null);
    namespaces.addAll(this.getMatchingEntries(module.getName(), Term.sym("#nms"), null));
    return namespaces;
}

private Substitution createModuleSubstitution(Module module, Collection<Entry> namespaces, 
                                              Map<Term, Substitution> substitutionMap) {
    Substitution resultSubstitution = new Substitution(true);
    for (Entry namespaceEntry : namespaces) {
        processNamespaceEntry(module, resultSubstitution, namespaceEntry, substitutionMap);
    }
    return resultSubstitution;
}

private void processNamespaceEntry(Module module, Substitution resultSubstitution, Entry namespaceEntry,
                                  Map<Term, Substitution> substitutionMap) {
    Term namespaceTerm = namespaceEntry.getValue();
    if (namespaceTerm instanceof TupleTerm) {
        processTupleNamespace(module, resultSubstitution, namespaceTerm);
    } else if (namespaceTerm instanceof SymbolicTerm) {
        processSymbolicNamespace(module, resultSubstitution, namespaceEntry, substitutionMap);
    } else {
        processDefaultNamespace(module, resultSubstitution, namespaceEntry);
    }
}

private void processTupleNamespace(Module module, Substitution resultSubstitution, Term namespaceTerm) {
    Term namespaceName = namespaceTerm.get(0);
    Term namespaceTable = this.resolveReference(namespaceTerm.get(1).asRef());

    Substitution namespaceSubstitution = new Substitution();
    for (Term entry : namespaceTable.asCollection()) {
        namespaceSubstitution.add(entry.get(namespaceName), entry.get(0));
    }

    if (!resultSubstitution.add(namespaceSubstitution)) {
        handleNamespaceConflict(module, namespaceTerm, resultSubstitution, namespaceSubstitution);
    }
}

private void processSymbolicNamespace(Module module, Substitution resultSubstitution, Entry namespaceEntry,
                                     Map<Term, Substitution> substitutionMap) {
    System.out.println("[Warning] Deprecated #nms/#namespace usage: " + namespaceEntry 
                       + ". Use (reference to) set of key-values instead.");
    Term targetModuleName = this.resolveModuleAlias(module.getName(), namespaceEntry.getName());
    Substitution targetSubstitution = substitutionMap.get(targetModuleName);
    
    if (!resultSubstitution.add(targetSubstitution)) {
        handleNamespaceConflict(module, namespaceEntry.getName(), resultSubstitution, targetSubstitution);
    }
}

private void processDefaultNamespace(Module module, Substitution resultSubstitution, Entry namespaceEntry) {
    Term resolvedNamespaceTerm = namespaceEntry.getValue().resolve(this);
    Substitution namespaceSubstitution = new Substitution(resolvedNamespaceTerm);
    
    if (!resultSubstitution.add(namespaceSubstitution)) {
        throw new IllegalStateException("Name space " + namespaceEntry.getName() + " creates conflict in module: " 
                                       + module.getName() + "\nConsider using #req instead of #namespace and use references "
                                       + "or use a different namespace.");
    }
}

private void handleNamespaceConflict(Module module, Term namespaceTerm, Substitution currentSubstitution, 
                                    Substitution conflictingSubstitution) {
    System.err.println("Namespace term: " + namespaceTerm);
    System.err.println("Substitution before: " + currentSubstitution);
    System.err.println("Substitution failed: " + conflictingSubstitution);
    throw new IllegalStateException("Name space conflict in module: " + module.getName() 
                                   + "\nConsider using #req instead of #namespace and use references.");
}