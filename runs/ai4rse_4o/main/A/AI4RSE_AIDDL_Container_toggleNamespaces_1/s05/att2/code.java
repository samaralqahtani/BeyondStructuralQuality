public void toggleNamespaces(boolean flag) {
    Map<Term, Substitution> subMap = createNamespaceSubstitutionMap(flag);

    for (Module module : reverse(moduleList)) {
        Collection<Entry> namespaces = collectNamespaces(module);
        Substitution combinedSubstitution = processNamespaces(namespaces, module, subMap);
        module.substitute(combinedSubstitution);
    }
}

private Map<Term, Substitution> createNamespaceSubstitutionMap(boolean flag) {
    Map<Term, Substitution> subMap = new HashMap<>();
    for (Module module : reverse(moduleList)) {
        Substitution namespaceSubstitution = module.getNamespaceSubstitution();
        subMap.put(module.getName(), flag ? namespaceSubstitution : namespaceSubstitution.inverse());
    }
    return subMap;
}

private Collection<Entry> collectNamespaces(Module module) {
    Collection<Entry> namespaces = this.getMatchingEntries(module.getName(), Term.sym("#namespace"), null);
    namespaces.addAll(this.getMatchingEntries(module.getName(), Term.sym("#nms"), null));
    return namespaces;
}

private Substitution processNamespaces(Collection<Entry> namespaces, Module module, Map<Term, Substitution> subMap) {
    Substitution combinedSubstitution = new Substitution(true);
    for (Entry namespace : namespaces) {
        processNamespace(namespace, module, subMap, combinedSubstitution);
    }
    return combinedSubstitution;
}

private void processNamespace(Entry namespace, Module module, Map<Term, Substitution> subMap, Substitution combinedSubstitution) {
    Term namespaceTerm = namespace.getValue();

    if (namespaceTerm instanceof TupleTerm) {
        processTupleNamespace(namespaceTerm, combinedSubstitution);
    } else if (namespaceTerm instanceof SymbolicTerm) {
        processSymbolicNamespace(namespace, module, subMap, combinedSubstitution);
    } else {
        processDefaultNamespace(namespace, combinedSubstitution);
    }
}

private void processTupleNamespace(Term namespaceTerm, Substitution combinedSubstitution) {
    Term namespaceName = namespaceTerm.get(0);
    Term namespaceTable = this.resolveReference(namespaceTerm.get(1).asRef());

    Substitution namespaceSubstitution = createSubstitutionFromTable(namespaceName, namespaceTable);

    if (!combinedSubstitution.add(namespaceSubstitution)) {
        throwNamespaceConflict(namespaceTerm, combinedSubstitution, namespaceSubstitution);
    }
}

private Substitution createSubstitutionFromTable(Term namespaceName, Term namespaceTable) {
    Substitution namespaceSubstitution = new Substitution();
    for (Term entry : namespaceTable.asCollection()) {
        namespaceSubstitution.add(entry.get(namespaceName), entry.get(0));
    }
    return namespaceSubstitution;
}

private void processSymbolicNamespace(Entry namespace, Module module, Map<Term, Substitution> subMap, Substitution combinedSubstitution) {
    System.out.println("[Warning] Deprecated #nms/#namespace usage: " + namespace + ". Use (reference to) set of key-values instead.");
    Term resolvedModuleName = this.resolveModuleAlias(module.getName(), namespace.getName());

    if (!combinedSubstitution.add(subMap.get(resolvedModuleName))) {
        throwSymbolicNamespaceConflict(namespace, combinedSubstitution, resolvedModuleName, subMap);
    }
}

private void processDefaultNamespace(Entry namespace, Substitution combinedSubstitution) {
    Term resolvedNamespaceTerm = namespace.getValue().resolve(this);
    Substitution namespaceSubstitution = new Substitution(resolvedNamespaceTerm);

    if (!combinedSubstitution.add(namespaceSubstitution)) {
        throwDefaultNamespaceConflict(namespace, combinedSubstitution);
    }
}

private void throwNamespaceConflict(Term namespaceTerm, Substitution combinedSubstitution, Substitution namespaceSubstitution) {
    System.err.println("Namespace term: " + namespaceTerm);
    System.err.println("Substitution before: " + combinedSubstitution);
    System.err.println("Substitution failed: " + namespaceSubstitution);
    throw new IllegalStateException("Name space conflict in module. Consider using #req instead of #namespace and use references.");
}

private void throwSymbolicNamespaceConflict(Entry namespace, Substitution combinedSubstitution, Term resolvedModuleName, Map<Term, Substitution> subMap) {
    System.err.println(subMap);
    System.err.println(namespace);
    System.err.println(combinedSubstitution);
    System.err.println(resolvedModuleName);
    System.err.println(subMap.get(resolvedModuleName));
    throw new IllegalStateException("Name space conflict in module. Consider using #req instead of #namespace and use references.");
}

private void throwDefaultNamespaceConflict(Entry namespace, Substitution combinedSubstitution) {
    System.err.println(namespace);
    System.err.println(combinedSubstitution);
    throw new IllegalStateException("Name space " + namespace.getName() + " creates conflict in module. Consider using #req instead of #namespace and use references or use a different namespace.");
}

private List<Module> reverse(List<Module> modules) {
    List<Module> reversed = new ArrayList<>(modules);
    Collections.reverse(reversed);
    return reversed;
}