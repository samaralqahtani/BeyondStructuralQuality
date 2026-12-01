public void toggleNamespaces(boolean flag) {
    Map<Term, Substitution> namespaceSubstitutions = prepareNamespaceSubstitutions(flag);

    for (Module module : reverse(moduleList)) {
        Substitution moduleSubstitution = processModuleNamespaces(module, namespaceSubstitutions);
        module.substitute(moduleSubstitution);
    }
}

private Map<Term, Substitution> prepareNamespaceSubstitutions(boolean flag) {
    Map<Term, Substitution> namespaceSubstitutions = new HashMap<>();
    for (Module module : reverse(moduleList)) {
        Substitution substitution = module.getNamespaceSubstitution();
        namespaceSubstitutions.put(module.getName(), flag ? substitution : substitution.inverse());
    }
    return namespaceSubstitutions;
}

private Substitution processModuleNamespaces(Module module, Map<Term, Substitution> namespaceSubstitutions) {
    Collection<Entry> namespaceEntries = collectNamespaceEntries(module);
    Substitution moduleSubstitution = new Substitution(true);

    for (Entry namespaceEntry : namespaceEntries) {
        processNamespaceEntry(module, namespaceEntry, moduleSubstitution, namespaceSubstitutions);
    }

    return moduleSubstitution;
}

private Collection<Entry> collectNamespaceEntries(Module module) {
    Collection<Entry> namespaceEntries = new ArrayList<>();
    namespaceEntries.addAll(this.getMatchingEntries(module.getName(), Term.sym("#namespace"), null));
    namespaceEntries.addAll(this.getMatchingEntries(module.getName(), Term.sym("#nms"), null));
    return namespaceEntries;
}

private void processNamespaceEntry(Module module, Entry namespaceEntry, Substitution moduleSubstitution, Map<Term, Substitution> namespaceSubstitutions) {
    Term namespaceTerm = namespaceEntry.getValue();

    if (namespaceTerm instanceof TupleTerm) {
        handleTupleNamespace(module, namespaceTerm, moduleSubstitution);
    } else if (namespaceTerm instanceof SymbolicTerm) {
        handleSymbolicNamespace(module, namespaceEntry, moduleSubstitution, namespaceSubstitutions);
    } else {
        handleDefaultNamespace(namespaceEntry, moduleSubstitution);
    }
}

private void handleTupleNamespace(Module module, Term namespaceTerm, Substitution moduleSubstitution) {
    Term namespaceName = namespaceTerm.get(0);
    Term namespaceTable = this.resolveReference(namespaceTerm.get(1).asRef());
    Substitution namespaceSubstitution = createSubstitutionFromTable(namespaceName, namespaceTable);

    if (!moduleSubstitution.add(namespaceSubstitution)) {
        throwNamespaceConflict("Tuple", namespaceTerm, moduleSubstitution, namespaceSubstitution, module);
    }
}

private Substitution createSubstitutionFromTable(Term namespaceName, Term namespaceTable) {
    Substitution substitution = new Substitution();
    for (Term entry : namespaceTable.asCollection()) {
        substitution.add(entry.get(namespaceName), entry.get(0));
    }
    return substitution;
}

private void handleSymbolicNamespace(Module module, Entry namespaceEntry, Substitution moduleSubstitution, Map<Term, Substitution> namespaceSubstitutions) {
    System.out.println("[Warning] Deprecated #nms/#namespace usage: " + namespaceEntry + ". Use (reference to) set of key-values instead.");
    Term resolvedModuleName = this.resolveModuleAlias(module.getName(), namespaceEntry.getName());

    if (!moduleSubstitution.add(namespaceSubstitutions.get(resolvedModuleName))) {
        throwNamespaceConflict("Symbolic", namespaceEntry, moduleSubstitution, namespaceSubstitutions.get(resolvedModuleName), module);
    }
}

private void handleDefaultNamespace(Entry namespaceEntry, Substitution moduleSubstitution) {
    Term resolvedNamespaceTerm = namespaceEntry.getValue().resolve(this);
    Substitution namespaceSubstitution = new Substitution(resolvedNamespaceTerm);

    if (!moduleSubstitution.add(namespaceSubstitution)) {
        throwNamespaceConflict("Default", namespaceEntry, moduleSubstitution, namespaceSubstitution, null);
    }
}

private void throwNamespaceConflict(String type, Object namespace, Substitution moduleSubstitution, Substitution failedSubstitution, Module module) {
    System.err.println("Namespace type: " + type);
    System.err.println("Namespace: " + namespace);
    System.err.println("Substitution before: " + moduleSubstitution);
    System.err.println("Substitution failed: " + failedSubstitution);
    String moduleName = (module != null) ? module.getName() : "unknown";
    throw new IllegalStateException("Namespace conflict in module: " + moduleName +
            "\nConsider using #req instead of #namespace and use references.");
}

private <T> List<T> reverse(List<T> list) {
    List<T> reversedList = new ArrayList<>(list);
    Collections.reverse(reversedList);
    return reversedList;
}