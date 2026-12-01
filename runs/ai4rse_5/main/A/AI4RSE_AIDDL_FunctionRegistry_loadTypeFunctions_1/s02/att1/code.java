public void loadTypeFunctions(Container container) {
	Evaluator evaluator = (Evaluator) getFunction(Uri.EVAL);

	for (int i = container.getModuleNames().size() - 1; i >= 0; i--) {
		Term module = container.getModuleNames().get(i);
		loadModuleTypes(container, module, evaluator);
	}
}

private void loadModuleTypes(Container container, Term module, Evaluator evaluator) {
	logModuleSearch(module);

	try {
		Collection<Entry> entries = container.getMatchingEntries(
			module,
			Term.sym("#type"),
			Term.anonymousVar()
		);

		for (Entry entry : entries) {
			registerType(module, entry, evaluator);
		}
	} finally {
		if (verbose) {
			Logger.decDepth();
		}
	}
}

private void logModuleSearch(Term module) {
	if (verbose) {
		Logger.msg("FunReg", "Looking for types in module: " + module);
		Logger.incDepth();
	}
}

private void registerType(Term module, Entry entry, Evaluator evaluator) {
	Term name = entry.getName();
	Term typeDefinition = evaluateTypeDefinition(entry.getValue(), evaluator);

	if (name instanceof SymbolicTerm) {
		registerConcreteType(module, name, typeDefinition, evaluator);
		return;
	}

	if (name instanceof TupleTerm) {
		registerGenericType(module, name, typeDefinition, evaluator);
		return;
	}

	throw new IllegalArgumentException(
		"#type entry name not symbolic or tuple: " + name
	);
}

private Term evaluateTypeDefinition(Term value, Evaluator evaluator) {
	evaluator.setEvalAllReferences(true);
	try {
		return evaluator.apply(value);
	} finally {
		evaluator.setEvalAllReferences(false);
	}
}

private void registerConcreteType(
		Term module,
		Term name,
		Term typeDefinition,
		Evaluator evaluator) {

	Term typeUri = module.asSym().concat(name.asSym());
	Function typeChecker = new TypeChecker(typeDefinition, evaluator);

	logRegistration("Registered type: ", typeUri);
	addFunction(typeUri, typeChecker);
}

private void registerGenericType(
		Term module,
		Term name,
		Term typeDefinition,
		Evaluator evaluator) {

	SymbolicTerm baseUri = module.asSym().concat(name.get(0).asSym());
	Term genericArguments = extractGenericArguments(name);
	Function typeChecker = new GenericTypeChecker(
		baseUri,
		genericArguments,
		typeDefinition,
		evaluator,
		this
	);

	logRegistration("Registered generic type: ", baseUri);
	addFunction(baseUri, typeChecker);
}

private Term extractGenericArguments(Term name) {
	LockableList arguments = new LockableList();

	for (int i = 1; i < name.size(); i++) {
		arguments.add(name.get(i));
	}

	return arguments.size() == 1
		? arguments.get(0)
		: Term.tuple(arguments);
}

private void logRegistration(String message, Term typeUri) {
	if (verbose) {
		Logger.msg("FunReg", message + typeUri);
	}
}