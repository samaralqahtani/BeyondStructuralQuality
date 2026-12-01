public void loadTypeFunctions(Container C) {
    Evaluator eval = (Evaluator) this.getFunction(Uri.EVAL);
    
    List<Term> moduleNames = C.getModuleNames();
    for (int j = moduleNames.size() - 1; j >= 0; j--) {
        Term module = moduleNames.get(j);
        logModuleStart(module);

        processModuleTypes(C, module, eval);
        
        logModuleEnd();
    }
}

private void processModuleTypes(Container container, Term module, Evaluator eval) {
    Collection<Entry> entries = container.getMatchingEntries(module, Term.sym("#type"), Term.anonymousVar());
    
    for (Entry entry : entries) {
        processTypeEntry(module, eval, entry);
    }
}

private void processTypeEntry(Term module, Evaluator eval, Entry entry) {
    Term name = entry.getName();
    
    if (name instanceof SymbolicTerm) {
        registerSymbolicType(module, eval, entry, name.asSym());
    } else if (name instanceof TupleTerm) {
        registerTupleType(module, eval, entry, name.asTuple());
    } else {
        throw new IllegalArgumentException("#type entry name not symbolic or tuple: " + name);
    }
}

private void registerSymbolicType(Term module, Evaluator eval, Entry entry, SymbolicTerm name) {
    Term typeUri = module.asSym().concat(name);
    Term typeDef = evaluateAndGetResult(eval, entry.getValue());
    
    Function typeFun = new TypeChecker(typeDef, eval);
    logAndRegisterFunction("Registered type: " + typeUri, typeUri, typeFun);
}

private void registerTupleType(Term module, Evaluator eval, Entry entry, TupleTerm name) {
    SymbolicTerm baseUri = module.asSym().concat(name.get(0).asSym());
    Term typeDef = evaluateAndGetResult(eval, entry.getValue());
    Term genArgs = buildGenericArguments(name);
    
    Function genericTypeChecker = new GenericTypeChecker(baseUri, genArgs, typeDef, eval, this);
    logAndRegisterFunction("Registered generic type: " + baseUri, baseUri, genericTypeChecker);
}

private Term evaluateAndGetResult(Evaluator eval, Term term) {
    eval.setEvalAllReferences(true);
    Term result = eval.apply(term);
    eval.setEvalAllReferences(false);
    return result;
}

private Term buildGenericArguments(TupleTerm name) {
    LockableList genArgsList = new LockableList();
    for (int i = 1; i < name.size(); i++) {
        genArgsList.add(name.get(i));
    }
    return genArgsList.size() == 1 ? genArgsList.get(0) : Term.tuple(genArgsList);
}

private void logAndRegisterFunction(String message, Term uri, Function function) {
    if (verbose) {
        Logger.msg("FunReg", message);
    }
    this.addFunction(uri, function);
}

private void logModuleStart(Term module) {
    if (verbose) {
        Logger.msg("FunReg", "Looking for types in module: " + module);
        Logger.incDepth();
    }
}

private void logModuleEnd() {
    if (verbose) {
        Logger.decDepth();
    }
}