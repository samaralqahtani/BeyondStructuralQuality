public void loadTypeFunctions(Container container) {
	Evaluator evaluator = (Evaluator) getFunction(Uri.EVAL);
	List<Term> moduleNames = container.getModuleNames();

	for (int i = moduleNames.size() - 1; i >= 0; i--) {
		loadTypeFunctionsFromModule(container, moduleNames.get(i), evaluator);
	}
}

private void loadTypeFunctionsFromModule(
		Container container,
		Term module,
		Evaluator evaluator) {

	beginTypeModuleLogging(module);
	try {
		Collection<Entry> entries = container.getMatchingEntries(
				module,
				Term.sym("#type"),
				Term.anonymousVar());

		for (Entry entry : entries) {
			registerTypeFunction(module, entry, evaluator);
		}
	} finally {
		endTypeModuleLogging();
	}
}

private void registerTypeFunction(Term module, Entry entry, Evaluator evaluator) {
	Term name = entry.getName();

	if (!(name instanceof SymbolicTerm) && !(name instanceof TupleTerm)) {
		throw new IllegalArgumentException(
				"#type entry name not symbolic or tuple: " + name);
	}

	Term typeDefinition = evaluateTypeDefinition(entry.getValue(), evaluator);

	if (name instanceof SymbolicTerm) {
		registerSimpleType(module, name, typeDefinition, evaluator);
		return;
	}

	registerGenericType(module, name, typeDefinition, evaluator);
}

private Term evaluateTypeDefinition(Term definition, Evaluator evaluator) {
	evaluator.setEvalAllReferences(true);
	try {
		return evaluator.apply(definition);
	} finally {
		evaluator.setEvalAllReferences(false);
	}
}

private void registerSimpleType(
		Term module,
		Term name,
		Term typeDefinition,
		Evaluator evaluator) {

	Term typeUri = module.asSym().concat(name.asSym());
	addFunction(typeUri, new TypeChecker(typeDefinition, evaluator));
	logRegisteredType("Registered type: ", typeUri);
}

private void registerGenericType(
		Term module,
		Term name,
		Term typeDefinition,
		Evaluator evaluator) {

	SymbolicTerm baseUri = module.asSym().concat(name.get(0).asSym());
	Term genericArguments = getGenericArguments(name);

	Function typeChecker = new GenericTypeChecker(
			baseUri,
			genericArguments,
			typeDefinition,
			evaluator,
			this);

	addFunction(baseUri, typeChecker);
	logRegisteredType("Registered generic type: ", baseUri);
}

private Term getGenericArguments(Term name) {
	LockableList arguments = new LockableList();

	for (int i = 1; i < name.size(); i++) {
		arguments.add(name.get(i));
	}

	return arguments.size() == 1
			? arguments.get(0)
			: Term.tuple(arguments);
}

private void beginTypeModuleLogging(Term module) {
	if (verbose) {
		Logger.msg("FunReg", "Looking for types in module: " + module);
		Logger.incDepth();
	}
}

private void endTypeModuleLogging() {
	if (verbose) {
		Logger.decDepth();
	}
}

private void logRegisteredType(String message, Term typeUri) {
	if (verbose) {
		Logger.msg("FunReg", message + typeUri);
	}
}