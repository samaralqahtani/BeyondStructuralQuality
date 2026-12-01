public void loadTypeFunctions(Container C) {
    Evaluator eval = (Evaluator) this.getFunction(Uri.EVAL);
    
    for (int j = C.getModuleNames().size() - 1; j >= 0; j--) {
        Term module = C.getModuleNames().get(j);
        processModuleTypes(module, C, eval);
    }
}

private void processModuleTypes(Term module, Container container, Evaluator eval) {
    if (verbose) {
        Logger.msg("FunReg", "Looking for types in module: " + module);
        Logger.incDepth();
    }

    Collection<Entry> entries = container.getMatchingEntries(module, Term.sym("#type"), Term.anonymousVar());
    for (Entry entry : entries) {
        processTypeEntry(entry, module, eval);
    }

    if (verbose) Logger.decDepth();
}

private void processTypeEntry(Entry entry, Term module, Evaluator eval) {
    Term name = entry.getName();
    
    if (name instanceof SymbolicTerm) {
        processSymbolicType(entry, module, eval);
    } else if (name instanceof TupleTerm) {
        processTupleType(entry, module, eval);
    } else {
        throw new IllegalArgumentException("#type entry name not symbolic or tuple: " + name);
    }
}

private void processSymbolicType(Entry entry, Term module, Evaluator eval) {
    Term typeUri = module.asSym().concat(entry.getName().asSym());
    
    Term typeDef = evaluateTypeDef(entry.getValue(), eval);
    Function typeFun = new TypeChecker(typeDef, eval);
    
    if (verbose) Logger.msg("FunReg", "Registered type: " + typeUri);
    this.addFunction(typeUri, typeFun);
}

private void processTupleType(Entry entry, Term module, Evaluator eval) {
    Term name = entry.getName();
    SymbolicTerm baseUri = module.asSym().concat(name.get(0).asSym());
    
    Term typeDef = evaluateTypeDef(entry.getValue(), eval);
    Term genArgs = extractGenericArguments(name);
    
    Function genericTypeChecker = new GenericTypeChecker(baseUri, genArgs, typeDef, eval, this);
    
    if (verbose) Logger.msg("FunReg", "Registered generic type: " + baseUri);
    this.addFunction(baseUri, genericTypeChecker);
}

private Term evaluateTypeDef(Term value, Evaluator eval) {
    eval.setEvalAllReferences(true);
    Term result = eval.apply(value);
    eval.setEvalAllReferences(false);
    return result;
}

private Term extractGenericArguments(Term name) {
    LockableList genArgsList = new LockableList();
    for (int i = 1; i < name.size(); i++) {
        genArgsList.add(name.get(i));
    }
    return genArgsList.size() == 1 ? genArgsList.get(0) : Term.tuple(genArgsList);
}