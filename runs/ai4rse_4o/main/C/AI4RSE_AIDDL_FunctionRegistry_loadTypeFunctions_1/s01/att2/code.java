public void loadTypeFunctions(Container container) {
    Evaluator evaluator = (Evaluator) this.getFunction(Uri.EVAL);

    for (Term module : reverse(container.getModuleNames())) {
        logVerbose("Looking for types in module: " + module, true);

        for (Entry entry : container.getMatchingEntries(module, Term.sym("#type"), Term.anonymousVar())) {
            processTypeEntry(entry, module, evaluator);
        }

        logVerbose(null, false);
    }
}

private void processTypeEntry(Entry entry, Term module, Evaluator evaluator) {
    Term name = entry.getName();

    if (name instanceof SymbolicTerm) {
        registerType(entry, module, evaluator, false);
    } else if (name instanceof TupleTerm) {
        registerType(entry, module, evaluator, true);
    } else {
        throw new IllegalArgumentException("#type entry name not symbolic or tuple: " + name);
    }
}

private void registerType(Entry entry, Term module, Evaluator evaluator, boolean isGeneric) {
    SymbolicTerm baseUri = module.asSym().concat(entry.getName().asSym());
    Term typeDefinition = evaluateTypeDefinition(entry.getValue(), evaluator);

    if (isGeneric) {
        TupleTerm name = (TupleTerm) entry.getName();
        Term genericArguments = extractGenericArguments(name);
        Function genericTypeChecker = new GenericTypeChecker(baseUri, genericArguments, typeDefinition, evaluator, this);
        logVerbose("Registered generic type: " + baseUri, false);
        this.addFunction(baseUri, genericTypeChecker);
    } else {
        Function typeFunction = new TypeChecker(typeDefinition, evaluator);
        logVerbose("Registered type: " + baseUri, false);
        this.addFunction(baseUri, typeFunction);
    }
}

private Term evaluateTypeDefinition(Term value, Evaluator evaluator) {
    evaluator.setEvalAllReferences(true);
    Term evaluatedDefinition = evaluator.apply(value);
    evaluator.setEvalAllReferences(false);
    return evaluatedDefinition;
}

private Term extractGenericArguments(TupleTerm name) {
    List<Term> genericArguments = new ArrayList<>();
    for (int i = 1; i < name.size(); i++) {
        genericArguments.add(name.get(i));
    }
    return genericArguments.size() == 1 ? genericArguments.get(0) : Term.tuple(genericArguments);
}

private List<Term> reverse(List<Term> list) {
    List<Term> reversed = new ArrayList<>(list);
    Collections.reverse(reversed);
    return reversed;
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