public void toggleNamespaces(boolean flag) {
    Map<Term, Substitution> subMap = prepareNamespaceSubstitutions(flag);

    for (Module module : moduleList) {
        Substitution combinedSubstitution = processModuleNamespaces(module, subMap);
        module.substitute(combinedSubstitution);
    }
}

private Map<Term, Substitution> prepareNamespaceSubstitutions(boolean flag) {
    Map<Term, Substitution> subMap = new HashMap<>();
    for (Module module : moduleList) {
        Substitution nsSub = module.getNamespaceSubstitution();
        if (!flag) {
            nsSub = nsSub.inverse();
        }
        subMap.put(module.getName(), nsSub);
    }
    return subMap;
}

private Substitution processModuleNamespaces(Module module, Map<Term, Substitution> subMap) {
    Collection<Entry> namespaces = getAllNamespaces(module);
    Substitution combinedSubstitution = new Substitution(true);

    for (Entry namespaceEntry : namespaces) {
        Term namespaceTerm = namespaceEntry.getValue();
        try {
            if (namespaceTerm instanceof TupleTerm) {
                processTupleNamespace(namespaceTerm, combinedSubstitution);
            } else if (namespaceTerm instanceof SymbolicTerm) {
                processSymbolicNamespace(module, namespaceEntry, subMap, combinedSubstitution);
            } else {
                processGenericNamespace(namespaceEntry, combinedSubstitution);
            }
        } catch (IllegalStateException e) {
            handleNamespaceConflict(module, namespaceEntry, combinedSubstitution, e);
        }
    }
    return combinedSubstitution;
}

private Collection<Entry> getAllNamespaces(Module module) {
    Collection<Entry> namespaces = new ArrayList<>();
    namespaces.addAll(this.getMatchingEntries(module.getName(), Term.sym("#namespace"), null));
    namespaces.addAll(this.getMatchingEntries(module.getName(), Term.sym("#nms"), null));
    return namespaces;
}

private void processTupleNamespace(Term namespaceTerm, Substitution combinedSubstitution) {
    Term nsName = namespaceTerm.get(0);
    Term nsTable = this.resolveReference(namespaceTerm.get(1).asRef());
    Substitution nsSub = new Substitution();

    for (Term entry : nsTable.asCollection()) {
        nsSub.add(entry.get(nsName), entry.get(0));
    }

    if (!combinedSubstitution.add(nsSub)) {
        throw new IllegalStateException("Namespace conflict detected in tuple namespace.");
    }
}

private void processSymbolicNamespace(Module module, Entry namespaceEntry, Map<Term, Substitution> subMap, Substitution combinedSubstitution) {
    System.out.println("[Warning] Deprecated #nms/#namespace usage: " + namespaceEntry + ". Use (reference to) set of key-values instead.");
    Term nsModName = this.resolveModuleAlias(module.getName(), namespaceEntry.getName());
    Substitution nsSub = subMap.get(nsModName);

    if (!combinedSubstitution.add(nsSub)) {
        throw new IllegalStateException("Namespace conflict detected in symbolic namespace.");
    }
}

private void processGenericNamespace(Entry namespaceEntry, Substitution combinedSubstitution) {
    Term nsTerm = namespaceEntry.getValue().resolve(this);
    Substitution nsSub = new Substitution(nsTerm);

    if (!combinedSubstitution.add(nsSub)) {
        throw new IllegalStateException("Namespace conflict detected in generic namespace.");
    }
}

private void handleNamespaceConflict(Module module, Entry namespaceEntry, Substitution combinedSubstitution, IllegalStateException e) {
    System.err.println("Namespace conflict in module: " + module.getName());
    System.err.println("Namespace entry: " + namespaceEntry);
    System.err.println("Current substitution: " + combinedSubstitution);
    throw new IllegalStateException("Namespace conflict in module: " + module.getName() + ". Consider using #req instead of #namespace and use references.", e);
}