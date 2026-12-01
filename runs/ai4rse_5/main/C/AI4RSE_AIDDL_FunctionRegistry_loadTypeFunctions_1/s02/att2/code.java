public void loadTypeFunctions(Container container) {
	final Evaluator evaluator = (Evaluator) getFunction(Uri.EVAL);
	List<Term> modules = new ArrayList<Term>(container.getModuleNames());
	Collections.reverse(modules);

	modules.forEach(module -> loadModuleTypes(container, module, evaluator));
}

private void loadModuleTypes(
		Container container,
		Term module,
		Evaluator evaluator) {

	boolean loggingEnabled = beginTypeModuleLogging(module);
	try {
		container.getMatchingEntries(
				module,
				Term.sym("#type"),
				Term.anonymousVar())
				.forEach(entry -> registerType(module, entry, evaluator));
	} finally {
		endTypeModuleLogging(loggingEnabled);
	}
}

private void registerType(Term module, Entry entry, Evaluator evaluator) {
	Term name = entry.getName();
	validateTypeName(name);

	Term definition = evaluateTypeDefinition(entry.getValue(), evaluator);
	if (name instanceof SymbolicTerm) {
		registerSimpleType(module.asSym(), name.asSym(), definition, evaluator);
	} else {
		registerGenericType(module.asSym(), name, definition, evaluator);
	}
}

private void validateTypeName(Term name) {
	if (!(name instanceof SymbolicTerm) && !(name instanceof TupleTerm)) {
		throw new IllegalArgumentException(
				"#type entry name not symbolic or tuple: " + name);
	}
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
		SymbolicTerm module,
		SymbolicTerm name,
		Term definition,
		Evaluator evaluator) {

	SymbolicTerm uri = module.concat(name);
	addFunction(uri, new TypeChecker(definition, evaluator));
	logTypeRegistration("Registered type: ", uri);
}

private void registerGenericType(
		SymbolicTerm module,
		Term name,
		Term definition,
		Evaluator evaluator) {

	SymbolicTerm uri = module.concat(name.get(0).asSym());
	Term arguments = createGenericArguments(name);

	addFunction(
			uri,
			new GenericTypeChecker(
					uri,
					arguments,
					definition,
					evaluator,
					this));

	logTypeRegistration("Registered generic type: ", uri);
}

private Term createGenericArguments(Term name) {
	LockableList arguments = new LockableList();
	for (int index = 1; index < name.size(); index++) {
		arguments.add(name.get(index));
	}

	if (arguments.size() == 1) {
		return arguments.get(0);
	}
	return Term.tuple(arguments);
}

private boolean beginTypeModuleLogging(Term module) {
	if (!verbose) {
		return false;
	}

	Logger.msg("FunReg", "Looking for types in module: " + module);
	Logger.incDepth();
	return true;
}

private void endTypeModuleLogging(boolean loggingEnabled) {
	if (loggingEnabled) {
		Logger.decDepth();
	}
}

private void logTypeRegistration(String message, Term uri) {
	if (verbose) {
		Logger.msg("FunReg", message + uri);
	}
}