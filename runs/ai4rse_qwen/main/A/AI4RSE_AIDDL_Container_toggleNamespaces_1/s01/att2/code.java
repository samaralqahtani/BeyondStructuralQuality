public void toggleNamespaces(boolean flag) {
    Map<Term, Substitution> subMap = buildSubstitutionMap(flag);
    
    for (int i = moduleList.size() - 1; i >= 0; i--) {
        Module module = moduleList.get(i);
        Substitution moduleSubstitution = processModuleNamespaces(module, subMap);
        module.substitute(moduleSubstitution);
    }
}

private Map<Term, Substitution> buildSubstitutionMap(boolean flag) {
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

private Substitution processModuleNamespaces(Module module, Map<Term, Substitution> subMap) {
    Collection<Entry> namespaces = collectNamespaces(module);
    Substitution substitution = new Substitution(true);
    
    for (Entry ns : namespaces) {
        processNamespaceEntry(ns, substitution, subMap, module);
    }
    
    return substitution;
}

private Collection<Entry> collectNamespaces(Module module) {
    Collection<Entry> namespaces = this.getMatchingEntries(module.getName(), Term.sym("#namespace"), null);
    namespaces.addAll(this.getMatchingEntries(module.getName(), Term.sym("#nms"), null));
    return namespaces;
}

private void processNamespaceEntry(Entry ns, Substitution substitution, Map<Term, Substitution> subMap, Module module) {
    Term nsTerm = ns.getValue();
    
    if (nsTerm instanceof TupleTerm) {
        processTupleNamespace(ns, substitution, module);
    } else if (nsTerm instanceof SymbolicTerm) {
        processSymbolicNamespace(ns, substitution, subMap, module);
    } else {
        processDefaultNamespace(ns, substitution, module);
    }
}

private void processTupleNamespace(Entry ns, Substitution substitution, Module module) {
    Term nsTerm = ns.getValue();
    Term nsName = nsTerm.get(0);
    Term nsTable = this.resolveReference(nsTerm.get(1).asRef());
    
    Substitution nsSub = createSubstitutionFromTable(nsTable, nsName);
    
    if (!substitution.add(nsSub)) {
        reportTupleConflict(ns, substitution, nsSub, module);
    }
}

private Substitution createSubstitutionFromTable(Term nsTable, Term nsName) {
    Substitution nsSub = new Substitution();
    for (Term entry : nsTable.asCollection()) {
        nsSub.add(entry.get(nsName), entry.get(0));
    }
    return nsSub;
}

private void processSymbolicNamespace(Entry ns, Substitution substitution, Map<Term, Substitution> subMap, Module module) {
    System.out.println("[Warning] Deprecated #nms/#namespace usage: " + ns + ". Use (reference to) set of key-values instead.");
    Term nsModName = this.resolveModuleAlias(module.getName(), ns.getName());
    Substitution targetSub = subMap.get(nsModName);
    
    if (!substitution.add(targetSub)) {
        reportSymbolicConflict(ns, substitution, targetSub, module);
    }
}

private void processDefaultNamespace(Entry ns, Substitution substitution, Module module) {
    Term resolvedNsTerm = ns.getValue().resolve(this);
    Substitution nsSub = new Substitution(resolvedNsTerm);
    
    if (!substitution.add(nsSub)) {
        reportDefaultConflict(ns, substitution, nsSub, module);
    }
}

private void reportTupleConflict(Entry ns, Substitution substitution, Substitution nsSub, Module module) {
    System.err.println("Namespace term: " + ns.getValue());
    System.err.println("Substitution before: " + substitution);
    System.err.println("Substitution failed: " + nsSub);
    throw new IllegalStateException("Name space conflict in module: " + module.getName() + 
        "\nConsider using #req instead of #namespace and use references.");
}

private void reportSymbolicConflict(Entry ns, Substitution substitution, Substitution targetSub, Module module) {
    System.err.println(substitution);
    System.err.println(ns);
    System.err.println(targetSub);
    System.err.println(module.getName());
    System.err.println(targetSub);
    throw new IllegalStateException("Name space conflict in module: " + module.getName() + 
        "\nConsider using #req instead of #namespace and use references.");
}

private void reportDefaultConflict(Entry ns, Substitution substitution, Substitution nsSub, Module module) {
    System.err.println(ns);
    System.err.println(substitution);
    throw new IllegalStateException("Name space " + ns.getName() + " creates conflict in module: " + 
        module.getName() + "\nConsider using #req instead of #namespace and use references or use a different namespace.");
}