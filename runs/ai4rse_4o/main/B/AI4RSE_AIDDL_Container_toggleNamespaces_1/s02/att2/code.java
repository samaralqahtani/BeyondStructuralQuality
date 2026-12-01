public void toggleNamespaces(boolean flag) {
    Map<Term, Substitution> subMap = prepareNamespaceSubstitutions(flag);
    for (Module module : moduleList) {
        Substitution combinedSubstitution = buildCombinedSubstitution(module, subMap);
        module.substitute(combinedSubstitution);
    }
}

private Map<Term, Substitution> prepareNamespaceSubstitutions(boolean flag) {
    Map<Term, Substitution> subMap = new HashMap<>();
    for (Module module : moduleList) {
        Substitution nsSub = module.getNamespaceSubstitution();
        subMap.put(module.getName(), flag ? nsSub : nsSub.inverse());
    }
    return subMap;
}

private Substitution buildCombinedSubstitution(Module module, Map<Term, Substitution> subMap) {
    Collection<Entry> namespaces = collectNamespaces(module);
    Substitution combinedSubstitution = new Substitution(true);

    for (Entry ns : namespaces) {
        processNamespaceEntry(module, ns, subMap, combinedSubstitution);
    }
    return combinedSubstitution;
}

private Collection<Entry> collectNamespaces(Module module) {
    Collection<Entry> namespaces = new ArrayList<>();
    namespaces.addAll(this.getMatchingEntries(module.getName(), Term.sym("#namespace"), null));
    namespaces.addAll(this.getMatchingEntries(module.getName(), Term.sym("#nms"), null));
    return namespaces;
}

private void processNamespaceEntry(Module module, Entry ns, Map<Term, Substitution> subMap, Substitution combinedSubstitution) {
    Term nsTerm = ns.getValue();

    if (nsTerm instanceof TupleTerm) {
        processTupleNamespace(nsTerm, combinedSubstitution);
    } else if (nsTerm instanceof SymbolicTerm) {
        processSymbolicNamespace(module, ns, subMap, combinedSubstitution);
    } else {
        processGenericNamespace(ns, combinedSubstitution);
    }
}

private void processTupleNamespace(Term nsTerm, Substitution combinedSubstitution) {
    Term nsName = nsTerm.get(0);
    Term nsTable = this.resolveReference(nsTerm.get(1).asRef());
    Substitution nsSub = createSubstitutionFromTable(nsName, nsTable);

    if (!combinedSubstitution.add(nsSub)) {
        throwNamespaceConflictException(nsTerm, combinedSubstitution, nsSub);
    }
}

private Substitution createSubstitutionFromTable(Term nsName, Term nsTable) {
    Substitution nsSub = new Substitution();
    for (Term entry : nsTable.asCollection()) {
        nsSub.add(entry.get(nsName), entry.get(0));
    }
    return nsSub;
}

private void processSymbolicNamespace(Module module, Entry ns, Map<Term, Substitution> subMap, Substitution combinedSubstitution) {
    System.out.println("[Warning] Deprecated #nms/#namespace usage: " + ns + ". Use (reference to) set of key-values instead.");
    Term nsModName = this.resolveModuleAlias(module.getName(), ns.getName());
    Substitution nsSub = subMap.get(nsModName);

    if (!combinedSubstitution.add(nsSub)) {
        throwNamespaceConflictException(ns, combinedSubstitution, nsSub);
    }
}

private void processGenericNamespace(Entry ns, Substitution combinedSubstitution) {
    Term nsTerm = ns.getValue().resolve(this);
    Substitution nsSub = new Substitution(nsTerm);

    if (!combinedSubstitution.add(nsSub)) {
        throwNamespaceConflictException(ns, combinedSubstitution, nsSub);
    }
}

private void throwNamespaceConflictException(Object ns, Substitution combinedSubstitution, Substitution nsSub) {
    System.err.println("Namespace conflict detected:");
    System.err.println("Namespace: " + ns);
    System.err.println("Current Substitution: " + combinedSubstitution);
    System.err.println("Conflicting Substitution: " + nsSub);
    throw new IllegalStateException("Namespace conflict detected. Consider using #req instead of #namespace and use references.");
}