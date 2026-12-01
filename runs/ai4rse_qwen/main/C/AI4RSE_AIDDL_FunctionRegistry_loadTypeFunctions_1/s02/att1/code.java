public void loadTypeFunctions(Container C) {
    Evaluator eval = (Evaluator) this.getFunction(Uri.EVAL);
    
    for (int j = C.getModuleNames().size() - 1; j >= 0; j--) {
        Term module = C.getModuleNames().get(j);
        logModuleStart(module);
        
        Collection<Entry> typeEntries = C.getMatchingEntries(module, Term.sym("#type"), Term.anonymousVar());
        processTypeEntries(typeEntries, module, eval);
        
        logModuleEnd();
    }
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

private void processTypeEntries(Collection<Entry> entries, Term module, Evaluator eval) {
    for (Entry entry : entries) {
        Term name = entry.getName();
        
        if (name instanceof SymbolicTerm) {
            processSymbolicType(entry, module, eval);
        } else if (name instanceof TupleTerm) {
            processTupleType(entry, module, eval);
        } else {
            throw new IllegalArgumentException("#type entry name not symbolic or tuple: " + name);
        }
    }
}

private void processSymbolicType(Entry entry, Term module, Evaluator eval) {
    Term name = entry.getName();
    Term typeUri = module.asSym().concat(name.asSym());
    
    Term typeDef = evaluateTypeDef(eval, entry.getValue());
    Function typeFun = new TypeChecker(typeDef, eval);
    
    if (verbose) {
        Logger.msg("FunReg", "Registered type: " + typeUri);
    }
    this.addFunction(typeUri, typeFun);
}

private void processTupleType(Entry entry, Term module, Evaluator eval) {
    Term name = entry.getName();
    SymbolicTerm baseUri = module.asSym().concat(name.get(0).asSym());
    
    Term typeDef = evaluateTypeDef(eval, entry.getValue());
    LockableList genArgsList = buildGenericArgsList(name);
    Term genArgs = genArgsList.size() == 1 ? genArgsList.get(0) : Term.tuple(genArgsList);
    
    Function genericTypeChecker = new GenericTypeChecker(baseUri, genArgs, typeDef, eval, this);
    
    if (verbose) {
        Logger.msg("FunReg", "Registered generic type: " + baseUri);
    }
    this.addFunction(baseUri, genericTypeChecker);
}

private Term evaluateTypeDef(Evaluator eval, Term value) {
    eval.setEvalAllReferences(true);
    Term typeDef = eval.apply(value);
    eval.setEvalAllReferences(false);
    return typeDef;
}

private LockableList buildGenericArgsList(Term name) {
    LockableList genArgsList = new LockableList();
    for (int i = 1; i < name.size(); i++) {
        genArgsList.add(name.get(i));
    }
    return genArgsList;
}