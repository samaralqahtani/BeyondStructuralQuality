public void loadTypeFunctions(Container container) {
    Evaluator evaluator = (Evaluator) getFunction(Uri.EVAL);
    List<Term> modules = container.getModuleNames();

    for (int i = modules.size() - 1; i >= 0; i--) {
        loadModuleTypeFunctions(container, modules.get(i), evaluator);
    }
}

private void loadModuleTypeFunctions(
        Container container,
        Term module,
        Evaluator evaluator) {
    beginTypeLoading(module);
    try {
        Collection<Entry> entries = container.getMatchingEntries(
                module,
                Term.sym("#type"),
                Term.anonymousVar());

        for (Entry entry : entries) {
            registerTypeFunction(module.asSym(), entry, evaluator);
        }
    } finally {
        endTypeLoading();
    }
}

private void registerTypeFunction(
        SymbolicTerm module,
        Entry entry,
        Evaluator evaluator) {
    Term name = entry.getName();
    Term typeDefinition = evaluateTypeDefinition(entry, evaluator);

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

private Term evaluateTypeDefinition(Entry entry, Evaluator evaluator) {
    evaluator.setEvalAllReferences(true);
    try {
        return evaluator.apply(entry.getValue());
    } finally {
        evaluator.setEvalAllReferences(false);
    }
}

private void registerSimpleType(
        SymbolicTerm module,
        SymbolicTerm name,
        Term typeDefinition,
        Evaluator evaluator) {
    SymbolicTerm typeUri = module.concat(name);
    addFunction(typeUri, new TypeChecker(typeDefinition, evaluator));
    logTypeRegistration("Registered type: ", typeUri);
}

private void registerGenericType(
        SymbolicTerm module,
        Term name,
        Term typeDefinition,
        Evaluator evaluator) {
    SymbolicTerm typeUri = module.concat(name.get(0).asSym());
    Term genericArguments = getGenericArguments(name);

    Function checker = new GenericTypeChecker(
            typeUri,
            genericArguments,
            typeDefinition,
            evaluator,
            this);

    addFunction(typeUri, checker);
    logTypeRegistration("Registered generic type: ", typeUri);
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

private void beginTypeLoading(Term module) {
    if (verbose) {
        Logger.msg("FunReg", "Looking for types in module: " + module);
        Logger.incDepth();
    }
}

private void endTypeLoading() {
    if (verbose) {
        Logger.decDepth();
    }
}

private void logTypeRegistration(String message, Term typeUri) {
    if (verbose) {
        Logger.msg("FunReg", message + typeUri);
    }
}