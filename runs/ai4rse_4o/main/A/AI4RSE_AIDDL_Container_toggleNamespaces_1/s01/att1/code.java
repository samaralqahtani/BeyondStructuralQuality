public void toggleNamespaces(boolean flag) {
    Map<Term, Substitution> subMap = createNamespaceSubstitutionMap(flag);

    for (int i = moduleList.size() - 1; i >= 0; i--) {
        Module module = moduleList.get(i);
        Collection<Entry> namespaces = collectNamespaceEntries(module);

        Substitution substitution = new Substitution(true);
        processNamespaces(module, namespaces, substitution, subMap);

        module.substitute(substitution);
    }
}

private Map<Term, Substitution> createNamespaceSubstitutionMap(boolean flag) {
    Map<Term, Substitution> subMap = new HashMap<>();
    for (int i = moduleList.size() - 1; i >= 0; i--) {
        Module module = moduleList.get(i);
        Substitution nsSub = module.getNamespaceSubstitution();
        if (!flag) {
            nsSub = nsSub.inverse();
        }
        subMap.put(module.getName(), nsSub);
    }
    return subMap;
}

private Collection<Entry> collectNamespaceEntries(Module module) {
    Collection<Entry> namespaces = this.getMatchingEntries(module.getName(), Term.sym("#namespace"), null);
    namespaces.addAll(this.getMatchingEntries(module.getName(), Term.sym("#nms"), null));
    return namespaces;
}

private void processNamespaces(Module module, Collection<Entry> namespaces, Substitution substitution, Map<Term, Substitution> subMap) {
    for (Entry ns : namespaces) {
        Term nsTerm = ns.getValue();
        if (nsTerm instanceof TupleTerm) {
            processTupleNamespace(module, nsTerm, substitution);
        } else if (nsTerm instanceof SymbolicTerm) {
            processSymbolicNamespace(module, ns, substitution, subMap);
        } else {
            processDefaultNamespace(ns, substitution);
        }
    }
}

private void processTupleNamespace(Module module, Term nsTerm, Substitution substitution) {
    Term nsName = nsTerm.get(0);
    Term nsTable = this.resolveReference(nsTerm.get(1).asRef());

    Substitution nsSub = createSubstitutionFromTable(nsName, nsTable);

    if (!substitution.add(nsSub)) {
        handleNamespaceConflict(nsTerm, substitution, nsSub, module);
    }
}

private Substitution createSubstitutionFromTable(Term nsName, Term nsTable) {
    Substitution nsSub = new Substitution();
    for (Term entry : nsTable.asCollection()) {
        nsSub.add(entry.get(nsName), entry.get(0));
    }
    return nsSub;
}

private void processSymbolicNamespace(Module module, Entry ns, Substitution substitution, Map<Term, Substitution> subMap) {
    System.out.println("[Warning] Deprecated #nms/#namespace usage: " + ns + ". Use (reference to) set of key-values instead.");
    Term nsModName = this.resolveModuleAlias(module.getName(), ns.getName());

    if (!substitution.add(subMap.get(nsModName))) {
        handleSymbolicNamespaceConflict(ns, substitution, nsModName, subMap, module);
    }
}

private void processDefaultNamespace(Entry ns, Substitution substitution) {
    Term nsTerm = ns.getValue().resolve(this);
    Substitution nsSub = new Substitution(nsTerm);

    if (!substitution.add(nsSub)) {
        handleDefaultNamespaceConflict(ns, substitution);
    }
}

private void handleNamespaceConflict(Term nsTerm, Substitution substitution, Substitution nsSub, Module module) {
    System.err.println("Namespace term: " + nsTerm);
    System.err.println("Substitution before: " + substitution);
    System.err.println("Substitution failed: " + nsSub);
    throw new IllegalStateException("Name space conflict in module: " + module.getName() +
            "\nConsider using #req instead of #namespace and use references.");
}

private void handleSymbolicNamespaceConflict(Entry ns, Substitution substitution, Term nsModName, Map<Term, Substitution> subMap, Module module) {
    System.err.println(subMap);
    System.err.println(ns);
    System.err.println(substitution);
    System.err.println(nsModName);
    System.err.println(subMap.get(nsModName));
    throw new IllegalStateException("Name space conflict in module: " + module.getName() +
            "\nConsider using #req instead of #namespace and use references.");
}

private void handleDefaultNamespaceConflict(Entry ns, Substitution substitution) {
    System.err.println(ns);
    System.err.println(substitution);
    throw new IllegalStateException("Name space " + ns.getName() + " creates conflict in module: " +
            "\nConsider using #req instead of #namespace and use references or use a different namespace.");
}