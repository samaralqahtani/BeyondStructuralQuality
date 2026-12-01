public void toggleNamespaces(boolean flag) {
    Map<Term, Substitution> subMap = buildSubstitutionMap(flag);
    processModulesWithNamespaces(subMap);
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

private void processModulesWithNamespaces(Map<Term, Substitution> subMap) {
    for (int i = moduleList.size() - 1; i >= 0; i--) {
        Module m = moduleList.get(i);
        Collection<Entry> namespaces = getModuleNamespaces(m);
        Substitution moduleSubstitution = createModuleSubstitution(namespaces, m, subMap);
        m.substitute(moduleSubstitution);
    }
}

private Collection<Entry> getModuleNamespaces(Module m) {
    Collection<Entry> namespaces = this.getMatchingEntries(m.getName(), Term.sym("#namespace"), null);
    namespaces.addAll(this.getMatchingEntries(m.getName(), Term.sym("#nms"), null));
    return namespaces;
}

private Substitution createModuleSubstitution(Collection<Entry> namespaces, Module m, Map<Term, Substitution> subMap) {
    Substitution s = new Substitution(true);
    for (Entry ns : namespaces) {
        Term nsTerm = ns.getValue();
        if (nsTerm instanceof TupleTerm) {
            handleTupleNamespace(s, nsTerm, m);
        } else if (nsTerm instanceof SymbolicTerm) {
            handleSymbolicNamespace(s, ns, m, subMap);
        } else {
            handleDefaultNamespace(s, ns, m);
        }
    }
    return s;
}

private void handleTupleNamespace(Substitution s, Term nsTerm, Module m) {
    Term nsName = nsTerm.get(0);
    Term nsTable = this.resolveReference(nsTerm.get(1).asRef());
    
    Substitution nsSub = new Substitution();
    for (Term entry : nsTable.asCollection()) {
        nsSub.add(entry.get(nsName), entry.get(0));
    }
    
    if (!s.add(nsSub)) {
        handleNamespaceConflict(nsTerm, s, nsSub, m);
    }
}

private void handleSymbolicNamespace(Substitution s, Entry ns, Module m, Map<Term, Substitution> subMap) {
    System.out.println("[Warning] Deprecated #nms/#namespace usage: " + ns + ". Use (reference to) set of key-values instead.");
    Term nsModName = this.resolveModuleAlias(m.getName(), ns.getName());
    if (!s.add(subMap.get(nsModName))) {
        handleDeprecatedNamespaceConflict(subMap, ns, s, nsModName, m);
    }
}

private void handleDefaultNamespace(Substitution s, Entry ns, Module m) {
    Term nsTerm = ns.getValue().resolve(this);
    Substitution nsSub = new Substitution(nsTerm);
    if (!s.add(nsSub)) {
        handleDefaultNamespaceConflict(ns, s, m);
    }
}

private void handleNamespaceConflict(Term nsTerm, Substitution s, Substitution nsSub, Module m) {
    System.err.println("Namespace term: " + nsTerm);
    System.err.println("Substitution before: " + s);
    System.err.println("Substitution failed: " + nsSub);
    throw new IllegalStateException("Name space conflict in module: " + m.getName() + "\nConsider using #req instead of #namespace and use references.");
}

private void handleDeprecatedNamespaceConflict(Map<Term, Substitution> subMap, Entry ns, Substitution s, Term nsModName, Module m) {
    System.err.println(subMap);
    System.err.println(ns);
    System.err.println(s);
    System.err.println(nsModName);
    System.err.println(subMap.get(nsModName));
    throw new IllegalStateException("Name space conflict in module: " + m.getName() + "\nConsider using #req instead of #namespace and use references.");
}

private void handleDefaultNamespaceConflict(Entry ns, Substitution s, Module m) {
    System.err.println(ns);
    System.err.println(s);
    throw new IllegalStateException("Name space " + ns.getName() + " creates conflict in module: " + m.getName() + "\nConsider using #req instead of #namespace and use references or use a different namespace.");
}