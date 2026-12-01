public void toggleNamespaces(boolean flag) {
    Map<Term, Substitution> substitutionMap = buildSubstitutionMap(flag);
    
    for (int i = moduleList.size() - 1; i >= 0; i--) {
        Module module = moduleList.get(i);
        Substitution moduleSubstitution = buildModuleSubstitution(module, substitutionMap);
        module.substitute(moduleSubstitution);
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

private Substitution buildModuleSubstitution(Module module, Map<Term, Substitution> substitutionMap) {
    Collection<Entry> namespaces = getModuleNamespaces(module);
    Substitution resultSubstitution = new Substitution(true);
    
    for (Entry namespace : namespaces) {
        processNamespaceEntry(namespace, module, substitutionMap, resultSubstitution);
    }
    
    return resultSubstitution;
}

private Collection<Entry> getModuleNamespaces(Module module) {
    Collection<Entry> namespaces = getMatchingEntries(module.getName(), Term.sym("#namespace"), null);
    namespaces.addAll(getMatchingEntries(module.getName(), Term.sym("#nms"), null));
    return namespaces;
}

private void processNamespaceEntry(Entry namespace, Module module, 
                                Map<Term, Substitution> substitutionMap, 
                                Substitution resultSubstitution) {
    Term namespaceTerm = namespace.getValue();
    
    if (namespaceTerm instanceof TupleTerm) {
        processTupleNamespace(namespace, module, namespaceTerm, resultSubstitution);
    } else if (namespaceTerm instanceof SymbolicTerm) {
        processSymbolicNamespace(namespace, module, substitutionMap, resultSubstitution);
    } else {
        processDefaultNamespace(namespace, module, resultSubstitution);
    }
}

private void processTupleNamespace(Entry namespace, Module module, 
                                 Term namespaceTerm, Substitution resultSubstitution) {
    Term namespaceName = namespaceTerm.get(0);
    Term namespaceTable = resolveReference(namespaceTerm.get(1).asRef());
    
    Substitution namespaceSubstitution = new Substitution();
    for (Term entry : namespaceTable.asCollection()) {
        namespaceSubstitution.add(entry.get(namespaceName), entry.get(0));
    }
    
    if (!resultSubstitution.add(namespaceSubstitution)) {
        handleNamespaceConflict(namespace, resultSubstitution, namespaceSubstitution, module);
    }
}

private void processSymbolicNamespace(Entry namespace, Module module,
                                    Map<Term, Substitution> substitutionMap,
                                    Substitution resultSubstitution) {
    System.out.println("[Warning] Deprecated #nms/#namespace usage: " + namespace + ". Use (reference to) set of key-values instead.");
    Term namespaceModuleName = resolveModuleAlias(module.getName(), namespace.getName());
    
    if (!resultSubstitution.add(substitutionMap.get(namespaceModuleName))) {
        handleNamespaceConflict(namespace, resultSubstitution, substitutionMap.get(namespaceModuleName), module);
    }
}

private void processDefaultNamespace(Entry namespace, Module module, 
                                   Substitution resultSubstitution) {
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