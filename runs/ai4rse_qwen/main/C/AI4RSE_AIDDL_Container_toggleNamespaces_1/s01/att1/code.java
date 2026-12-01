public void toggleNamespaces(boolean flag) {
    Map<Term, Substitution> subMap = buildSubstitutionMap(flag);
    processModules(subMap);
}

private Map<Term, Substitution> buildSubstitutionMap(boolean flag) {
    Map<Term, Substitution> subMap = new HashMap<>();
    for (int i = moduleList.size() - 1; i >= 0; i--) {
        Module m = moduleList.get(i);
        Substitution nsSub = m.getNamespaceSubstitution();
        if (!flag) {
            nsSub = nsSub.inverse();
        }
        subMap.put(m.getName(), nsSub);
    }
    return subMap;
}

private void processModules(Map<Term, Substitution> subMap) {
    for (int i = moduleList.size() - 1; i >= 0; i--) {
        Module m = moduleList.get(i);
        Collection<Entry> namespaces = getNamespaceEntries(m);
        Substitution moduleSubstitution = createModuleSubstitution(m, namespaces, subMap);
        m.substitute(moduleSubstitution);
    }
}

private Collection<Entry> getNamespaceEntries(Module m) {
    Collection<Entry> namespaces = this.getMatchingEntries(m.getName(), Term.sym("#namespace"), null);
    namespaces.addAll(this.getMatchingEntries(m.getName(), Term.sym("#nms"), null));
    return namespaces;
}

private Substitution createModuleSubstitution(Module m, Collection<Entry> namespaces, Map<Term, Substitution> subMap) {
    Substitution s = new Substitution(true);
    for (Entry ns : namespaces) {
        processNamespaceEntry(m, ns, s, subMap);
    }
    return s;
}

private void processNamespaceEntry(Module m, Entry ns, Substitution s, Map<Term, Substitution> subMap) {
    Term nsTerm = ns.getValue();
    if (nsTerm instanceof TupleTerm) {
        processTupleNamespace(m, ns, s, nsTerm);
    } else if (nsTerm instanceof SymbolicTerm) {
        processSymbolicNamespace(m, ns, s, subMap, nsTerm);
    } else {
        processDefaultNamespace(m, ns, s, nsTerm);
    }
}

private void processTupleNamespace(Module m, Entry ns, Substitution s, Term nsTerm) {
    Term nsName = nsTerm.get(0);
    Term nsTable = this.resolveReference(nsTerm.get(1).asRef());
    
    Substitution nsSub = new Substitution();
    for (Term entry : nsTable.asCollection()) {
        nsSub.add(entry.get(nsName), entry.get(0));
    }
    
    if (!s.add(nsSub)) {
        handleNamespaceConflict(m, ns, s, nsSub, "Name space conflict in module: " + m.getName() + "\nConsider using #req instead of #namespace and use references.");
    }
}

private void processSymbolicNamespace(Module m, Entry ns, Substitution s, Map<Term, Substitution> subMap, Term nsTerm) {
    System.out.println("[Warning] Deprecated #nms/#namespace usage: " + ns + ". Use (reference to) set of key-values instead.");
    Term nsModName = this.resolveModuleAlias(m.getName(), ns.getName());
    if (!s.add(subMap.get(nsModName))) {
        handleNamespaceConflict(m, ns, s, subMap.get(nsModName), "Name space conflict in module: " + m.getName() + "\nConsider using #req instead of #namespace and use references.");
    }
}

private void processDefaultNamespace(Module m, Entry ns, Substitution s, Term nsTerm) {
    Term resolvedNsTerm = nsTerm.resolve(this);
    Substitution nsSub = new Substitution(resolvedNsTerm);
    if (!s.add(nsSub)) {
        handleNamespaceConflict(m, ns, s, nsSub, "Name space " + ns.getName() + " creates conflict in module: " + m.getName() + "\nConsider using #req instead of #namespace and use references or use a different namespace.");
    }
}

private void handleNamespaceConflict(Module m, Entry ns, Substitution s, Substitution conflictingSub, String message) {
    System.err.println("Namespace term: " + ns);
    System.err.println("Substitution before: " + s);
    System.err.println("Substitution failed: " + conflictingSub);
    throw new IllegalStateException(message);
}