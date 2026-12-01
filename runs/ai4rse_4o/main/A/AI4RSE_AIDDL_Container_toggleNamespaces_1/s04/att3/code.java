public void toggleNamespaces(boolean flag) {
    Map<Term, Substitution> substitutionMap = createSubstitutionMap(flag);

    for (Module module : reverse(moduleList)) {
        Substitution combinedSubstitution = processModuleNamespaces(module, substitutionMap);
        module.substitute(combinedSubstitution);
    }
}

private Map<Term, Substitution> createSubstitutionMap(boolean flag) {
    Map<Term, Substitution> substitutionMap = new HashMap<>();
    for (Module module : reverse(moduleList)) {
        Substitution namespaceSubstitution = module.getNamespaceSubstitution();
        substitutionMap.put(module.getName(), flag ? namespaceSubstitution : namespaceSubstitution.inverse());
    }
    return substitutionMap;
}

private Substitution processModuleNamespaces(Module module, Map<Term, Substitution> substitutionMap) {
    Collection<Entry> namespaces = collectNamespaces(module);
    Substitution combinedSubstitution = new Substitution(true);

    for (Entry namespace : namespaces) {
        processNamespaceEntry(module, namespace, substitutionMap, combinedSubstitution);
    }

    return combinedSubstitution;
}

private Collection<Entry> collectNamespaces(Module module) {
    Collection<Entry> namespaces = this.getMatchingEntries(module.getName(), Term.sym("#namespace"), null);
    namespaces.addAll(this.getMatchingEntries(module.getName(), Term.sym("#nms"), null));
    return namespaces;
}

private void processNamespaceEntry(Module module, Entry namespace, Map<Term, Substitution> substitutionMap, Substitution combinedSubstitution) {
    Term namespaceTerm = namespace.getValue();

    if (namespaceTerm instanceof TupleTerm) {
        processTupleNamespace(module, namespace, combinedSubstitution);
    } else if (namespaceTerm instanceof SymbolicTerm) {
        processSymbolicNamespace(module, namespace, substitutionMap, combinedSubstitution);
    } else {
        processDefaultNamespace(module, namespace, combinedSubstitution);
    }
}

private void processTupleNamespace(Module module, Entry namespace, Substitution combinedSubstitution) {
    Term namespaceTerm = namespace.getValue();
    Term namespaceName = namespaceTerm.get(0);
    Term namespaceTable = this.resolveReference(namespaceTerm.get(1).asRef());

    Substitution namespaceSubstitution = createNamespaceSubstitution(namespaceName, namespaceTable);
    addSubstitutionOrThrow(module, namespaceTerm, combinedSubstitution, namespaceSubstitution);
}

private Substitution createNamespaceSubstitution(Term namespaceName, Term namespaceTable) {
    Substitution namespaceSubstitution = new Substitution();
    for (Term entry : namespaceTable.asCollection()) {
        namespaceSubstitution.add(entry.get(namespaceName), entry.get(0));
    }
    return namespaceSubstitution;
}

private void processSymbolicNamespace(Module module, Entry namespace, Map<Term, Substitution> substitutionMap, Substitution combinedSubstitution) {
    System.out.println("[Warning] Deprecated #nms/#namespace usage: " + namespace + ". Use (reference to) set of key-values instead.");
    Term namespaceModuleName = this.resolveModuleAlias(module.getName(), namespace.getName());
    Substitution namespaceSubstitution = substitutionMap.get(namespaceModuleName);

    addSubstitutionOrThrow(module, namespace, combinedSubstitution, namespaceSubstitution);
}

private void processDefaultNamespace(Module module, Entry namespace, Substitution combinedSubstitution) {
    Term resolvedNamespaceTerm = namespace.getValue().resolve(this);
    Substitution namespaceSubstitution = new Substitution(resolvedNamespaceTerm);

    addSubstitutionOrThrow(module, namespace, combinedSubstitution, namespaceSubstitution);
}

private void addSubstitutionOrThrow(Module module, Object namespace, Substitution combinedSubstitution, Substitution namespaceSubstitution) {
    if (!combinedSubstitution.add(namespaceSubstitution)) {
        logError(namespace, combinedSubstitution, namespaceSubstitution);
        throw new IllegalStateException("Namespace conflict in module: " + module.getName() +
                "\nConsider using #req instead of #namespace and use references.");
    }
}

private void logError(Object... messages) {
    for (Object message : messages) {
        System.err.println(message);
    }
}

private List<Module> reverse(List<Module> modules) {
    List<Module> reversed = new ArrayList<>(modules);
    Collections.reverse(reversed);
    return reversed;
}