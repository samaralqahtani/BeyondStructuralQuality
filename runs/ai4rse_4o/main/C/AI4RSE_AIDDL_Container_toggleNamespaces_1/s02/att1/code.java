public void toggleNamespaces(boolean flag) {
    Map<Term, Substitution> subMap = prepareNamespaceSubstitutions(flag);

    for (int i = moduleList.size() - 1; i >= 0; i--) {
        Module module = moduleList.get(i);
        Substitution combinedSubstitution = processNamespaces(module, subMap);
        module.substitute(combinedSubstitution);
    }
}

private Map<Term, Substitution> prepareNamespaceSubstitutions(boolean flag) {
    Map<Term, Substitution> subMap = new HashMap<>();
    for (int i = moduleList.size() - 1; i >= 0; i--) {
        Module module = moduleList.get(i);
        Substitution nsSub = module.getNamespaceSubstitution();
        subMap.put(module.getName(), flag ? nsSub : nsSub.inverse());
    }
    return subMap;
}

private Substitution processNamespaces(Module module, Map<Term, Substitution> subMap) {
    Collection<Entry> namespaces = collectNamespaceEntries(module);
    Substitution combinedSubstitution = new Substitution(true);

    for (Entry ns : namespaces) {
        Term nsTerm = ns.getValue();
        if (nsTerm instanceof TupleTerm) {
            processTupleNamespace(nsTerm, combinedSubstitution);
        } else if (nsTerm instanceof SymbolicTerm) {
            processSymbolicNamespace(module, ns, subMap, combinedSubstitution);
        } else {
            processGenericNamespace(ns, combinedSubstitution);
        }
    }

    return combinedSubstitution;
}

private Collection<Entry> collectNamespaceEntries(Module module) {
    Collection<Entry> namespaces = new ArrayList<>();
    namespaces.addAll(this.getMatchingEntries(module.getName(), Term.sym("#namespace"), null));
    namespaces.addAll(this.getMatchingEntries(module.getName(), Term.sym("#nms"), null));
    return namespaces;
}

private void processTupleNamespace(Term nsTerm, Substitution combinedSubstitution) {
    Term nsName = nsTerm.get(0);
    Term nsTable = this.resolveReference(nsTerm.get(1).asRef());
    Substitution nsSub = new Substitution();

    for (Term entry : nsTable.asCollection()) {
        nsSub.add(entry.get(nsName), entry.get(0));
    }

    if (!combinedSubstitution.add(nsSub)) {
        throwNamespaceConflictException(nsTerm, combinedSubstitution, nsSub);
    }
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
    System.err.println("Namespace term: " + ns);
    System.err.println("Substitution before: " + combinedSubstitution);
    System.err.println("Substitution failed: " + nsSub);
    throw new IllegalStateException("Namespace conflict detected. Consider using #req instead of #namespace and use references.");
}