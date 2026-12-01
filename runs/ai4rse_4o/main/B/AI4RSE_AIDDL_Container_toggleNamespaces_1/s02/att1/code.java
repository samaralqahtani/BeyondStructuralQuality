public void toggleNamespaces(boolean flag) {
    Map<Term, Substitution> subMap = prepareNamespaceSubstitutions(flag);
    for (Module module : moduleList) {
        Substitution combinedSubstitution = processNamespaces(module, subMap);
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
    Collection<Entry> namespaces = new ArrayList<>();
    namespaces.addAll(this.getMatchingEntries(module.getName(), Term.sym("#namespace"), null));
    namespaces.addAll(this.getMatchingEntries(module.getName(), Term.sym("#nms"), null));
    return namespaces;
}

private void processTupleNamespace(Module module, Term nsTerm, Substitution combinedSubstitution) {
    Term nsName = nsTerm.get(0);
    Term nsTable = this.resolveReference(nsTerm.get(1).asRef());
    Substitution nsSub = new Substitution();

    for (Term entry : nsTable.asCollection()) {
        nsSub.add(entry.get(nsName), entry.get(0));
    }

    if (!combinedSubstitution.add(nsSub)) {
        throwNamespaceConflictException(module, nsTerm, combinedSubstitution, nsSub);
    }
}

private void processSymbolicNamespace(Module module, Entry ns, Map<Term, Substitution> subMap, Substitution combinedSubstitution) {
    System.out.println("[Warning] Deprecated #nms/#namespace usage: " + ns + ". Use (reference to) set of key-values instead.");
    Term nsModName = this.resolveModuleAlias(module.getName(), ns.getName());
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
    System.err.println("Namespace conflict detected:");
    System.err.println("Namespace: " + ns);
    System.err.println("Current Substitution: " + combinedSubstitution);
    System.err.println("Conflicting Substitution: " + nsSub);
    throw new IllegalStateException("Namespace conflict in module: " + module.getName() +
            "\nConsider using #req instead of #namespace and use references.");
}