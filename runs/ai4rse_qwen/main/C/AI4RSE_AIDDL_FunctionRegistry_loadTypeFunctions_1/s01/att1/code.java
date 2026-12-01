public void loadTypeFunctions(Container C) {
    Evaluator eval = (Evaluator) this.getFunction(Uri.EVAL);
    
    for (int j = C.getModuleNames().size() - 1; j >= 0; j--) {
        Term m = C.getModuleNames().get(j);
        logModuleProcessing(m);
        
        Collection<Entry> all = C.getMatchingEntries(m, Term.sym("#type"), Term.anonymousVar());
        processTypeEntries(all, m, eval);
        
        if (verbose) Logger.decDepth();
    }
}

private void logModuleProcessing(Term moduleName) {
    if (verbose) {
        Logger.msg("FunReg", "Looking for types in module: " + moduleName);
        Logger.incDepth();
    }
}

private void processTypeEntries(Collection<Entry> entries, Term module, Evaluator eval) {
    for (Entry e : entries) {
        Term name = e.getName();
        if (name instanceof SymbolicTerm) {
            processSymbolicType(name, e.getValue(), module, eval);
        } else if (name instanceof TupleTerm) {
            processTupleType(name, e.getValue(), module, eval);
        } else {
            throw new IllegalArgumentException("#type entry name not symbolic or tuple: " + name);
        }
    }
}

private void processSymbolicType(Term name, Term value, Term module, Evaluator eval) {
    Term typeUri = module.asSym().concat(name.asSym());
    
    eval.setEvalAllReferences(true);
    Term typeDef = eval.apply(value);
    eval.setEvalAllReferences(false);
    
    Function typeFun = new TypeChecker(typeDef, eval);
    if (verbose) Logger.msg("FunReg", "Registered type: " + typeUri);
    this.addFunction(typeUri, typeFun);
}

private void processTupleType(Term name, Term value, Term module, Evaluator eval) {
    SymbolicTerm baseUri = module.asSym().concat(name.get(0).asSym());
    
    eval.setEvalAllReferences(true);
    Term typeDef = eval.apply(value);
    eval.setEvalAllReferences(false);
    
    Term genArgs = buildGenericArguments(name);
    
    Function genericTypeChecker = new GenericTypeChecker(baseUri, genArgs, typeDef, eval, this);
    if (verbose) Logger.msg("FunReg", "Registered generic type: " + baseUri);
    this.addFunction(baseUri, genericTypeChecker);
}

private Term buildGenericArguments(Term name) {
    LockableList genArgsList = new LockableList();
    for (int i = 1; i < name.size(); i++) {
        genArgsList.add(name.get(i));
    }
    return genArgsList.size() == 1 ? genArgsList.get(0) : Term.tuple(genArgsList);
}