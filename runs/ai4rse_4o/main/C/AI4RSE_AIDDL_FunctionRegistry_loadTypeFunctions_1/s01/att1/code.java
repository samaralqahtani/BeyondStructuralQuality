public void loadTypeFunctions(Container container) {
    Evaluator evaluator = (Evaluator) this.getFunction(Uri.EVAL);

    List<Term> moduleNames = container.getModuleNames();
    for (int i = moduleNames.size() - 1; i >= 0; i--) {
        Term module = moduleNames.get(i);
        logVerbose("Looking for types in module: " + module, true);

        Collection<Entry> typeEntries = container.getMatchingEntries(module, Term.sym("#type"), Term.anonymousVar());
        for (Entry entry : typeEntries) {
            processTypeEntry(entry, module, evaluator);
        }

        logVerbose(null, false);
    }
}

private void processTypeEntry(Entry entry, Term module, Evaluator evaluator) {
    Term name = entry.getName();

    if (name instanceof SymbolicTerm) {
        registerSymbolicType(entry, module, evaluator);
    } else if (name instanceof TupleTerm) {
        registerGenericType(entry, module, evaluator);
    } else {
        throw new IllegalArgumentException("#type entry name not symbolic or tuple: " + name);
    }
}

private void registerSymbolicType(Entry entry, Term module, Evaluator evaluator) {
    SymbolicTerm typeUri = module.asSym().concat(entry.getName().asSym());

    Term typeDefinition = evaluateTypeDefinition(entry.getValue(), evaluator);
    Function typeFunction = new TypeChecker(typeDefinition, evaluator);

    logVerbose("Registered type: " + typeUri, false);
    this.addFunction(typeUri, typeFunction);
}

private void registerGenericType(Entry entry, Term module, Evaluator evaluator) {
    TupleTerm name = (TupleTerm) entry.getName();
    SymbolicTerm baseUri = module.asSym().concat(name.get(0).asSym());

    Term typeDefinition = evaluateTypeDefinition(entry.getValue(), evaluator);
    Term genericArguments = extractGenericArguments(name);

    Function genericTypeChecker = new GenericTypeChecker(baseUri, genericArguments, typeDefinition, evaluator, this);

    logVerbose("Registered generic type: " + baseUri, false);
    this.addFunction(baseUri, genericTypeChecker);
}

private Term evaluateTypeDefinition(Term value, Evaluator evaluator) {
    evaluator.setEvalAllReferences(true);
    Term evaluatedDefinition = evaluator.apply(value);
    evaluator.setEvalAllReferences(false);
    return evaluatedDefinition;
}

private Term extractGenericArguments(TupleTerm name) {
    LockableList genericArgumentsList = new LockableList();
    for (int i = 1; i < name.size(); i++) {
        genericArgumentsList.add(name.get(i));
    }
    return genericArgumentsList.size() == 1 ? genericArgumentsList.get(0) : Term.tuple(genericArgumentsList);
}

private void logVerbose(String message, boolean increaseDepth) {
    if (verbose) {
        if (message != null) {
            Logger.msg("FunReg", message);
        }
        if (increaseDepth) {
            Logger.incDepth();
        } else {
            Logger.decDepth();
        }
    }
}