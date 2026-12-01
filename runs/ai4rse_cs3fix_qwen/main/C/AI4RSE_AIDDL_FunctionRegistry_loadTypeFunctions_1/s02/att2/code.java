public void loadTypeFunctions(Container C) {
    Evaluator eval = (Evaluator) this.getFunction(Uri.EVAL);
    
    List<Term> moduleNames = C.getModuleNames();
    for (int j = moduleNames.size() - 1; j >= 0; j--) {
        Term module = moduleNames.get(j);
        if (verbose) {
            Logger.msg("FunReg", "Looking for types in module: " + module);
            Logger.incDepth();
        }

        processModuleTypes(C, module, eval);
        
        if (verbose) {
            Logger.decDepth();
        }
    }
}

private void processModuleTypes(Container container, Term module, Evaluator eval) {
    Collection<Entry> entries = container.getMatchingEntries(module, Term.sym("#type"), Term.anonymousVar());
    
    for (Entry entry : entries) {
        Term name = entry.getName();
        
        if (name instanceof SymbolicTerm) {
            processSymbolicType(container, module, eval, entry, name.asSym());
        } else if (name instanceof TupleTerm) {
            processTupleType(container, module, eval, entry, name.asTuple());
        } else {
            throw new IllegalArgumentException("#type entry name not symbolic or tuple: " + name);
        }
    }
}

private void processSymbolicType(Container container, Term module, Evaluator eval, Entry entry, SymbolicTerm name) {
    Term typeUri = module.asSym().concat(name);
    
    Term typeDef = evaluateTerm(eval, entry.getValue());
    
    Function typeFun = new TypeChecker(typeDef, eval);
    if (verbose) {
        Logger.msg("FunReg", "Registered type: " + typeUri);
    }
    this.addFunction(typeUri, typeFun);
}

private void processTupleType(Container container, Term module, Evaluator eval, Entry entry, TupleTerm name) {
    SymbolicTerm baseUri = module.asSym().concat(name.get(0).asSym());
    
    Term typeDef = evaluateTerm(eval, entry.getValue());
    Term genArgs = createGenericArguments(name);
    
    Function genericTypeChecker = new GenericTypeChecker(baseUri, genArgs, typeDef, eval, this);
    if (verbose) {
        Logger.msg("FunReg", "Registered generic type: " + baseUri);
    }
    this.addFunction(baseUri, genericTypeChecker);
}

private Term evaluateTerm(Evaluator eval, Term term) {
    eval.setEvalAllReferences(true);
    Term result = eval.apply(term);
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