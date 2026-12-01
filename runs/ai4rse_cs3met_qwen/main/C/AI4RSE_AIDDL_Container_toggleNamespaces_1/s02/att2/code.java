public void toggleNamespaces(boolean flag) {
    Map<Term, Substitution> substitutionMap = createSubstitutionMap(flag);
    moduleList.stream()
              .sorted((m1, m2) -> Integer.compare(getModuleIndex(m2), getModuleIndex(m1)))
              .forEach(module -> applyNamespaceSubstitution(module, substitutionMap));
}

private Map<Term, Substitution> createSubstitutionMap(boolean flag) {
    Map<Term, Substitution> map = new HashMap<>();
    for (Module module : moduleList) {
        Substitution sub = module.getNamespaceSubstitution();
        if (!flag) {
            sub = sub.inverse();
        }
        map.put(module.getName(), sub);
    }
    return map;
}

private int getModuleIndex(Module module) {
    return moduleList.indexOf(module);
}

private void applyNamespaceSubstitution(Module module, Map<Term, Substitution> substitutionMap) {
    Collection<Entry> namespaces = collectNamespaceEntries(module);
    Substitution combinedSubstitution = new Substitution(true);
    
    namespaces.forEach(namespace -> 
        integrateNamespaceIntoSubstitution(namespace, module, substitutionMap, combinedSubstitution)
    );
    
    module.substitute(combinedSubstitution);
}

private Collection<Entry> collectNamespaceEntries(Module module) {
    Collection<Entry> namespaces = getMatchingEntries(module.getName(), Term.sym("#namespace"), null);
    namespaces.addAll(getMatchingEntries(module.getName(), Term.sym("#nms"), null));
    return namespaces;
}

private void integrateNamespaceIntoSubstitution(Entry namespace, Module module, 
                                               Map<Term, Substitution> substitutionMap, 
                                               Substitution combinedSubstitution) {
    Term value = namespace.getValue();
    
    if (value instanceof TupleTerm) {
        handleTupleNamespace(namespace, module, combinedSubstitution);
    } else if (value instanceof SymbolicTerm) {
        handleSymbolicNamespace(namespace, module, substitutionMap, combinedSubstitution);
    } else {
        handleDefaultNamespace(namespace, module, combinedSubstitution);
    }
}

private void handleTupleNamespace(Entry namespace, Module module, Substitution combinedSubstitution) {
    Term tuple = namespace.getValue();
    Term name = tuple.get(0);
    Term tableRef = resolveReference(tuple.get(1).asRef());
    
    Substitution nsSub = new Substitution();
    for (Term entry : tableRef.asCollection()) {
        nsSub.add(entry.get(name), entry.get(0));
    }
    
    if (!combinedSubstitution.add(nsSub)) {
        reportAndThrowNamespaceConflict(namespace, combinedSubstitution, nsSub, module);
    }
}

private void handleSymbolicNamespace(Entry namespace, Module module, 
                                   Map<Term, Substitution> substitutionMap, 
                                   Substitution combinedSubstitution) {
    System.out.println("[Warning] Deprecated #nms/#namespace usage: " + namespace + 
                      ". Use (reference to) set of key-values instead.");
    
    Term resolvedAlias = resolveModuleAlias(module.getName(), namespace.getName());
    Substitution mappedSub = substitutionMap.get(resolvedAlias);
    
    if (!combinedSubstitution.add(mappedSub)) {
        reportAndThrowNamespaceConflict(namespace, combinedSubstitution, mappedSub, module);
    }
}

private void handleDefaultNamespace(Entry namespace, Module module, 
                                   Substitution combinedSubstitution) {
    Term resolved = namespace.getValue().resolve(this);
    Substitution nsSub = new Substitution(resolved);
    
    if (!combinedSubstitution.add(nsSub)) {
        reportAndThrowNamespaceConflict(namespace, combinedSubstitution, nsSub, module);
    }
}

private void reportAndThrowNamespaceConflict(Entry namespace, Substitution current, 
                                           Substitution failed, Module module) {
    System.err.println("Namespace term: " + namespace);
    System.err.println("Substitution before: " + current);
    System.err.println("Substitution failed: " + failed);
    throw new IllegalStateException("Name space conflict in module: " + module.getName() + 
                                  "\nConsider using #req instead of #namespace and use references.");
}