public void loadTypeFunctions(Container container) {
	Evaluator evaluator = (Evaluator) getFunction(Uri.EVAL);

	for (int i = container.getModuleNames().size() - 1; i >= 0; i--) {
		Term module = container.getModuleNames().get(i);

		if (verbose) {
			Logger.msg("FunReg", "Looking for types in module: " + module);
			Logger.incDepth();
		}

		try {
			for (Entry entry : container.getMatchingEntries(
					module,
					Term.sym("#type"),
					Term.anonymousVar())) {

				String registrationMessage = registerTypeFunction(module, entry, evaluator);
				if (verbose) {
					Logger.msg("FunReg", registrationMessage);
				}
			}
		} finally {
			if (verbose) {
				Logger.decDepth();
			}
		}
	}
}

private String registerTypeFunction(Term module, Entry entry, Evaluator evaluator) {
	Term name = entry.getName();

	if (!(name instanceof SymbolicTerm) && !(name instanceof TupleTerm)) {
		throw new IllegalArgumentException(
			"#type entry name not symbolic or tuple: " + name
		);
	}

	Term typeDefinition;
	evaluator.setEvalAllReferences(true);
	try {
		typeDefinition = evaluator.apply(entry.getValue());
	} finally {
		evaluator.setEvalAllReferences(false);
	}

	if (name instanceof SymbolicTerm) {
		Term typeUri = module.asSym().concat(name.asSym());
		addFunction(typeUri, new TypeChecker(typeDefinition, evaluator));
		return "Registered type: " + typeUri;
	}

	SymbolicTerm baseUri = module.asSym().concat(name.get(0).asSym());
	LockableList genericArguments = new LockableList();

	for (int i = 1; i < name.size(); i++) {
		genericArguments.add(name.get(i));
	}

	Term arguments = genericArguments.size() == 1
		? genericArguments.get(0)
		: Term.tuple(genericArguments);

	addFunction(
		baseUri,
		new GenericTypeChecker(
			baseUri,
			arguments,
			typeDefinition,
			evaluator,
			this
		)
	);

	return "Registered generic type: " + baseUri;
}