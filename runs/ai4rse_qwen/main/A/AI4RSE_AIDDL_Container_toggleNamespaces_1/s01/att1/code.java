public void toggleNamespaces( boolean flag ) {
		Map<Term, Substitution> subMap = buildSubstitutionMap(flag);
		
		for (int i = moduleList.size() - 1; i >= 0; i--) {
			Module module = moduleList.get(i);
			Collection<Entry> namespaces = collectNamespaces(module);
			Substitution moduleSubstitution = createModuleSubstitution(namespaces, subMap, module);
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
	
	private Collection<Entry> collectNamespaces(Module module) {
		Collection<Entry> namespaces = this.getMatchingEntries(module.getName(), Term.sym("#namespace"), null);
		namespaces.addAll(this.getMatchingEntries(module.getName(), Term.sym("#nms"), null));
		return namespaces;
	}
	
	private Substitution createModuleSubstitution(Collection<Entry> namespaces, Map<Term, Substitution> subMap, Module module) {
		Substitution substitution = new Substitution(true);
		for (Entry ns : namespaces) {
			processNamespaceEntry(ns, substitution, subMap, module);
		}
		return substitution;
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
		
		Substitution nsSub = new Substitution();
		for (Term entry : nsTable.asCollection()) {
			nsSub.add(entry.get(nsName), entry.get(0));
		}
		
		if (!substitution.add(nsSub)) {
			handleNamespaceConflict(ns, substitution, nsSub, module, "Name space conflict in module: ");
		}
	}
	
	private void processSymbolicNamespace(Entry ns, Substitution substitution, Map<Term, Substitution> subMap, Module module) {
		System.out.println("[Warning] Deprecated #nms/#namespace usage: " + ns + ". Use (reference to) set of key-values instead.");
		Term nsModName = this.resolveModuleAlias(module.getName(), ns.getName());
		
		if (!substitution.add(subMap.get(nsModName))) {
			handleNamespaceConflict(ns, substitution, subMap.get(nsModName), module, "Name space conflict in module: ");
		}
	}
	
	private void processDefaultNamespace(Entry ns, Substitution substitution, Module module) {
		Term resolvedNsTerm = ns.getValue().resolve(this);
		Substitution nsSub = new Substitution(resolvedNsTerm);
		
		if (!substitution.add(nsSub)) {
			handleNamespaceConflict(ns, substitution, nsSub, module, "Name space " + ns.getName() + " creates conflict in module: ");
		}
	}
	
	private void handleNamespaceConflict(Entry ns, Substitution substitution, Substitution conflictingSub, Module module, String message) {
		System.err.println(ns);
		System.err.println(substitution);
		if (conflictingSub != null) {
			System.err.println(conflictingSub);
		}
		throw new IllegalStateException(message + module.getName() + "\nConsider using #req instead of #namespace and use references.");
	}