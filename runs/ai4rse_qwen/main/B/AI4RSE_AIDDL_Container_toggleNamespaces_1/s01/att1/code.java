public void toggleNamespaces( boolean flag ) {
		Map<Term, Substitution> substitutionMap = buildSubstitutionMap(flag);
		applyNamespaceSubstitutions(substitutionMap);
	}

	private Map<Term, Substitution> buildSubstitutionMap(boolean flag) {
		Map<Term, Substitution> sub_map = new HashMap<>();
		for (int i = moduleList.size() - 1; i >= 0; i--) {
			Module m = moduleList.get(i);
			Substitution ns_sub = m.getNamespaceSubstitution();
			if (!flag) {
				ns_sub = ns_sub.inverse();
			}
			sub_map.put(m.getName(), ns_sub);
		}
		return sub_map;
	}

	private void applyNamespaceSubstitutions(Map<Term, Substitution> substitutionMap) {
		for (int i = moduleList.size() - 1; i >= 0; i--) {
			Module m = moduleList.get(i);
			Collection<Entry> namespaces = getNamespaceEntries(m);
			Substitution moduleSubstitution = createModuleSubstitution(m, namespaces, substitutionMap);
			m.substitute(moduleSubstitution);
		}
	}

	private Collection<Entry> getNamespaceEntries(Module m) {
		Collection<Entry> namespaces = this.getMatchingEntries(m.getName(), Term.sym("#namespace"), null);
		namespaces.addAll(this.getMatchingEntries(m.getName(), Term.sym("#nms"), null));
		return namespaces;
	}

	private Substitution createModuleSubstitution(Module m, Collection<Entry> namespaces, Map<Term, Substitution> substitutionMap) {
		Substitution s = new Substitution(true);
		for (Entry ns : namespaces) {
			processNamespaceEntry(m, ns, s, substitutionMap);
		}
		return s;
	}

	private void processNamespaceEntry(Module m, Entry ns, Substitution s, Map<Term, Substitution> substitutionMap) {
		Term ns_term = ns.getValue();
		if (ns_term instanceof TupleTerm) {
			processTupleNamespace(m, ns, s, ns_term);
		} else if (ns_term instanceof SymbolicTerm) {
			processSymbolicNamespace(m, ns, s, substitutionMap);
		} else {
			processDefaultNamespace(m, ns, s);
		}
	}

	private void processTupleNamespace(Module m, Entry ns, Substitution s, Term ns_term) {
		Term ns_name = ns_term.get(0);
		Term ns_table = this.resolveReference(ns_term.get(1).asRef());

		Substitution ns_sub = new Substitution();
		for (Term entry : ns_table.asCollection()) {
			ns_sub.add(entry.get(ns_name), entry.get(0));
		}

		if (!s.add(ns_sub)) {
			handleNamespaceConflict(m, ns, s, ns_sub, "Name space conflict in module: " + m.getName() + "\nConsider using #req instead of #namespace and use references.");
		}
	}

	private void processSymbolicNamespace(Module m, Entry ns, Substitution s, Map<Term, Substitution> substitutionMap) {
		System.out.println("[Warning] Deprecated #nms/#namespace usage: " + ns + ". Use (reference to) set of key-values instead.");
		Term ns_mod_name = this.resolveModuleAlias(m.getName(), ns.getName());
		if (!s.add(substitutionMap.get(ns_mod_name))) {
			handleNamespaceConflict(m, ns, s, substitutionMap.get(ns_mod_name), "Name space conflict in module: " + m.getName() + "\nConsider using #req instead of #namespace and use references.");
		}
	}

	private void processDefaultNamespace(Module m, Entry ns, Substitution s) {
		Term nsTerm = ns.getValue().resolve(this);
		Substitution nsSub = new Substitution(nsTerm);
		if (!s.add(nsSub)) {
			handleNamespaceConflict(m, ns, s, nsSub, "Name space " + ns.getName() + " creates conflict in module: " + m.getName() + "\nConsider using #req instead of #namespace and use references or use a different namespace.");
		}
	}

	private void handleNamespaceConflict(Module m, Entry ns, Substitution s, Substitution failedSub, String message) {
		System.err.println("Namespace term: " + ns);
		System.err.println("Substitution before: " + s);
		System.err.println("Substitution failed: " + failedSub);
		throw new IllegalStateException(message);
	}