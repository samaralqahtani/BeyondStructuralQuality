public void loadTypeFunctions(Container C) {
    Evaluator eval = (Evaluator) this.getFunction(Uri.EVAL);
    
    List<Term> moduleNames = C.getModuleNames();
    for (int j = moduleNames.size() - 1; j >= 0; j--) {
        Term moduleName = moduleNames.get(j);
        processModuleTypes(eval, C, moduleName);
    }
}

private void processModuleTypes(Evaluator eval, Container container, Term moduleName) {
    if (verbose) {
        Logger.msg("FunReg", "Looking for types in module: " + moduleName);
        Logger.incDepth();
    }

    Collection<Entry> typeEntries = container.getMatchingEntries(moduleName, Term.sym("#type"), Term.anonymousVar());
    for (Entry entry : typeEntries) {
        processTypeEntry(eval, moduleName, entry);
    }
    
    if (verbose) Logger.decDepth();
}

private void processTypeEntry(Evaluator eval, Term moduleName, Entry entry) {
    Term name = entry.getName();
    if (name instanceof SymbolicTerm) {
        registerSymbolicType(eval, moduleName, entry, name.asSym());
    } else if (name instanceof TupleTerm) {
        registerTupleType(eval, moduleName, entry, name.asTuple());
    } else {
        throw new IllegalArgumentException("#type entry name not symbolic or tuple: " + name);
    }
}

private void registerSymbolicType(Evaluator eval, Term moduleName, Entry entry, SymbolicTerm name) {
    Term typeUri = moduleName.asSym().concat(name);
    Term typeDef = evaluateTypeDef(eval, entry.getValue());
    Function typeFun = new TypeChecker(typeDef, eval);
    
    if (verbose) Logger.msg("FunReg", "Registered type: " + typeUri);
    this.addFunction(typeUri, typeFun);
}

private void registerTupleType(Evaluator eval, Term moduleName, Entry entry, TupleTerm name) {
    SymbolicTerm baseUri = moduleName.asSym().concat(name.get(0).asSym());
    Term typeDef = evaluateTypeDef(eval, entry.getValue());
    Term genArgs = createGenericArguments(name);
    
    Function genericTypeChecker = new GenericTypeChecker(baseUri, genArgs, typeDef, eval, this);
    
    if (verbose) Logger.msg("FunReg", "Registered generic type: " + baseUri);
    this.addFunction(baseUri, genericTypeChecker);
}

private Term evaluateTypeDef(Evaluator eval, Term value) {
    eval.setEvalAllReferences(true);
    Term result = eval.apply(value);
    eval.setEvalAllReferences(false);
    return result;
}

private Term createGenericArguments(TupleTerm name) {
    LockableList genArgsList = new LockableList();
    for (int i = 1; i < name.size(); i++) {
        genArgsList.add(name.get(i));
    }
    return genArgsList.size() == 1 ? genArgsList.get(0) : Term.tuple(genArgsList);
}