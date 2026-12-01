public void loadTypeFunctions(Container container) {
    Evaluator evaluator = (Evaluator) this.getFunction(Uri.EVAL);

    for (int i = container.getModuleNames().size() - 1; i >= 0; i--) {
        Term moduleName = container.getModuleNames().get(i);
        logVerbose("Looking for types in module: " + moduleName, true);

        Collection<Entry> typeEntries = container.getMatchingEntries(moduleName, Term.sym("#type"), Term.anonymousVar());
        for (Entry entry : typeEntries) {
            processTypeEntry(entry, moduleName, evaluator);
        }

        logVerbose(null, false);
    }
}

private void processTypeEntry(Entry entry, Term moduleName, Evaluator evaluator) {
    Term entryName = entry.getName();

    if (entryName instanceof SymbolicTerm) {
        registerType(entryName, moduleName, entry.getValue(), evaluator);
    } else if (entryName instanceof TupleTerm) {
        registerGenericType(entryName, moduleName, entry.getValue(), evaluator);
    } else {
        throw new IllegalArgumentException("#type entry name not symbolic or tuple: " + entryName);
    }
}

private void registerType(Term name, Term moduleName, Term value, Evaluator evaluator) {
    SymbolicTerm typeUri = moduleName.asSym().concat(name.asSym());
    Term typeDefinition = evaluateTerm(value, evaluator);

    Function typeChecker = new TypeChecker(typeDefinition, evaluator);
    logVerbose("Registered type: " + typeUri, false);
    this.addFunction(typeUri, typeChecker);
}

private void registerGenericType(Term name, Term moduleName, Term value, Evaluator evaluator) {
    SymbolicTerm baseUri = moduleName.asSym().concat(name.get(0).asSym());
    Term typeDefinition = evaluateTerm(value, evaluator);

    Term genericArguments = extractGenericArguments(name);
    Function genericTypeChecker = new GenericTypeChecker(baseUri, genericArguments, typeDefinition, evaluator, this);

    logVerbose("Registered generic type: " + baseUri, false);
    this.addFunction(baseUri, genericTypeChecker);
}

private Term evaluateTerm(Term value, Evaluator evaluator) {
    evaluator.setEvalAllReferences(true);
    Term evaluatedTerm = evaluator.apply(value);
    evaluator.setEvalAllReferences(false);
    return evaluatedTerm;
}

private Term extractGenericArguments(Term name) {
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