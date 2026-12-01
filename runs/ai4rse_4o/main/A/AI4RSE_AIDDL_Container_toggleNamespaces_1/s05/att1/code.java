public void toggleNamespaces(boolean flag) {
    Map<Term, Substitution> subMap = createNamespaceSubstitutionMap(flag);

    for (int i = moduleList.size() - 1; i >= 0; i--) {
        Module module = moduleList.get(i);
        Collection<Entry> namespaces = collectNamespaces(module);

        Substitution combinedSubstitution = new Substitution(true);
        for (Entry namespace : namespaces) {
            processNamespaceEntry(namespace, module, subMap, combinedSubstitution);
        }

        module.substitute(combinedSubstitution);
    }
}

private Map<Term, Substitution> createNamespaceSubstitutionMap(boolean flag) {
    Map<Term, Substitution> subMap = new HashMap<>();
    for (int i = moduleList.size() - 1; i >= 0; i--) {
        Module module = moduleList.get(i);
        Substitution namespaceSubstitution = module.getNamespaceSubstitution();
        if (!flag) {
            namespaceSubstitution = namespaceSubstitution.inverse();
        }
        subMap.put(module.getName(), namespaceSubstitution);
    }
    return subMap;
}

private Collection<Entry> collectNamespaces(Module module) {
    Collection<Entry> namespaces = this.getMatchingEntries(module.getName(), Term.sym("#namespace"), null);
    namespaces.addAll(this.getMatchingEntries(module.getName(), Term.sym("#nms"), null));
    return namespaces;
}

private void processNamespaceEntry(Entry namespace, Module module, Map<Term, Substitution> subMap, Substitution combinedSubstitution) {
    Term namespaceTerm = namespace.getValue();

    if (namespaceTerm instanceof TupleTerm) {
        processTupleNamespace(namespace, namespaceTerm, combinedSubstitution);
    } else if (namespaceTerm instanceof SymbolicTerm) {
        processSymbolicNamespace(namespace, module, subMap, combinedSubstitution);
    } else {
        processDefaultNamespace(namespace, combinedSubstitution);
    }
}

private void processTupleNamespace(Entry namespace, Term namespaceTerm, Substitution combinedSubstitution) {
    Term namespaceName = namespaceTerm.get(0);
    Term namespaceTable = this.resolveReference(namespaceTerm.get(1).asRef());

    Substitution namespaceSubstitution = new Substitution();
    for (Term entry : namespaceTable.asCollection()) {
        namespaceSubstitution.add(entry.get(namespaceName), entry.get(0));
    }

    if (!combinedSubstitution.add(namespaceSubstitution)) {
        handleNamespaceConflict(namespaceTerm, combinedSubstitution, namespaceSubstitution);
    }
}

private void processSymbolicNamespace(Entry namespace, Module module, Map<Term, Substitution> subMap, Substitution combinedSubstitution) {
    System.out.println("[Warning] Deprecated #nms/#namespace usage: " + namespace + ". Use (reference to) set of key-values instead.");
    Term resolvedModuleName = this.resolveModuleAlias(module.getName(), namespace.getName());

    if (!combinedSubstitution.add(subMap.get(resolvedModuleName))) {
        handleSymbolicNamespaceConflict(namespace, combinedSubstitution, resolvedModuleName, subMap);
    }
}

private void processDefaultNamespace(Entry namespace, Substitution combinedSubstitution) {
    Term resolvedNamespaceTerm = namespace.getValue().resolve(this);
    Substitution namespaceSubstitution = new Substitution(resolvedNamespaceTerm);

    if (!combinedSubstitution.add(namespaceSubstitution)) {
        handleDefaultNamespaceConflict(namespace, combinedSubstitution);
    }
}

private void handleNamespaceConflict(Term namespaceTerm, Substitution combinedSubstitution, Substitution namespaceSubstitution) {
    System.err.println("Namespace term: " + namespaceTerm);
    System.err.println("Substitution before: " + combinedSubstitution);
    System.err.println("Substitution failed: " + namespaceSubstitution);
    throw new IllegalStateException("Name space conflict in module. Consider using #req instead of #namespace and use references.");
}

private void handleSymbolicNamespaceConflict(Entry namespace, Substitution combinedSubstitution, Term resolvedModuleName, Map<Term, Substitution> subMap) {
    System.err.println(subMap);
    System.err.println(namespace);
    System.err.println(combinedSubstitution);
    System.err.println(resolvedModuleName);
    System.err.println(subMap.get(resolvedModuleName));
    throw new IllegalStateException("Name space conflict in module. Consider using #req instead of #namespace and use references.");
}

private void handleDefaultNamespaceConflict(Entry namespace, Substitution combinedSubstitution) {
    System.err.println(namespace);
    System.err.println(combinedSubstitution);
    throw new IllegalStateException("Name space " + namespace.getName() + " creates conflict in module. Consider using #req instead of #namespace and use references or use a different namespace.");
}