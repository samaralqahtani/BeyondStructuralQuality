public void loadTypeFunctions(Container container) {
    Evaluator evaluator = (Evaluator) this.getFunction(Uri.EVAL);

    for (Term moduleName : reverse(container.getModuleNames())) {
        logVerbose("Looking for types in module: " + moduleName, true);

        Collection<Entry> typeEntries = container.getMatchingEntries(moduleName, Term.sym("#type"), Term.anonymousVar());
        typeEntries.forEach(entry -> processTypeEntry(entry, moduleName, evaluator));

        logVerbose(null, false);
    }
}

private void processTypeEntry(Entry entry, Term moduleName, Evaluator evaluator) {
    Term entryName = entry.getName();

    if (entryName instanceof SymbolicTerm) {
        registerType(entryName.asSym(), moduleName.asSym(), entry.getValue(), evaluator);
    } else if (entryName instanceof TupleTerm) {
        registerGenericType((TupleTerm) entryName, moduleName.asSym(), entry.getValue(), evaluator);
    } else {
        throw new IllegalArgumentException("#type entry name not symbolic or tuple: " + entryName);
    }
}

private void registerType(SymbolicTerm name, SymbolicTerm moduleName, Term value, Evaluator evaluator) {
    SymbolicTerm typeUri = moduleName.concat(name);
    Term typeDefinition = evaluateTerm(value, evaluator);

    Function typeChecker = new TypeChecker(typeDefinition, evaluator);
    logVerbose("Registered type: " + typeUri, false);
    this.addFunction(typeUri, typeChecker);
}

private void registerGenericType(TupleTerm name, SymbolicTerm moduleName, Term value, Evaluator evaluator) {
    SymbolicTerm baseUri = moduleName.concat(name.get(0).asSym());
    Term typeDefinition = evaluateTerm(value, evaluator);

    Term genericArguments = extractGenericArguments(name);
    Function genericTypeChecker = new GenericTypeChecker(baseUri, genericArguments, typeDefinition, evaluator, this);

    logVerbose("Registered generic type: " + baseUri, false);
    this.addFunction(baseUri, genericTypeChecker);
}

private Term evaluateTerm(Term value, Evaluator evaluator) {
    evaluator.setEvalAllReferences(true);
    Term evaluatedTerm = evaluator.apply(value);
    evaluator.setEvalAllReferences(false);
    return evaluatedTerm;
}

private Term extractGenericArguments(TupleTerm name) {
    List<Term> genericArguments = name.getTerms().subList(1, name.size());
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