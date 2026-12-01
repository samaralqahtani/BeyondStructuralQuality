public void loadTypeFunctions(Container container) {
    Evaluator evaluator = (Evaluator) this.getFunction(Uri.EVAL);

    for (Term module : reverse(container.getModuleNames())) {
        logVerbose(() -> Logger.msg("FunReg", "Looking for types in module: " + module), true);

        container.getMatchingEntries(module, Term.sym("#type"), Term.anonymousVar())
                 .forEach(entry -> processTypeEntry(entry, module, evaluator));

        logVerbose(Logger::decDepth, false);
    }
}

private void processTypeEntry(Entry entry, Term module, Evaluator evaluator) {
    Term name = entry.getName();

    if (name instanceof SymbolicTerm) {
        registerType(entry, module, evaluator, false);
    } else if (name instanceof TupleTerm) {
        registerGenericType(entry, module, evaluator);
    } else {
        throw new IllegalArgumentException("#type entry name not symbolic or tuple: " + name);
    }
}

private void registerType(Entry entry, Term module, Evaluator evaluator, boolean isGeneric) {
    SymbolicTerm typeUri = module.asSym().concat(entry.getName().asSym());
    Term typeDefinition = evaluateTypeDefinition(entry, evaluator);

    Function typeFunction = new TypeChecker(typeDefinition, evaluator);

    logVerbose(() -> Logger.msg("FunReg", "Registered type: " + typeUri), false);
    this.addFunction(typeUri, typeFunction);
}

private void registerGenericType(Entry entry, Term module, Evaluator evaluator) {
    TupleTerm name = (TupleTerm) entry.getName();
    SymbolicTerm baseUri = module.asSym().concat(name.get(0).asSym());
    Term typeDefinition = evaluateTypeDefinition(entry, evaluator);

    Term genericArguments = extractGenericArguments(name);
    Function genericTypeChecker = new GenericTypeChecker(baseUri, genericArguments, typeDefinition, evaluator, this);

    logVerbose(() -> Logger.msg("FunReg", "Registered generic type: " + baseUri), false);
    this.addFunction(baseUri, genericTypeChecker);
}

private Term evaluateTypeDefinition(Entry entry, Evaluator evaluator) {
    evaluator.setEvalAllReferences(true);
    Term typeDefinition = evaluator.apply(entry.getValue());
    evaluator.setEvalAllReferences(false);
    return typeDefinition;
}

private Term extractGenericArguments(TupleTerm name) {
    List<Term> genericArgumentsList = new ArrayList<>();
    for (int i = 1; i < name.size(); i++) {
        genericArgumentsList.add(name.get(i));
    }
    return genericArgumentsList.size() == 1 ? genericArgumentsList.get(0) : Term.tuple(genericArgumentsList);
}

private List<Term> reverse(List<Term> list) {
    List<Term> reversed = new ArrayList<>(list);
    Collections.reverse(reversed);
    return reversed;
}

private void logVerbose(Runnable logAction, boolean increaseDepth) {
    if (verbose) {
        logAction.run();
        if (increaseDepth) {
            Logger.incDepth();
        }
    }
}