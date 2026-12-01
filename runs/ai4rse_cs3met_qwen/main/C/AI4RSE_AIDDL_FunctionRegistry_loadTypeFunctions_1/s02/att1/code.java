public void loadTypeFunctions(Container C) {
    Evaluator eval = (Evaluator) this.getFunction(Uri.EVAL);
    
    List<Term> moduleNames = C.getModuleNames();
    for (int j = moduleNames.size() - 1; j >= 0; j--) {
        processModuleTypes(C, moduleNames.get(j), eval);
    }
}

private void processModuleTypes(Container container, Term moduleName, Evaluator eval) {
    if (verbose) {
        Logger.msg("FunReg", "Looking for types in module: " + moduleName);
        Logger.incDepth();
    }
    
    try {
        Collection<Entry> entries = container.getMatchingEntries(moduleName, Term.sym("#type"), Term.anonymousVar());
        for (Entry entry : entries) {
            processTypeEntry(container, moduleName, entry, eval);
        }
    } finally {
        if (verbose) {
            Logger.decDepth();
        }
    }
}

private void processTypeEntry(Container container, Term moduleName, Entry entry, Evaluator eval) {
    Term name = entry.getName();
    
    if (name instanceof SymbolicTerm) {
        processSymbolicType(container, moduleName, entry, name.asSym(), eval);
    } else if (name instanceof TupleTerm) {
        processTupleType(container, moduleName, entry, name.asTuple(), eval);
    } else {
        throw new IllegalArgumentException("#type entry name not symbolic or tuple: " + name);
    }
}

private void processSymbolicType(Container container, Term moduleName, Entry entry, SymbolicTerm name, Evaluator eval) {
    SymbolicTerm typeUri = moduleName.asSym().concat(name);
    
    eval.setEvalAllReferences(true);
    try {
        Term typeDef = eval.apply(entry.getValue());
        Function typeFun = new TypeChecker(typeDef, eval);
        if (verbose) {
            Logger.msg("FunReg", "Registered type: " + typeUri);
        }
        this.addFunction(typeUri, typeFun);
    } finally {
        eval.setEvalAllReferences(false);
    }
}

private void processTupleType(Container container, Term moduleName, Entry entry, TupleTerm name, Evaluator eval) {
    SymbolicTerm baseUri = moduleName.asSym().concat(name.get(0).asSym());
    
    eval.setEvalAllReferences(true);
    try {
        Term typeDef = eval.apply(entry.getValue());
        LockableList genArgsList = buildGenericArgumentsList(name);
        Term genArgs = genArgsList.size() == 1 ? genArgsList.get(0) : Term.tuple(genArgsList);

        Function genericTypeChecker = new GenericTypeChecker(baseUri, genArgs, typeDef, eval, this);
        if (verbose) {
            Logger.msg("FunReg", "Registered generic type: " + baseUri);
        }
        this.addFunction(baseUri, genericTypeChecker);
    } finally {
        eval.setEvalAllReferences(false);
    }
}

private LockableList buildGenericArgumentsList(TupleTerm name) {
    LockableList genArgsList = new LockableList();
    for (int i = 1; i < name.size(); i++) {
        genArgsList.add(name.get(i));
    }
    return genArgsList;
}