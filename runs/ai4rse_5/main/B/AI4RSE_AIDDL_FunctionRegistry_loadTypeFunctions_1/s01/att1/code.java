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

	logTypeScanStarted(module);
	try {
		Collection<Entry> entries = container.getMatchingEntries(
				module,
				Term.sym("#type"),
				Term.anonymousVar());

		for (Entry entry : entries) {
			registerTypeFunction(module, entry, evaluator);
		}
	} finally {
		logTypeScanFinished();
	}
}

private void registerTypeFunction(Term module, Entry entry, Evaluator evaluator) {
	Term name = entry.getName();
	Term typeDefinition = evaluateTypeDefinition(entry.getValue(), evaluator);

	if (name instanceof SymbolicTerm) {
		registerSimpleType(module, name.asSym(), typeDefinition, evaluator);
		return;
	}

	if (name instanceof TupleTerm) {
		registerGenericType(module, name, typeDefinition, evaluator);
		return;
	}

	throw new IllegalArgumentException(
			"#type entry name not symbolic or tuple: " + name);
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
		SymbolicTerm name,
		Term typeDefinition,
		Evaluator evaluator) {

	SymbolicTerm typeUri = module.asSym().concat(name);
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

private void logTypeScanStarted(Term module) {
	if (verbose) {
		Logger.msg("FunReg", "Looking for types in module: " + module);
		Logger.incDepth();
	}
}

private void logTypeScanFinished() {
	if (verbose) {
		Logger.decDepth();
	}
}

private void logRegisteredType(String message, Term typeUri) {
	if (verbose) {
		Logger.msg("FunReg", message + typeUri);
	}
}