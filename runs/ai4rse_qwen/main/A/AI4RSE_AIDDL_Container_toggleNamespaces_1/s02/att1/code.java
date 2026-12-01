public void toggleNamespaces( boolean flag ) {
		Map<Term, Substitution> subMap = buildSubstitutionMap(flag);
		
		for ( int i = moduleList.size()-1; i >= 0 ; i-- ) {
			Module m = moduleList.get(i);
			Substitution namespaceSub = buildNamespaceSubstitution(m, subMap);
			m.substitute(namespaceSub);
		}
	}
	
	private Map<Term, Substitution> buildSubstitutionMap(boolean flag) {
		Map<Term, Substitution> subMap = new HashMap<>();
		for ( int i = moduleList.size()-1; i >= 0 ; i-- ) {
			Module m = moduleList.get(i);
			Substitution nsSub = m.getNamespaceSubstitution();
			if ( !flag ) {
				nsSub = nsSub.inverse();
			}
			subMap.put(m.getName(), nsSub);
		}
		return subMap;
	}
	
	private Substitution buildNamespaceSubstitution(Module module, Map<Term, Substitution> subMap) {
		Collection<Entry> namespaces = getMatchingEntries(module.getName(), Term.sym("#namespace"), null);
		namespaces.addAll(getMatchingEntries(module.getName(), Term.sym("#nms"), null));
		
		Substitution resultSub = new Substitution(true);
		for ( Entry ns : namespaces ) {
			processNamespaceEntry(ns, module, subMap, resultSub);
		}
		return resultSub;
	}
	
	private void processNamespaceEntry(Entry ns, Module module, Map<Term, Substitution> subMap, Substitution resultSub) {
		Term nsTerm = ns.getValue();
		
		if ( nsTerm instanceof TupleTerm ) {
			processTupleNamespace(nsTerm, module, resultSub);
		} else if ( nsTerm instanceof SymbolicTerm ) {
			processSymbolicNamespace(ns, module, subMap, resultSub);
		} else {
			processDefaultNamespace(ns, module, resultSub);
		}
	}
	
	private void processTupleNamespace(Term nsTerm, Module module, Substitution resultSub) {
		Term nsName = nsTerm.get(0);
		Term nsTable = resolveReference(nsTerm.get(1).asRef());
		
		Substitution nsSub = new Substitution();
		for ( Term entry : nsTable.asCollection() ) {
			nsSub.add(entry.get(nsName), entry.get(0));
		}
		
		if ( !resultSub.add(nsSub) ) {
			handleNamespaceConflict(nsTerm, resultSub, nsSub, module.getName(), 
				"Name space conflict in module: " + module.getName() + "\nConsider using #req instead of #namespace and use references.");
		}
	}
	
	private void processSymbolicNamespace(Entry ns, Module module, Map<Term, Substitution> subMap, Substitution resultSub) {
		System.out.println("[Warning] Deprecated #nms/#namespace usage: "+ns+". Use (reference to) set of key-values instead.");
		Term nsModName = resolveModuleAlias(module.getName(), ns.getName());
		
		if ( !resultSub.add(subMap.get(nsModName)) ) {
			handleNamespaceConflict(null, resultSub, subMap.get(nsModName), module.getName(),
				"Name space conflict in module: " + module.getName() + "\nConsider using #req instead of #namespace and use references.");
		}
	}
	
	private void processDefaultNamespace(Entry ns, Module module, Substitution resultSub) {
		Term nsTermResolved = ns.getValue().resolve(this);
		Substitution nsSub = new Substitution(nsTermResolved);
		
		if ( !resultSub.add(nsSub) ) {
			handleNamespaceConflict(ns, resultSub, nsSub, module.getName(),
				"Name space "+ns.getName()+" creates conflict in module: " + module.getName() + "\nConsider using #req instead of #namespace and use references or use a different namespace.");
		}
	}
	
	private void handleNamespaceConflict(Term nsTerm, Substitution currentSub, Substitution failedSub, 
			Term moduleName, String errorMessage) {
		if ( nsTerm != null ) {
			System.err.println("Namespace term: " + nsTerm);
		}
		System.err.println("Substitution before: " + currentSub);
		if ( failedSub != null ) {
			System.err.println("Substitution failed: " + failedSub);
		}
		throw new IllegalStateException(errorMessage);
	}