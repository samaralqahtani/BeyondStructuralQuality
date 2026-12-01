public void toggleNamespaces(boolean flag) {
    Map<Term, Substitution> substitutionMap = createSubstitutionMap(flag);
    applyNamespaceSubstitutions(substitutionMap);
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

private void applyNamespaceSubstitutions(Map<Term, Substitution> substitutionMap) {
    for (int i = moduleList.size() - 1; i >= 0; i--) {
        Module module = moduleList.get(i);
        Collection<Entry> namespaceEntries = getNamespaceEntries(module);
        Substitution moduleSubstitution = buildModuleSubstitution(module, namespaceEntries, substitutionMap);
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
        addNamespaceToSubstitution(module, namespace, result, substitutionMap);
    }
    return result;
}

private void addNamespaceToSubstitution(Module module, Entry namespace, Substitution substitution, 
                                      Map<Term, Substitution> substitutionMap) {
    Term namespaceValue = namespace.getValue();
    
    if (namespaceValue instanceof TupleTerm) {
        processTupleNamespace(module, namespace, substitution);
    } else if (namespaceValue instanceof SymbolicTerm) {
        processSymbolicNamespace(module, namespace, substitution, substitutionMap);
    } else {
        processDefaultNamespace(module, namespace, substitution);
    }
}

private void processTupleNamespace(Module module, Entry namespace, Substitution substitution) {
    TupleTerm tuple = (TupleTerm) namespace.getValue();
    Term namespaceName = tuple.get(0);
    Term tableReference = tuple.get(1).asRef();
    Term namespaceTable = this.resolveReference(tableReference);
    
    Substitution namespaceSubstitution = createSubstitutionFromTable(namespaceTable, namespaceName);
    
    if (!substitution.add(namespaceSubstitution)) {
        reportAndThrowNamespaceConflict(module, namespace, substitution, namespaceSubstitution,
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

private void processSymbolicNamespace(Module module, Entry namespace, Substitution substitution, 
                                   Map<Term, Substitution> substitutionMap) {
    System.out.println("[Warning] Deprecated #nms/#namespace usage: " + namespace + 
                      ". Use (reference to) set of key-values instead.");
    
    Term targetModuleName = this.resolveModuleAlias(module.getName(), namespace.getName());
    Substitution targetSubstitution = substitutionMap.get(targetModuleName);
    
    if (!substitution.add(targetSubstitution)) {
        reportAndThrowNamespaceConflict(module, namespace, substitution, targetSubstitution,
                "Name space conflict in module: " + module.getName() + 
                "\nConsider using #req instead of #namespace and use references.");
    }
}

private void processDefaultNamespace(Module module, Entry namespace, Substitution substitution) {
    Term resolvedNamespaceTerm = namespace.getValue().resolve(this);
    Substitution namespaceSubstitution = new Substitution(resolvedNamespaceTerm);
    
    if (!substitution.add(namespaceSubstitution)) {
        reportAndThrowNamespaceConflict(module, namespace, substitution, namespaceSubstitution,
                "Name space " + namespace.getName() + " creates conflict in module: " + 
                module.getName() + "\nConsider using #req instead of #namespace and use references " +
                "or use a different namespace.");
    }
}

private void reportAndThrowNamespaceConflict(Module module, Entry namespace, Substitution currentSubstitution, 
                                           Substitution conflictingSubstitution, String message) {
    System.err.println("Namespace term: " + namespace);
    System.err.println("Substitution before: " + currentSubstitution);
    System.err.println("Substitution failed: " + conflictingSubstitution);
    throw new IllegalStateException(message);
}