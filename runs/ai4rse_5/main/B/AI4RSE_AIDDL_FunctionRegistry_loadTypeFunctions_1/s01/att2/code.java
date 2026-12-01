public void loadTypeFunctions(Container container) {
	Evaluator evaluator = (Evaluator) getFunction(Uri.EVAL);
	List<Term> modules = new ArrayList<Term>(container.getModuleNames());
	Collections.reverse(modules);

	modules.forEach(module -> {
		if (verbose) {
			Logger.msg("FunReg", "Looking for types in module: " + module);
			Logger.incDepth();
		}

		try {
			container.getMatchingEntries(
					module,
					Term.sym("#type"),
					Term.anonymousVar())
				.forEach(entry -> registerTypeFunction(module, entry, evaluator));
		} finally {
			if (verbose) {
				Logger.decDepth();
			}
		}
	});
}

private void registerTypeFunction(Term module, Entry entry, Evaluator evaluator) {
	Term typeDefinition;
	evaluator.setEvalAllReferences(true);
	try {
		typeDefinition = evaluator.apply(entry.getValue());
	} finally {
		evaluator.setEvalAllReferences(false);
	}

	Term name = entry.getName();
	if (name instanceof SymbolicTerm) {
		SymbolicTerm typeUri = module.asSym().concat(name.asSym());
		addFunction(typeUri, new TypeChecker(typeDefinition, evaluator));

		if (verbose) {
			Logger.msg("FunReg", "Registered type: " + typeUri);
		}
		return;
	}

	if (!(name instanceof TupleTerm)) {
		throw new IllegalArgumentException(
				"#type entry name not symbolic or tuple: " + name);
	}

	SymbolicTerm baseUri = module.asSym().concat(name.get(0).asSym());
	LockableList arguments = new LockableList();
	for (int i = 1; i < name.size(); i++) {
		arguments.add(name.get(i));
	}

	Term genericArguments = arguments.size() == 1
			? arguments.get(0)
			: Term.tuple(arguments);

	addFunction(
			baseUri,
			new GenericTypeChecker(
					baseUri,
					genericArguments,
					typeDefinition,
					evaluator,
					this));

	if (verbose) {
		Logger.msg("FunReg", "Registered generic type: " + baseUri);
	}
}