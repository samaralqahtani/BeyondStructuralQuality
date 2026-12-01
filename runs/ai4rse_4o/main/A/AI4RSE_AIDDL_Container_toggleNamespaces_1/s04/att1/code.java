public void toggleNamespaces(boolean flag) {
    Map<Term, Substitution> substitutionMap = createSubstitutionMap(flag);

    for (int i = moduleList.size() - 1; i >= 0; i--) {
        Module module = moduleList.get(i);
        Collection<Entry> namespaces = collectNamespaces(module);

        Substitution combinedSubstitution = new Substitution(true);
        for (Entry namespace : namespaces) {
            processNamespaceEntry(module, namespace, substitutionMap, combinedSubstitution);
        }

        module.substitute(combinedSubstitution);
    }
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

    Substitution namespaceSubstitution = new Substitution();
    for (Term entry : namespaceTable.asCollection()) {
        namespaceSubstitution.add(entry.get(namespaceName), entry.get(0));
    }

    if (!combinedSubstitution.add(namespaceSubstitution)) {
        handleNamespaceConflict(module, namespaceTerm, combinedSubstitution, namespaceSubstitution);
    }
}

private void processSymbolicNamespace(Module module, Entry namespace, Map<Term, Substitution> substitutionMap, Substitution combinedSubstitution) {
    System.out.println("[Warning] Deprecated #nms/#namespace usage: " + namespace + ". Use (reference to) set of key-values instead.");
    Term namespaceModuleName = this.resolveModuleAlias(module.getName(), namespace.getName());

    if (!combinedSubstitution.add(substitutionMap.get(namespaceModuleName))) {
        handleSymbolicNamespaceConflict(module, namespace, substitutionMap, namespaceModuleName, combinedSubstitution);
    }
}

private void processDefaultNamespace(Module module, Entry namespace, Substitution combinedSubstitution) {
    Term resolvedNamespaceTerm = namespace.getValue().resolve(this);
    Substitution namespaceSubstitution = new Substitution(resolvedNamespaceTerm);

    if (!combinedSubstitution.add(namespaceSubstitution)) {
        handleDefaultNamespaceConflict(module, namespace, combinedSubstitution);
    }
}

private void handleNamespaceConflict(Module module, Term namespaceTerm, Substitution combinedSubstitution, Substitution namespaceSubstitution) {
    System.err.println("Namespace term: " + namespaceTerm);
    System.err.println("Substitution before: " + combinedSubstitution);
    System.err.println("Substitution failed: " + namespaceSubstitution);
    throw new IllegalStateException("Name space conflict in module: " + module.getName() +
            "\nConsider using #req instead of #namespace and use references.");
}

private void handleSymbolicNamespaceConflict(Module module, Entry namespace, Map<Term, Substitution> substitutionMap, Term namespaceModuleName, Substitution combinedSubstitution) {
    System.err.println(substitutionMap);
    System.err.println(namespace);
    System.err.println(combinedSubstitution);
    System.err.println(namespaceModuleName);
    System.err.println(substitutionMap.get(namespaceModuleName));
    throw new IllegalStateException("Name space conflict in module: " + module.getName() +
            "\nConsider using #req instead of #namespace and use references.");
}

private void handleDefaultNamespaceConflict(Module module, Entry namespace, Substitution combinedSubstitution) {
    System.err.println(namespace);
    System.err.println(combinedSubstitution);
    throw new IllegalStateException("Name space " + namespace.getName() + " creates conflict in module: " + module.getName() +
            "\nConsider using #req instead of #namespace and use references or use a different namespace.");
}