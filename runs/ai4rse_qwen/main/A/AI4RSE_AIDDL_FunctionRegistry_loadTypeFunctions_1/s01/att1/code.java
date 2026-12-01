public void loadTypeFunctions( Container C ) {
		Evaluator eval = (Evaluator)this.getFunction(Uri.EVAL);
		
		for ( int j = C.getModuleNames().size()-1 ; j >= 0; j-- ) {
			Term m = C.getModuleNames().get(j);
			if ( verbose ) {
				Logger.msg("FunReg", "Looking for types in module: " + m);
				Logger.incDepth();
			}

			Collection<Entry> all = C.getMatchingEntries(m, Term.sym("#type"), Term.anonymousVar());
			processTypeEntries(all, m, eval);
			
			if ( verbose ) Logger.decDepth();
		}
	}
	
	private void processTypeEntries(Collection<Entry> entries, Term module, Evaluator eval) {
		for ( Entry e : entries ) {
			Term name = e.getName();
			if ( name instanceof SymbolicTerm ) {
				processSymbolicTypeEntry(e, module, eval);
			} else if ( name instanceof TupleTerm ) {
				processTupleTypeEntry(e, module, eval);
			} else {
				throw new IllegalArgumentException("#type entry name not symbolic or tuple: " + name);
			}
		}
	}
	
	private void processSymbolicTypeEntry(Entry entry, Term module, Evaluator eval) {
		Term name = entry.getName();
		Term typeUri = module.asSym().concat(name.asSym());

		eval.setEvalAllReferences(true);
		Term typeDef = eval.apply(entry.getValue());
		eval.setEvalAllReferences(false);
		Function typeFun = new TypeChecker(typeDef, eval);
		
		if ( verbose ) Logger.msg("FunReg", "Registered type: " + typeUri);
		this.addFunction(typeUri, typeFun);
	}
	
	private void processTupleTypeEntry(Entry entry, Term module, Evaluator eval) {
		Term name = entry.getName();
		SymbolicTerm baseUri = module.asSym().concat(name.get(0).asSym());

		eval.setEvalAllReferences(true);
		Term typeDef = eval.apply(entry.getValue());
		eval.setEvalAllReferences(false);
		
		LockableList genArgsList = extractGenericArguments(name);
		Term genArgs = genArgsList.size() == 1 ? genArgsList.get(0) : Term.tuple(genArgsList);

		Function genericTypeChecker = new GenericTypeChecker(baseUri, genArgs, typeDef, eval, this);
		
		if ( verbose ) Logger.msg("FunReg", "Registered generic type: " + baseUri);
		this.addFunction(baseUri, genericTypeChecker);
	}
	
	private LockableList extractGenericArguments(Term name) {
		LockableList genArgsList = new LockableList();
		for ( int i = 1 ; i < name.size() ; i++ ) {
			genArgsList.add(name.get(i));
		}
		return genArgsList;
	}