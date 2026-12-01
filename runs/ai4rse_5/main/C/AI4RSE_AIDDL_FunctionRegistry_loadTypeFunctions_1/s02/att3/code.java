public void loadTypeFunctions(Container container) {
	Evaluator evaluator = (Evaluator) getFunction(Uri.EVAL);
	List<Term> modules = container.getModuleNames();

	for (int index = modules.size() - 1; index >= 0; index--) {
		Term module = modules.get(index);
		boolean loggingEnabled = verbose;

		if (loggingEnabled) {
			Logger.msg("FunReg", "Looking for types in module: " + module);
			Logger.incDepth();
		}

		try {
			Collection<Entry> entries = container.getMatchingEntries(
					module,
					Term.sym("#type"),
					Term.anonymousVar());

			for (Entry entry : entries) {
				registerType(module.asSym(), entry, evaluator);
			}
		} finally {
			if (loggingEnabled) {
				Logger.decDepth();
			}
		}
	}
}

private void registerType(
		SymbolicTerm module,
		Entry entry,
		Evaluator evaluator) {

	Term name = entry.getName();
	if (!(name instanceof SymbolicTerm) && !(name instanceof TupleTerm)) {
		throw new IllegalArgumentException(
				"#type entry name not symbolic or tuple: " + name);
	}

	Term definition;
	evaluator.setEvalAllReferences(true);
	try {
		definition = evaluator.apply(entry.getValue());
	} finally {
		evaluator.setEvalAllReferences(false);
	}

	SymbolicTerm uri;
	Function checker;
	String description;

	if (name instanceof SymbolicTerm) {
		uri = module.concat(name.asSym());
		checker = new TypeChecker(definition, evaluator);
		description = "Registered type: ";
	} else {
		uri = module.concat(name.get(0).asSym());
		checker = new GenericTypeChecker(
				uri,
				getGenericArguments(name),
				definition,
				evaluator,
				this);
		description = "Registered generic type: ";
	}

	addFunction(uri, checker);
	if (verbose) {
		Logger.msg("FunReg", description + uri);
	}
}

private Term getGenericArguments(Term name) {
	LockableList arguments = new LockableList();
	for (int index = 1; index < name.size(); index++) {
		arguments.add(name.get(index));
	}
	return arguments.size() == 1
			? arguments.get(0)
			: Term.tuple(arguments);
}