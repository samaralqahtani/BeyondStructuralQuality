public void loadTypeFunctions(Container container) {
    Evaluator evaluator = (Evaluator) this.getFunction(Uri.EVAL);

    List<Term> moduleNames = container.getModuleNames();
    Collections.reverse(moduleNames);

    for (Term module : moduleNames) {
        processModuleForTypes(module, container, evaluator);
    }
}

private void processModuleForTypes(Term module, Container container, Evaluator evaluator) {
    logVerbose("Looking for types in module: " + module, true);

    Collection<Entry> typeEntries = container.getMatchingEntries(module, Term.sym("#type"), Term.anonymousVar());
    for (Entry entry : typeEntries) {
        processTypeEntry(entry, module, evaluator);
    }

    logVerbose(null, false);
}

private void processTypeEntry(Entry entry, Term module, Evaluator evaluator) {
    Term name = entry.getName();

    if (name instanceof SymbolicTerm) {
        registerType(module, (SymbolicTerm) name, entry.getValue(), evaluator);
    } else if (name instanceof TupleTerm) {
        registerGenericType(module, (TupleTerm) name, entry.getValue(), evaluator);
    } else {
        throw new IllegalArgumentException("#type entry name must be symbolic or tuple: " + name);
    }
}

private void registerType(Term module, SymbolicTerm name, Term value, Evaluator evaluator) {
    SymbolicTerm typeUri = module.asSym().concat(name);
    Term typeDefinition = evaluateTerm(value, evaluator);
    Function typeFunction = new TypeChecker(typeDefinition, evaluator);

    logVerbose("Registered type: " + typeUri, false);
    this.addFunction(typeUri, typeFunction);
}

private void registerGenericType(Term module, TupleTerm name, Term value, Evaluator evaluator) {
    SymbolicTerm baseUri = module.asSym().concat(name.get(0).asSym());
    Term typeDefinition = evaluateTerm(value, evaluator);
    Term genericArguments = extractGenericArguments(name);

    Function genericTypeChecker = new GenericTypeChecker(baseUri, genericArguments, typeDefinition, evaluator, this);

    logVerbose("Registered generic type: " + baseUri, false);
    this.addFunction(baseUri, genericTypeChecker);
}

private Term evaluateTerm(Term value, Evaluator evaluator) {
    evaluator.setEvalAllReferences(true);
    try {
        return evaluator.apply(value);
    } finally {
        evaluator.setEvalAllReferences(false);
    }
}

private Term extractGenericArguments(TupleTerm name) {
    if (name.size() <= 1) {
        throw new IllegalArgumentException("TupleTerm must have at least one generic argument: " + name);
    }

    List<Term> genericArguments = new ArrayList<>();
    for (int i = 1; i < name.size(); i++) {
        genericArguments.add(name.get(i));
    }
    return genericArguments.size() == 1 ? genericArguments.get(0) : Term.tuple(genericArguments);
}

private void logVerbose(String message, boolean increaseDepth) {
    if (!verbose) return;

    if (message != null) {
        Logger.msg("FunReg", message);
    }
    if (increaseDepth) {
        Logger.incDepth();
    } else {
        Logger.decDepth();
    }
}