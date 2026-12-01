public void toggleNamespaces(boolean flag) {
    Map<Term, Substitution> substitutionMap = buildSubstitutionMap(flag);
    applyNamespaceSubstitutions(substitutionMap);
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

private void applyNamespaceSubstitutions(Map<Term, Substitution> substitutionMap) {
    for (int i = moduleList.size() - 1; i >= 0; i--) {
        Module module = moduleList.get(i);
        Collection<Entry> namespaces = getNamespaceEntries(module);
        Substitution moduleSubstitution = createModuleSubstitution(module, namespaces, substitutionMap);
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
    Substitution result = new Substitution(true);
    for (Entry namespace : namespaces) {
        processNamespaceEntry(module, namespace, result, substitutionMap);
    }
    return result;
}

private void processNamespaceEntry(Module module, Entry namespace, Substitution substitution, 
                                  Map<Term, Substitution> substitutionMap) {
    Term namespaceTerm = namespace.getValue();
    
    if (namespaceTerm instanceof TupleTerm) {
        processTupleNamespace(module, namespace, substitution, namespaceTerm);
    } else if (namespaceTerm instanceof SymbolicTerm) {
        processSymbolicNamespace(module, namespace, substitution, substitutionMap);
    } else {
        processDefaultNamespace(module, namespace, substitution);
    }
}

private void processTupleNamespace(Module module, Entry namespace, Substitution substitution, 
                                  Term namespaceTerm) {
    Term namespaceName = namespaceTerm.get(0);
    Term namespaceTable = this.resolveReference(namespaceTerm.get(1).asRef());
    
    Substitution namespaceSubstitution = new Substitution();
    for (Term entry : namespaceTable.asCollection()) {
        namespaceSubstitution.add(entry.get(namespaceName), entry.get(0));
    }
    
    if (!substitution.add(namespaceSubstitution)) {
        handleNamespaceConflict(module, namespace, substitution, namespaceSubstitution,
                "Name space conflict in module: " + module.getName() + 
                "\nConsider using #req instead of #namespace and use references.");
    }
}

private void processSymbolicNamespace(Module module, Entry namespace, Substitution substitution, 
                                     Map<Term, Substitution> substitutionMap) {
    System.out.println("[Warning] Deprecated #nms/#namespace usage: " + namespace + 
                      ". Use (reference to) set of key-values instead.");
    
    Term namespaceModuleName = this.resolveModuleAlias(module.getName(), namespace.getName());
    Substitution mappedSubstitution = substitutionMap.get(namespaceModuleName);
    
    if (!substitution.add(mappedSubstitution)) {
        handleNamespaceConflict(module, namespace, substitution, mappedSubstitution,
                "Name space conflict in module: " + module.getName() + 
                "\nConsider using #req instead of #namespace and use references.");
    }
}

private void processDefaultNamespace(Module module, Entry namespace, Substitution substitution) {
    Term resolvedNamespaceTerm = namespace.getValue().resolve(this);
    Substitution namespaceSubstitution = new Substitution(resolvedNamespaceTerm);
    
    if (!substitution.add(namespaceSubstitution)) {
        handleNamespaceConflict(module, namespace, substitution, namespaceSubstitution,
                "Name space " + namespace.getName() + " creates conflict in module: " + 
                module.getName() + 
                "\nConsider using #req instead of #namespace and use references or use a different namespace.");
    }
}

private void handleNamespaceConflict(Module module, Entry namespace, Substitution substitution, 
                                    Substitution failedSubstitution, String message) {
    System.err.println("Namespace term: " + namespace);
    System.err.println("Substitution before: " + substitution);
    System.err.println("Substitution failed: " + failedSubstitution);
    throw new IllegalStateException(message);
}