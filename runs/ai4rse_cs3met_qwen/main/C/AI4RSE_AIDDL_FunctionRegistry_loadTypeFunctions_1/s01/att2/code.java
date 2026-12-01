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

private void processModuleTypes(Container container, Term module, Evaluator eval) {
    Collection<Entry> typeEntries = container.getMatchingEntries(
        module, 
        Term.sym("#type"), 
        Term.anonymousVar()
    );
    
    for (Entry entry : typeEntries) {
        processTypeEntry(module, entry, eval);
    }
}

private void processTypeEntry(Term module, Entry entry, Evaluator eval) {
    Term name = entry.getName();
    
    if (name instanceof SymbolicTerm) {
        registerSimpleType(module, entry, name.asSym(), eval);
    } else if (name instanceof TupleTerm) {
        registerGenericType(module, entry, name.asTuple(), eval);
    } else {
        throw new IllegalArgumentException("#type entry name not symbolic or tuple: " + name);
    }
}

private void registerSimpleType(Term module, Entry entry, SymbolicTerm name, Evaluator eval) {
    Term typeUri = module.asSym().concat(name);
    
    Term typeDef = evaluateTypeDef(eval, entry.getValue());
    
    Function typeFun = new TypeChecker(typeDef, eval);
    logRegistration("type", typeUri);
    this.addFunction(typeUri, typeFun);
}

private void registerGenericType(Term module, Entry entry, TupleTerm name, Evaluator eval) {
    SymbolicTerm baseUri = module.asSym().concat(name.get(0).asSym());
    
    Term typeDef = evaluateTypeDef(eval, entry.getValue());
    Term genArgs = createGenericArguments(name);
    
    Function genericTypeChecker = new GenericTypeChecker(baseUri, genArgs, typeDef, eval, this);
    logRegistration("generic type", baseUri);
    this.addFunction(baseUri, genericTypeChecker);
}

private Term evaluateTypeDef(Evaluator eval, Term value) {
    eval.setEvalAllReferences(true);
    Term typeDef = eval.apply(value);
    eval.setEvalAllReferences(false);
    return typeDef;
}

private void logRegistration(String type, Term uri) {
    if (verbose) {
        Logger.msg("FunReg", "Registered " + type + ": " + uri);
    }
}

private Term createGenericArguments(TupleTerm name) {
    LockableList genArgsList = new LockableList();
    for (int i = 1; i < name.size(); i++) {
        genArgsList.add(name.get(i));
    }
    return genArgsList.size() == 1 ? genArgsList.get(0) : Term.tuple(genArgsList);
}