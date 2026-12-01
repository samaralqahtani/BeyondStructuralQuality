public void loadTypeFunctions(Container container) {
    Evaluator evaluator = (Evaluator) this.getFunction(Uri.EVAL);

    for (Term module : reverse(container.getModuleNames())) {
        logVerbose("Looking for types in module: " + module, true);

        Collection<Entry> entries = container.getMatchingEntries(module, Term.sym("#type"), Term.anonymousVar());
        entries.forEach(entry -> processEntry(module, entry, evaluator));

        logVerbose(null, false);
    }
}

private void processEntry(Term module, Entry entry, Evaluator evaluator) {
    Term name = entry.getName();

    if (name instanceof SymbolicTerm) {
        registerSymbolicType(module, entry, evaluator);
    } else if (name instanceof TupleTerm) {
        registerGenericType(module, entry, evaluator);
    } else {
        throw new IllegalArgumentException("#type entry name not symbolic or tuple: " + name);
    }
}

private void registerSymbolicType(Term module, Entry entry, Evaluator evaluator) {
    Term typeUri = module.asSym().concat(entry.getName().asSym());
    Term typeDef = evaluateEntryValue(entry, evaluator);

    Function typeFunction = new TypeChecker(typeDef, evaluator);
    logVerbose("Registered type: " + typeUri, false);
    this.addFunction(typeUri, typeFunction);
}

private void registerGenericType(Term module, Entry entry, Evaluator evaluator) {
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
    List<Term> genericArgs = name.subList(1, name.size());
    return genericArgs.size() == 1 ? genericArgs.get(0) : Term.tuple(genericArgs);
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

private List<Term> reverse(List<Term> list) {
    List<Term> reversed = new ArrayList<>(list);
    Collections.reverse(reversed);
    return reversed;
}