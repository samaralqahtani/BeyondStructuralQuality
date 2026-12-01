public void loadTypeFunctions(Container container) {
	Evaluator evaluator = (Evaluator) getFunction(Uri.EVAL);
	List<Term> moduleNames = container.getModuleNames();

	for (int i = moduleNames.size() - 1; i >= 0; i--) {
		loadTypeFunctions(container, moduleNames.get(i), evaluator);
	}
}

private void loadTypeFunctions(Container container, Term module, Evaluator evaluator) {
	logTypeScanStarted(module);

	try {
		Collection<Entry> entries = container.getMatchingEntries(
				module, Term.sym("#type"), Term.anonymousVar());

		for (Entry entry : entries) {
			registerTypeFunction(module.asSym(), entry, evaluator);
		}
	} finally {
		if (verbose) {
			Logger.decDepth();
		}
	}
}

private void registerTypeFunction(
		SymbolicTerm module,
		Entry entry,
		Evaluator evaluator) {

	Term name = entry.getName();
	Term typeDefinition = evaluateAllReferences(entry.getValue(), evaluator);

	if (name instanceof SymbolicTerm) {
		registerType(module.concat(name.asSym()), typeDefinition, evaluator);
		return;
	}

	if (name instanceof TupleTerm) {
		registerGenericType(module, name, typeDefinition, evaluator);
		return;
	}

	throw new IllegalArgumentException(
			"#type entry name not symbolic or tuple: " + name);
}

private Term evaluateAllReferences(Term value, Evaluator evaluator) {
	evaluator.setEvalAllReferences(true);
	try {
		return evaluator.apply(value);
	} finally {
		evaluator.setEvalAllReferences(false);
	}
}

private void registerType(
		SymbolicTerm typeUri,
		Term typeDefinition,
		Evaluator evaluator) {

	addFunction(typeUri, new TypeChecker(typeDefinition, evaluator));
	logTypeRegistered("Registered type: ", typeUri);
}

private void registerGenericType(
		SymbolicTerm module,
		Term name,
		Term typeDefinition,
		Evaluator evaluator) {

	SymbolicTerm baseUri = module.concat(name.get(0).asSym());
	Term genericArguments = getGenericArguments(name);

	Function checker = new GenericTypeChecker(
			baseUri, genericArguments, typeDefinition, evaluator, this);

	addFunction(baseUri, checker);
	logTypeRegistered("Registered generic type: ", baseUri);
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

private void logTypeRegistered(String message, Term typeUri) {
	if (verbose) {
		Logger.msg("FunReg", message + typeUri);
	}
}