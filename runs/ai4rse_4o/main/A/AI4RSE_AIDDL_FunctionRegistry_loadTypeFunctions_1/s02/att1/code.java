public void loadTypeFunctions(Container container) {
    Evaluator evaluator = (Evaluator) this.getFunction(Uri.EVAL);

    for (int j = container.getModuleNames().size() - 1; j >= 0; j--) {
        Term module = container.getModuleNames().get(j);
        logVerbose("Looking for types in module: " + module, true);

        Collection<Entry> entries = container.getMatchingEntries(module, Term.sym("#type"), Term.anonymousVar());
        for (Entry entry : entries) {
            processEntry(entry, module, evaluator);
        }

        logVerbose(null, false);
    }
}

private void processEntry(Entry entry, Term module, Evaluator evaluator) {
    Term name = entry.getName();

    if (name instanceof SymbolicTerm) {
        processSymbolicEntry(entry, module, evaluator);
    } else if (name instanceof TupleTerm) {
        processTupleEntry(entry, module, evaluator);
    } else {
        throw new IllegalArgumentException("#type entry name not symbolic or tuple: " + name);
    }
}

private void processSymbolicEntry(Entry entry, Term module, Evaluator evaluator) {
    Term typeUri = module.asSym().concat(entry.getName().asSym());

    Term typeDef = evaluateEntryValue(entry, evaluator);
    Function typeFunction = new TypeChecker(typeDef, evaluator);

    logVerbose("Registered type: " + typeUri, false);
    this.addFunction(typeUri, typeFunction);
}

private void processTupleEntry(Entry entry, Term module, Evaluator evaluator) {
    SymbolicTerm baseUri = module.asSym().concat(entry.getName().get(0).asSym());

    Term typeDef = evaluateEntryValue(entry, evaluator);
    Term genericArgs = extractGenericArguments(entry.getName());

    Function genericTypeChecker = new GenericTypeChecker(baseUri, genericArgs, typeDef, evaluator, this);

    logVerbose("Registered generic type: " + baseUri, false);
    this.addFunction(baseUri, genericTypeChecker);
}

private Term evaluateEntryValue(Entry entry, Evaluator evaluator) {
    evaluator.setEvalAllReferences(true);
    Term result = evaluator.apply(entry.getValue());
    evaluator.setEvalAllReferences(false);
    return result;
}

private Term extractGenericArguments(Term name) {
    LockableList genericArgsList = new LockableList();
    for (int i = 1; i < name.size(); i++) {
        genericArgsList.add(name.get(i));
    }
    return genericArgsList.size() == 1 ? genericArgsList.get(0) : Term.tuple(genericArgsList);
}

private void logVerbose(String message, boolean increaseDepth) {
    if (verbose) {
        if (message != null) {
            Logger.msg("FunReg", message);
        }
        if (increaseDepth) {
            Logger.incDepth();
        } else {
            Logger.decDepth();
        }
    }
}