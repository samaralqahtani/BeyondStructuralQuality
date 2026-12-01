public void loadTypeFunctions(Container C) {
    Evaluator eval = (Evaluator) this.getFunction(Uri.EVAL);
    
    List<Term> moduleNames = C.getModuleNames();
    for (int j = moduleNames.size() - 1; j >= 0; j--) {
        Term module = moduleNames.get(j);
        processModuleTypes(C, eval, module);
    }
}

private void processModuleTypes(Container container, Evaluator eval, Term module) {
    if (verbose) {
        Logger.msg("FunReg", "Looking for types in module: " + module);
        Logger.incDepth();
    }

    Collection<Entry> typeEntries = container.getMatchingEntries(module, Term.sym("#type"), Term.anonymousVar());
    for (Entry entry : typeEntries) {
        processTypeEntry(eval, module, entry);
    }
    
    if (verbose) {
        Logger.decDepth();
    }
}

private void processTypeEntry(Evaluator eval, Term module, Entry entry) {
    Term name = entry.getName();
    
    if (name instanceof SymbolicTerm) {
        registerSymbolicType(eval, module, entry, name.asSym());
    } else if (name instanceof TupleTerm) {
        registerTupleType(eval, module, entry, name.asTuple());
    } else {
        throw new IllegalArgumentException("#type entry name not symbolic or tuple: " + name);
    }
}

private void registerSymbolicType(Evaluator eval, Term module, Entry entry, SymbolicTerm name) {
    Term typeUri = module.asSym().concat(name);
    Term typeDef = evaluateTypeDef(eval, entry.getValue());
    Function typeFun = new TypeChecker(typeDef, eval);
    
    if (verbose) {
        Logger.msg("FunReg", "Registered type: " + typeUri);
    }
    this.addFunction(typeUri, typeFun);
}

private void registerTupleType(Evaluator eval, Term module, Entry entry, TupleTerm name) {
    SymbolicTerm baseUri = module.asSym().concat(name.get(0).asSym());
    Term typeDef = evaluateTypeDef(eval, entry.getValue());
    Term genArgs = extractGenericArguments(name);
    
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

private Term extractGenericArguments(TupleTerm name) {
    LockableList genArgsList = new LockableList();
    for (int i = 1; i < name.size(); i++) {
        genArgsList.add(name.get(i));
    }
    return genArgsList.size() == 1 ? genArgsList.get(0) : Term.tuple(genArgsList);
}