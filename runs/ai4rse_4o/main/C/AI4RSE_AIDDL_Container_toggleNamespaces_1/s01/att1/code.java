public void toggleNamespaces(boolean flag) {
    Map<Term, Substitution> subMap = prepareSubstitutionMap(flag);

    for (Module module : moduleList) {
        Substitution combinedSubstitution = processNamespaces(module, subMap);
        module.substitute(combinedSubstitution);
    }
}

private Map<Term, Substitution> prepareSubstitutionMap(boolean flag) {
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

private Substitution processNamespaces(Module module, Map<Term, Substitution> subMap) {
    Collection<Entry> namespaces = getAllNamespaces(module);
    Substitution combinedSubstitution = new Substitution(true);

    for (Entry ns : namespaces) {
        Term nsTerm = ns.getValue();
        if (nsTerm instanceof TupleTerm) {
            processTupleNamespace(module, nsTerm, combinedSubstitution);
        } else if (nsTerm instanceof SymbolicTerm) {
            processSymbolicNamespace(module, ns, subMap, combinedSubstitution);
        } else {
            processGenericNamespace(module, ns, combinedSubstitution);
        }
    }
    return combinedSubstitution;
}

private Collection<Entry> getAllNamespaces(Module module) {
    Collection<Entry> namespaces = getMatchingEntries(module.getName(), Term.sym("#namespace"), null);
    namespaces.addAll(getMatchingEntries(module.getName(), Term.sym("#nms"), null));
    return namespaces;
}

private void processTupleNamespace(Module module, Term nsTerm, Substitution combinedSubstitution) {
    Term nsName = nsTerm.get(0);
    Term nsTable = resolveReference(nsTerm.get(1).asRef());
    Substitution nsSub = createSubstitutionFromTable(nsName, nsTable);

    if (!combinedSubstitution.add(nsSub)) {
        throwNamespaceConflictException(module, nsTerm, combinedSubstitution, nsSub);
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
    Term nsModName = resolveModuleAlias(module.getName(), ns.getName());
    Substitution nsSub = subMap.get(nsModName);

    if (!combinedSubstitution.add(nsSub)) {
        throwNamespaceConflictException(module, ns, combinedSubstitution, nsSub);
    }
}

private void processGenericNamespace(Module module, Entry ns, Substitution combinedSubstitution) {
    Term nsTerm = ns.getValue().resolve(this);
    Substitution nsSub = new Substitution(nsTerm);

    if (!combinedSubstitution.add(nsSub)) {
        throwNamespaceConflictException(module, ns, combinedSubstitution, nsSub);
    }
}

private void throwNamespaceConflictException(Module module, Object ns, Substitution combinedSubstitution, Substitution nsSub) {
    System.err.println("Namespace conflict in module: " + module.getName());
    System.err.println("Namespace: " + ns);
    System.err.println("Current Substitution: " + combinedSubstitution);
    System.err.println("Conflicting Substitution: " + nsSub);
    throw new IllegalStateException("Namespace conflict in module: " + module.getName() + 
        "\nConsider using #req instead of #namespace and use references.");
}