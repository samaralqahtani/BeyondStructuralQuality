public void toggleNamespaces(boolean flag) {
    Map<Term, Substitution> namespaceSubstitutionMap = createNamespaceSubstitutionMap(flag);

    for (Module module : reverse(moduleList)) {
        Collection<Entry> namespaceEntries = collectNamespaceEntries(module);
        Substitution combinedSubstitution = processNamespaceEntries(module, namespaceEntries, namespaceSubstitutionMap);
        module.substitute(combinedSubstitution);
    }
}

private Map<Term, Substitution> createNamespaceSubstitutionMap(boolean flag) {
    return moduleList.stream()
            .collect(Collectors.toMap(
                    Module::getName,
                    module -> flag ? module.getNamespaceSubstitution() : module.getNamespaceSubstitution().inverse(),
                    (existing, replacement) -> existing,
                    LinkedHashMap::new
            ));
}

private Collection<Entry> collectNamespaceEntries(Module module) {
    Collection<Entry> entries = new ArrayList<>();
    entries.addAll(this.getMatchingEntries(module.getName(), Term.sym("#namespace"), null));
    entries.addAll(this.getMatchingEntries(module.getName(), Term.sym("#nms"), null));
    return entries;
}

private Substitution processNamespaceEntries(Module module, Collection<Entry> namespaceEntries, Map<Term, Substitution> namespaceSubstitutionMap) {
    Substitution combinedSubstitution = new Substitution(true);

    for (Entry entry : namespaceEntries) {
        Term namespaceTerm = entry.getValue();

        if (namespaceTerm instanceof TupleTerm) {
            processTupleNamespace(module, namespaceTerm, combinedSubstitution);
        } else if (namespaceTerm instanceof SymbolicTerm) {
            processSymbolicNamespace(module, entry, namespaceSubstitutionMap, combinedSubstitution);
        } else {
            processDefaultNamespace(module, entry, combinedSubstitution);
        }
    }

    return combinedSubstitution;
}

private void processTupleNamespace(Module module, Term namespaceTerm, Substitution combinedSubstitution) {
    Term namespaceName = namespaceTerm.get(0);
    Term namespaceTable = this.resolveReference(namespaceTerm.get(1).asRef());

    Substitution namespaceSubstitution = createSubstitutionFromTable(namespaceName, namespaceTable);

    if (!combinedSubstitution.add(namespaceSubstitution)) {
        throwNamespaceConflictException(module, namespaceTerm, combinedSubstitution, namespaceSubstitution);
    }
}

private Substitution createSubstitutionFromTable(Term namespaceName, Term namespaceTable) {
    return namespaceTable.asCollection().stream()
            .collect(Substitution::new,
                    (sub, entry) -> sub.add(entry.get(namespaceName), entry.get(0)),
                    Substitution::addAll);
}

private void processSymbolicNamespace(Module module, Entry entry, Map<Term, Substitution> namespaceSubstitutionMap, Substitution combinedSubstitution) {
    System.out.println("[Warning] Deprecated #nms/#namespace usage: " + entry + ". Use (reference to) set of key-values instead.");
    Term resolvedModuleName = this.resolveModuleAlias(module.getName(), entry.getName());

    if (!combinedSubstitution.add(namespaceSubstitutionMap.get(resolvedModuleName))) {
        throwNamespaceConflictException(module, entry, namespaceSubstitutionMap, combinedSubstitution, resolvedModuleName);
    }
}

private void processDefaultNamespace(Module module, Entry entry, Substitution combinedSubstitution) {
    Term resolvedTerm = entry.getValue().resolve(this);
    Substitution namespaceSubstitution = new Substitution(resolvedTerm);

    if (!combinedSubstitution.add(namespaceSubstitution)) {
        throwDefaultNamespaceConflictException(module, entry, combinedSubstitution);
    }
}

private void throwNamespaceConflictException(Module module, Term namespaceTerm, Substitution combinedSubstitution, Substitution namespaceSubstitution) {
    logNamespaceConflict(namespaceTerm, combinedSubstitution, namespaceSubstitution);
    throw new IllegalStateException("Namespace conflict in module: " + module.getName() +
            "\nConsider using #req instead of #namespace and use references.");
}

private void throwNamespaceConflictException(Module module, Entry entry, Map<Term, Substitution> namespaceSubstitutionMap, Substitution combinedSubstitution, Term resolvedModuleName) {
    logNamespaceConflict(entry, namespaceSubstitutionMap, combinedSubstitution, resolvedModuleName);
    throw new IllegalStateException("Namespace conflict in module: " + module.getName() +
            "\nConsider using #req instead of #namespace and use references.");
}

private void throwDefaultNamespaceConflictException(Module module, Entry entry, Substitution combinedSubstitution) {
    logDefaultNamespaceConflict(entry, combinedSubstitution);
    throw new IllegalStateException("Namespace " + entry.getName() + " creates conflict in module: " + module.getName() +
            "\nConsider using #req instead of #namespace and use references or use a different namespace.");
}

private void logNamespaceConflict(Term namespaceTerm, Substitution combinedSubstitution, Substitution namespaceSubstitution) {
    System.err.println("Namespace term: " + namespaceTerm);
    System.err.println("Substitution before: " + combinedSubstitution);
    System.err.println("Substitution failed: " + namespaceSubstitution);
}

private void logNamespaceConflict(Entry entry, Map<Term, Substitution> namespaceSubstitutionMap, Substitution combinedSubstitution, Term resolvedModuleName) {
    System.err.println(namespaceSubstitutionMap);
    System.err.println(entry);
    System.err.println(combinedSubstitution);
    System.err.println(resolvedModuleName);
    System.err.println(namespaceSubstitutionMap.get(resolvedModuleName));
}

private void logDefaultNamespaceConflict(Entry entry, Substitution combinedSubstitution) {
    System.err.println(entry);
    System.err.println(combinedSubstitution);
}

private List<Module> reverse(List<Module> modules) {
    List<Module> reversed = new ArrayList<>(modules);
    Collections.reverse(reversed);
    return reversed;
}