public void toggleNamespaces(boolean flag) {
    Map<Term, Substitution> subMap = createNamespaceSubstitutionMap(flag);

    for (int i = moduleList.size() - 1; i >= 0; i--) {
        Module module = moduleList.get(i);
        Collection<Entry> namespaces = collectNamespaceEntries(module);
        Substitution substitution = processNamespaces(module, namespaces, subMap);
        module.substitute(substitution);
    }
}

private Map<Term, Substitution> createNamespaceSubstitutionMap(boolean flag) {
    Map<Term, Substitution> subMap = new HashMap<>();
    for (int i = moduleList.size() - 1; i >= 0; i--) {
        Module module = moduleList.get(i);
        Substitution namespaceSub = module.getNamespaceSubstitution();
        if (!flag) {
            namespaceSub = namespaceSub.inverse();
        }
        subMap.put(module.getName(), namespaceSub);
    }
    return subMap;
}

private Collection<Entry> collectNamespaceEntries(Module module) {
    Collection<Entry> namespaces = this.getMatchingEntries(module.getName(), Term.sym("#namespace"), null);
    namespaces.addAll(this.getMatchingEntries(module.getName(), Term.sym("#nms"), null));
    return namespaces;
}

private Substitution processNamespaces(Module module, Collection<Entry> namespaces, Map<Term, Substitution> subMap) {
    Substitution substitution = new Substitution(true);

    for (Entry namespace : namespaces) {
        Term namespaceTerm = namespace.getValue();

        if (namespaceTerm instanceof TupleTerm) {
            handleTupleNamespace(module, namespaceTerm, substitution);
        } else if (namespaceTerm instanceof SymbolicTerm) {
            handleSymbolicNamespace(module, namespace, subMap, substitution);
        } else {
            handleDefaultNamespace(module, namespace, substitution);
        }
    }

    return substitution;
}

private void handleTupleNamespace(Module module, Term namespaceTerm, Substitution substitution) {
    Term namespaceName = namespaceTerm.get(0);
    Term namespaceTable = this.resolveReference(namespaceTerm.get(1).asRef());

    Substitution namespaceSub = new Substitution();
    for (Term entry : namespaceTable.asCollection()) {
        namespaceSub.add(entry.get(namespaceName), entry.get(0));
    }

    if (!substitution.add(namespaceSub)) {
        throwNamespaceConflictException(module, namespaceTerm, substitution, namespaceSub);
    }
}

private void handleSymbolicNamespace(Module module, Entry namespace, Map<Term, Substitution> subMap, Substitution substitution) {
    System.out.println("[Warning] Deprecated #nms/#namespace usage: " + namespace + ". Use (reference to) set of key-values instead.");
    Term namespaceModuleName = this.resolveModuleAlias(module.getName(), namespace.getName());

    if (!substitution.add(subMap.get(namespaceModuleName))) {
        throwNamespaceConflictException(module, namespace, subMap, substitution, namespaceModuleName);
    }
}

private void handleDefaultNamespace(Module module, Entry namespace, Substitution substitution) {
    Term resolvedNamespaceTerm = namespace.getValue().resolve(this);
    Substitution namespaceSub = new Substitution(resolvedNamespaceTerm);

    if (!substitution.add(namespaceSub)) {
        throwDefaultNamespaceConflictException(module, namespace, substitution);
    }
}

private void throwNamespaceConflictException(Module module, Term namespaceTerm, Substitution substitution, Substitution namespaceSub) {
    System.err.println("Namespace term: " + namespaceTerm);
    System.err.println("Substitution before: " + substitution);
    System.err.println("Substitution failed: " + namespaceSub);
    throw new IllegalStateException("Name space conflict in module: " + module.getName() +
            "\nConsider using #req instead of #namespace and use references.");
}

private void throwNamespaceConflictException(Module module, Entry namespace, Map<Term, Substitution> subMap, Substitution substitution, Term namespaceModuleName) {
    System.err.println(subMap);
    System.err.println(namespace);
    System.err.println(substitution);
    System.err.println(namespaceModuleName);
    System.err.println(subMap.get(namespaceModuleName));
    throw new IllegalStateException("Name space conflict in module: " + module.getName() +
            "\nConsider using #req instead of #namespace and use references.");
}

private void throwDefaultNamespaceConflictException(Module module, Entry namespace, Substitution substitution) {
    System.err.println(namespace);
    System.err.println(substitution);
    throw new IllegalStateException("Name space " + namespace.getName() + " creates conflict in module: " + module.getName() +
            "\nConsider using #req instead of #namespace and use references or use a different namespace.");
}