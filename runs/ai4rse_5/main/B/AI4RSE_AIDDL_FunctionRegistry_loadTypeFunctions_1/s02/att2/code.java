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
			SymbolicTerm moduleUri = module.asSym();
			Collection<Entry> entries = container.getMatchingEntries(
					module, Term.sym("#type"), Term.anonymousVar());

			entries.forEach(entry -> {
				Term name = entry.getName();
				Term definition = evaluateTypeDefinition(entry.getValue(), evaluator);
				SymbolicTerm typeUri;
				Function typeFunction;
				String typeDescription;

				if (name instanceof SymbolicTerm) {
					typeUri = moduleUri.concat(name.asSym());
					typeFunction = new TypeChecker(definition, evaluator);
					typeDescription = "Registered type: ";
				} else if (name instanceof TupleTerm) {
					typeUri = moduleUri.concat(name.get(0).asSym());
					typeFunction = new GenericTypeChecker(
							typeUri,
							getGenericArguments(name),
							definition,
							evaluator,
							this);
					typeDescription = "Registered generic type: ";
				} else {
					throw new IllegalArgumentException(
							"#type entry name not symbolic or tuple: " + name);
				}

				addFunction(typeUri, typeFunction);
				if (verbose) {
					Logger.msg("FunReg", typeDescription + typeUri);
				}
			});
		} finally {
			if (verbose) {
				Logger.decDepth();
			}
		}
	});
}

private Term evaluateTypeDefinition(Term definition, Evaluator evaluator) {
	evaluator.setEvalAllReferences(true);
	try {
		return evaluator.apply(definition);
	} finally {
		evaluator.setEvalAllReferences(false);
	}
}

private Term getGenericArguments(Term name) {
	LockableList arguments = new LockableList();
	java.util.stream.IntStream.range(1, name.size())
			.forEach(index -> arguments.add(name.get(index)));

	return arguments.size() == 1
			? arguments.get(0)
			: Term.tuple(arguments);
}