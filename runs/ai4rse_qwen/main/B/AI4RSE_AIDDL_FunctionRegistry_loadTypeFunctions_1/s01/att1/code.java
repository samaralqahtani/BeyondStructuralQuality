public void loadTypeFunctions( Container C ) {
		Evaluator eval = (Evaluator)this.getFunction(Uri.EVAL);
		
		for ( int j = C.getModuleNames().size()-1 ; j >= 0; j-- ) {
			Term m = C.getModuleNames().get(j);
			if ( verbose ) {
				Logger.msg("FunReg", "Looking for types in module: " + m);
				Logger.incDepth();
			}

			Collection<Entry> all = C.getMatchingEntries(m, Term.sym("#type"), Term.anonymousVar());
			for ( Entry e : all ) {
				Term name = e.getName();
				if ( name instanceof SymbolicTerm ) {
					handleSymbolicType(C, eval, m, e, name.asSym());
				} else if ( name instanceof TupleTerm ) {
					handleTupleType(C, eval, m, e, name.asTuple());
				} else {
					throw new IllegalArgumentException("#type entry name not symbolic or tuple: " + name);
				}
			}
			if ( verbose ) Logger.decDepth();
		}
	}
	
	private void handleSymbolicType(Container C, Evaluator eval, Term m, Entry e, SymbolicTerm name) {
		Term typeUri = m.asSym().concat(name);
		
		eval.setEvalAllReferences(true);
		Term typeDef = eval.apply(e.getValue());
		eval.setEvalAllReferences(false);
		Function typeFun = new TypeChecker(typeDef, eval);
		if ( verbose ) Logger.msg("FunReg", "Registered type: " + typeUri);
		this.addFunction(typeUri, typeFun);
	}
	
	private void handleTupleType(Container C, Evaluator eval, Term m, Entry e, TupleTerm name) {
		SymbolicTerm baseUri = m.asSym().concat(name.get(0).asSym());
		
		eval.setEvalAllReferences(true);
		Term typeDef = eval.apply(e.getValue());
		eval.setEvalAllReferences(false);
		LockableList genArgsList = new LockableList();
		for ( int i = 1 ; i < name.size() ; i++ ) {
			genArgsList.add(name.get(i));
		}
		Term genArgs = genArgsList.size() == 1 ? genArgsList.get(0) : Term.tuple(genArgsList);
		
		Function genericTypeChecker = new GenericTypeChecker(baseUri, genArgs, typeDef, eval, this);
		if ( verbose ) Logger.msg("FunReg", "Registered generic type: " + baseUri);
		this.addFunction(baseUri, genericTypeChecker);
	}