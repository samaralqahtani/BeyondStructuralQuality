public void toggleNamespaces(boolean flag) {
    Map<Term, Substitution> subMap = createNamespaceSubstitutionMap(flag);

    for (Module module : reverse(moduleList)) {
        Collection<Entry> namespaces = collectNamespaceEntries(module);
        Substitution substitution = new Substitution(true);

        for (Entry ns : namespaces) {
            processNamespaceEntry(module, ns, substitution, subMap);
        }

        module.substitute(substitution);
    }
}

private Map<Term, Substitution> createNamespaceSubstitutionMap(boolean flag) {
    Map<Term, Substitution> subMap = new HashMap<>();
    for (Module module : reverse(moduleList)) {
        Substitution nsSub = module.getNamespaceSubstitution();
        subMap.put(module.getName(), flag ? nsSub : nsSub.inverse());
    }
    return subMap;
}

private Collection<Entry> collectNamespaceEntries(Module module) {
    Collection<Entry> namespaces = new ArrayList<>();
    namespaces.addAll(this.getMatchingEntries(module.getName(), Term.sym("#namespace"), null));
    namespaces.addAll(this.getMatchingEntries(module.getName(), Term.sym("#nms"), null));
    return namespaces;
}

private void processNamespaceEntry(Module module, Entry ns, Substitution substitution, Map<Term, Substitution> subMap) {
    Term nsTerm = ns.getValue();

    if (nsTerm instanceof TupleTerm) {
        processTupleNamespace(module, nsTerm, substitution);
    } else if (nsTerm instanceof SymbolicTerm) {
        processSymbolicNamespace(module, ns, substitution, subMap);
    } else {
        processDefaultNamespace(ns, substitution);
    }
}

private void processTupleNamespace(Module module, Term nsTerm, Substitution substitution) {
    Term nsName = nsTerm.get(0);
    Term nsTable = this.resolveReference(nsTerm.get(1).asRef());
    Substitution nsSub = createSubstitutionFromTable(nsName, nsTable);

    if (!substitution.add(nsSub)) {
        throwNamespaceConflict("Tuple", nsTerm, substitution, nsSub, module);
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
        throwNamespaceConflict("Symbolic", ns, substitution, subMap.get(nsModName), module);
    }
}

private void processDefaultNamespace(Entry ns, Substitution substitution) {
    Term nsTerm = ns.getValue().resolve(this);
    Substitution nsSub = new Substitution(nsTerm);

    if (!substitution.add(nsSub)) {
        throwNamespaceConflict("Default", ns, substitution, nsSub, null);
    }
}

private void throwNamespaceConflict(String type, Object ns, Substitution substitution, Substitution nsSub, Module module) {
    System.err.println("Namespace type: " + type);
    System.err.println("Namespace: " + ns);
    System.err.println("Substitution before: " + substitution);
    System.err.println("Substitution failed: " + nsSub);
    String moduleName = (module != null) ? module.getName() : "unknown";
    throw new IllegalStateException("Namespace conflict in module: " + moduleName +
            "\nConsider using #req instead of #namespace and use references.");
}

private <T> List<T> reverse(List<T> list) {
    List<T> reversed = new ArrayList<>(list);
    Collections.reverse(reversed);
    return reversed;
}