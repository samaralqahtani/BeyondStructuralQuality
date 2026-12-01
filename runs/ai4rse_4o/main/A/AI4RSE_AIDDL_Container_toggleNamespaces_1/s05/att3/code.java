public void toggleNamespaces(boolean flag) {
    Map<Term, Substitution> namespaceSubstitutions = buildNamespaceSubstitutionMap(flag);

    for (Module module : reverse(moduleList)) {
        Substitution combinedSubstitution = processModuleNamespaces(module, namespaceSubstitutions);
        module.substitute(combinedSubstitution);
    }
}

private Map<Term, Substitution> buildNamespaceSubstitutionMap(boolean flag) {
    Map<Term, Substitution> substitutionMap = new HashMap<>();
    for (Module module : reverse(moduleList)) {
        Substitution substitution = flag ? module.getNamespaceSubstitution() : module.getNamespaceSubstitution().inverse();
        substitutionMap.put(module.getName(), substitution);
    }
    return substitutionMap;
}

private Substitution processModuleNamespaces(Module module, Map<Term, Substitution> namespaceSubstitutions) {
    Collection<Entry> namespaces = collectNamespaces(module);
    Substitution combinedSubstitution = new Substitution(true);

    for (Entry namespace : namespaces) {
        Term namespaceTerm = namespace.getValue();
        if (namespaceTerm instanceof TupleTerm) {
            handleTupleNamespace(namespaceTerm, combinedSubstitution);
        } else if (namespaceTerm instanceof SymbolicTerm) {
            handleSymbolicNamespace(namespace, module, namespaceSubstitutions, combinedSubstitution);
        } else {
            handleDefaultNamespace(namespace, combinedSubstitution);
        }
    }

    return combinedSubstitution;
}

private Collection<Entry> collectNamespaces(Module module) {
    Collection<Entry> namespaces = this.getMatchingEntries(module.getName(), Term.sym("#namespace"), null);
    namespaces.addAll(this.getMatchingEntries(module.getName(), Term.sym("#nms"), null));
    return namespaces;
}

private void handleTupleNamespace(Term namespaceTerm, Substitution combinedSubstitution) {
    Term namespaceName = namespaceTerm.get(0);
    Term namespaceTable = this.resolveReference(namespaceTerm.get(1).asRef());
    Substitution namespaceSubstitution = createSubstitutionFromTable(namespaceName, namespaceTable);

    if (!combinedSubstitution.add(namespaceSubstitution)) {
        throwNamespaceConflict("Tuple", namespaceTerm, combinedSubstitution, namespaceSubstitution);
    }
}

private Substitution createSubstitutionFromTable(Term namespaceName, Term namespaceTable) {
    Substitution substitution = new Substitution();
    for (Term entry : namespaceTable.asCollection()) {
        substitution.add(entry.get(namespaceName), entry.get(0));
    }
    return substitution;
}

private void handleSymbolicNamespace(Entry namespace, Module module, Map<Term, Substitution> namespaceSubstitutions, Substitution combinedSubstitution) {
    System.out.println("[Warning] Deprecated #nms/#namespace usage: " + namespace + ". Use (reference to) set of key-values instead.");
    Term resolvedModuleName = this.resolveModuleAlias(module.getName(), namespace.getName());
    Substitution substitution = namespaceSubstitutions.get(resolvedModuleName);

    if (!combinedSubstitution.add(substitution)) {
        throwNamespaceConflict("Symbolic", namespace, combinedSubstitution, substitution);
    }
}

private void handleDefaultNamespace(Entry namespace, Substitution combinedSubstitution) {
    Term resolvedNamespaceTerm = namespace.getValue().resolve(this);
    Substitution namespaceSubstitution = new Substitution(resolvedNamespaceTerm);

    if (!combinedSubstitution.add(namespaceSubstitution)) {
        throwNamespaceConflict("Default", namespace, combinedSubstitution, namespaceSubstitution);
    }
}

private void throwNamespaceConflict(String type, Object namespace, Substitution combinedSubstitution, Substitution failedSubstitution) {
    System.err.println("Namespace type: " + type);
    System.err.println("Namespace: " + namespace);
    System.err.println("Substitution before: " + combinedSubstitution);
    System.err.println("Failed substitution: " + failedSubstitution);
    throw new IllegalStateException("Namespace conflict detected. Consider using #req instead of #namespace and use references.");
}

private List<Module> reverse(List<Module> modules) {
    List<Module> reversed = new ArrayList<>(modules);
    Collections.reverse(reversed);
    return reversed;
}