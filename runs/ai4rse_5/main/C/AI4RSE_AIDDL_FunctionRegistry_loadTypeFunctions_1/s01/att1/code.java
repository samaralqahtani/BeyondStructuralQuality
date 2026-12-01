public void loadTypeFunctions(Container container) {
    Evaluator evaluator = (Evaluator) getFunction(Uri.EVAL);

    for (int i = container.getModuleNames().size() - 1; i >= 0; i--) {
        Term module = container.getModuleNames().get(i);
        loadModuleTypeFunctions(container, module, evaluator);
    }
}

private void loadModuleTypeFunctions(
        Container container,
        Term module,
        Evaluator evaluator) {
    beginTypeModule(module);
    try {
        Collection<Entry> entries = container.getMatchingEntries(
                module,
                Term.sym("#type"),
                Term.anonymousVar());

        for (Entry entry : entries) {
            registerTypeFunction(module.asSym(), entry, evaluator);
        }
    } finally {
        endTypeModule();
    }
}

private void registerTypeFunction(
        SymbolicTerm module,
        Entry entry,
        Evaluator evaluator) {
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
    SymbolicTerm baseUri = module.concat(name.get(0).asSym());
    Term genericArguments = getGenericArguments(name);

    Function checker = new GenericTypeChecker(
            baseUri,
            genericArguments,
            typeDefinition,
            evaluator,
            this);

    addFunction(baseUri, checker);
    logTypeRegistration("Registered generic type: ", baseUri);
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

private void beginTypeModule(Term module) {
    if (verbose) {
        Logger.msg("FunReg", "Looking for types in module: " + module);
        Logger.incDepth();
    }
}

private void endTypeModule() {
    if (verbose) {
        Logger.decDepth();
    }
}

private void logTypeRegistration(String message, Term typeUri) {
    if (verbose) {
        Logger.msg("FunReg", message + typeUri);
    }
}