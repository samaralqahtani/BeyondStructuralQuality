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
        Collection<Entry> namespaces = getNamespaceEntries(module);
        Substitution moduleSubstitution = buildModuleSubstitution(module, namespaces, substitutionMap);
        module.substitute(moduleSubstitution);
    }
}

private Collection<Entry> getNamespaceEntries(Module module) {
    Collection<Entry> namespaces = this.getMatchingEntries(module.getName(), Term.sym("#namespace"), null);
    namespaces.addAll(this.getMatchingEntries(module.getName(), Term.sym("#nms"), null));
    return namespaces;
}

private Substitution buildModuleSubstitution(Module module, Collection<Entry> namespaces, 
                                             Map<Term, Substitution> substitutionMap) {
    Substitution result = new Substitution(true);
    for (Entry namespace : namespaces) {
        addToSubstitution(result, module, namespace, substitutionMap);
    }
    return result;
}

private void addToSubstitution(Substitution target, Module module, Entry namespace, 
                              Map<Term, Substitution> substitutionMap) {
    Term namespaceTerm = namespace.getValue();
    
    if (namespaceTerm instanceof TupleTerm) {
        handleTupleNamespace(target, module, namespace, namespaceTerm);
    } else if (namespaceTerm instanceof SymbolicTerm) {
        handleSymbolicNamespace(target, module, namespace, substitutionMap);
    } else {
        handleDefaultNamespace(target, module, namespace);
    }
}

private void handleTupleNamespace(Substitution target, Module module, Entry namespace, Term namespaceTerm) {
    Term namespaceName = namespaceTerm.get(0);
    Term namespaceTable = this.resolveReference(namespaceTerm.get(1).asRef());
    
    Substitution namespaceSubstitution = createSubstitutionFromTable(namespaceTable, namespaceName);
    
    if (!target.add(namespaceSubstitution)) {
        reportAndThrowNamespaceConflict(module, namespace, target, namespaceSubstitution,
                "Name space conflict in module: " + module.getName() + 
                "\nConsider using #req instead of #namespace and use references.");
    }
}

private Substitution createSubstitutionFromTable(Term namespaceTable, Term namespaceName) {
    Substitution namespaceSubstitution = new Substitution();
    for (Term entry : namespaceTable.asCollection()) {
        namespaceSubstitution.add(entry.get(namespaceName), entry.get(0));
    }
    return namespaceSubstitution;
}

private void handleSymbolicNamespace(Substitution target, Module module, Entry namespace, 
                                    Map<Term, Substitution> substitutionMap) {
    System.out.println("[Warning] Deprecated #nms/#namespace usage: " + namespace + 
                      ". Use (reference to) set of key-values instead.");
    
    Term namespaceModuleName = this.resolveModuleAlias(module.getName(), namespace.getName());
    Substitution mappedSubstitution = substitutionMap.get(namespaceModuleName);
    
    if (!target.add(mappedSubstitution)) {
        reportAndThrowNamespaceConflict(module, namespace, target, mappedSubstitution,
                "Name space conflict in module: " + module.getName() + 
                "\nConsider using #req instead of #namespace and use references.");
    }
}

private void handleDefaultNamespace(Substitution target, Module module, Entry namespace) {
    Term resolvedNamespaceTerm = namespace.getValue().resolve(this);
    Substitution namespaceSubstitution = new Substitution(resolvedNamespaceTerm);
    
    if (!target.add(namespaceSubstitution)) {
        reportAndThrowNamespaceConflict(module, namespace, target, namespaceSubstitution,
                "Name space " + namespace.getName() + " creates conflict in module: " + 
                module.getName() + 
                "\nConsider using #req instead of #namespace and use references or use a different namespace.");
    }
}

private void reportAndThrowNamespaceConflict(Module module, Entry namespace, Substitution currentSubstitution, 
                                           Substitution failedSubstitution, String message) {
    System.err.println("Namespace term: " + namespace);
    System.err.println("Substitution before: " + currentSubstitution);
    System.err.println("Substitution failed: " + failedSubstitution);
    throw new IllegalStateException(message);
}