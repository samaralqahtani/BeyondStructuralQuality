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
        Collection<Entry> namespaces = getModuleNamespaces(module);
        Substitution moduleSubstitution = createModuleSubstitution(namespaces, substitutionMap, module);
        module.substitute(moduleSubstitution);
    }
}

private Collection<Entry> getModuleNamespaces(Module module) {
    Collection<Entry> namespaces = new ArrayList<>();
    namespaces.addAll(this.getMatchingEntries(module.getName(), Term.sym("#namespace"), null));
    namespaces.addAll(this.getMatchingEntries(module.getName(), Term.sym("#nms"), null));
    return namespaces;
}

private Substitution createModuleSubstitution(Collection<Entry> namespaces, 
                                              Map<Term, Substitution> substitutionMap, 
                                              Module module) {
    Substitution resultSubstitution = new Substitution(true);
    
    for (Entry namespace : namespaces) {
        processNamespaceEntry(namespace, resultSubstitution, substitutionMap, module);
    }
    
    return resultSubstitution;
}

private void processNamespaceEntry(Entry namespace, Substitution resultSubstitution,
                                  Map<Term, Substitution> substitutionMap, Module module) {
    Term namespaceTerm = namespace.getValue();
    
    if (namespaceTerm instanceof TupleTerm) {
        processTupleNamespace(namespace, resultSubstitution, module);
    } else if (namespaceTerm instanceof SymbolicTerm) {
        processSymbolicNamespace(namespace, resultSubstitution, substitutionMap, module);
    } else {
        processDefaultNamespace(namespace, resultSubstitution, module);
    }
}

private void processTupleNamespace(Entry namespace, Substitution resultSubstitution, Module module) {
    Term namespaceTerm = namespace.getValue();
    Term namespaceName = namespaceTerm.get(0);
    Term namespaceTable = this.resolveReference(namespaceTerm.get(1).asRef());
    
    Substitution namespaceSubstitution = buildNamespaceSubstitution(namespaceTable, namespaceName);
    
    if (!resultSubstitution.add(namespaceSubstitution)) {
        handleNamespaceConflict(namespace, resultSubstitution, namespaceSubstitution, module);
    }
}

private Substitution buildNamespaceSubstitution(Term namespaceTable, Term namespaceName) {
    Substitution namespaceSubstitution = new Substitution();
    for (Term entry : namespaceTable.asCollection()) {
        namespaceSubstitution.add(entry.get(namespaceName), entry.get(0));
    }
    return namespaceSubstitution;
}

private void processSymbolicNamespace(Entry namespace, Substitution resultSubstitution,
                                     Map<Term, Substitution> substitutionMap, Module module) {
    System.out.println("[Warning] Deprecated #nms/#namespace usage: " + namespace + ". Use (reference to) set of key-values instead.");
    Term namespaceModuleName = this.resolveModuleAlias(module.getName(), namespace.getName());
    
    Substitution substitutionToAdd = substitutionMap.get(namespaceModuleName);
    if (!resultSubstitution.add(substitutionToAdd)) {
        handleNamespaceConflict(namespace, resultSubstitution, substitutionToAdd, module);
    }
}

private void processDefaultNamespace(Entry namespace, Substitution resultSubstitution, Module module) {
    Term resolvedNamespaceTerm = namespace.getValue().resolve(this);
    Substitution namespaceSubstitution = new Substitution(resolvedNamespaceTerm);
    
    if (!resultSubstitution.add(namespaceSubstitution)) {
        handleNamespaceConflict(namespace, resultSubstitution, namespaceSubstitution, module);
    }
}

private void handleNamespaceConflict(Entry namespace, Substitution currentSubstitution, 
                                     Substitution conflictingSubstitution, Module module) {
    System.err.println("Namespace term: " + namespace);
    System.err.println("Substitution before: " + currentSubstitution);
    System.err.println("Substitution failed: " + conflictingSubstitution);
    throw new IllegalStateException("Name space conflict in module: " + module.getName() + 
                                    "\nConsider using #req instead of #namespace and use references.");
}