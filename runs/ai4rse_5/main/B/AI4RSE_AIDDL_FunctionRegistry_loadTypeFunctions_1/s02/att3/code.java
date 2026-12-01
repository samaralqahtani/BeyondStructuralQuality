public void loadTypeFunctions(Container container) {
	Evaluator evaluator = (Evaluator) getFunction(Uri.EVAL);

	for (int i = container.getModuleNames().size() - 1; i >= 0; i--) {
		loadTypeFunctions(
				container,
				container.getModuleNames().get(i).asSym(),
				evaluator);
	}
}

private void loadTypeFunctions(
		Container container,
		SymbolicTerm module,
		Evaluator evaluator) {
	boolean loggingEnabled = beginTypeModuleLog(module);
	try {
		for (Entry entry : container.getMatchingEntries(
				module, Term.sym("#type"), Term.anonymousVar())) {
			registerType(module, entry, evaluator);
		}
	} finally {
		endTypeModuleLog(loggingEnabled);
	}
}

private void registerType(
		SymbolicTerm module,
		Entry entry,
		Evaluator evaluator) {
	Term name = entry.getName();

	if (name instanceof SymbolicTerm) {
		registerSimpleType(module.concat(name.asSym()), entry.getValue(), evaluator);
		return;
	}
	if (name instanceof TupleTerm) {
		registerGenericType(module, name, entry.getValue(), evaluator);
		return;
	}

	throw new IllegalArgumentException(
			"#type entry name not symbolic or tuple: " + name);
}

private void registerSimpleType(
		SymbolicTerm typeUri,
		Term definition,
		Evaluator evaluator) {
	addFunction(
			typeUri,
			new TypeChecker(evaluateTypeDefinition(definition, evaluator), evaluator));
	logRegisteredType("Registered type: ", typeUri);
}

private void registerGenericType(
		SymbolicTerm module,
		Term name,
		Term definition,
		Evaluator evaluator) {
	SymbolicTerm typeUri = module.concat(name.get(0).asSym());
	addFunction(
			typeUri,
			new GenericTypeChecker(
					typeUri,
					getGenericTypeArguments(name),
					evaluateTypeDefinition(definition, evaluator),
					evaluator,
					this));
	logRegisteredType("Registered generic type: ", typeUri);
}

private Term evaluateTypeDefinition(Term definition, Evaluator evaluator) {
	evaluator.setEvalAllReferences(true);
	try {
		return evaluator.apply(definition);
	} finally {
		evaluator.setEvalAllReferences(false);
	}
}

private Term getGenericTypeArguments(Term name) {
	LockableList arguments = new LockableList();
	for (int i = 1; i < name.size(); i++) {
		arguments.add(name.get(i));
	}
	return arguments.size() == 1
			? arguments.get(0)
			: Term.tuple(arguments);
}

private boolean beginTypeModuleLog(Term module) {
	if (!verbose) {
		return false;
	}
	Logger.msg("FunReg", "Looking for types in module: " + module);
	Logger.incDepth();
	return true;
}

private void endTypeModuleLog(boolean loggingEnabled) {
	if (loggingEnabled) {
		Logger.decDepth();
	}
}

private void logRegisteredType(String message, Term typeUri) {
	if (verbose) {
		Logger.msg("FunReg", message + typeUri);
	}
}