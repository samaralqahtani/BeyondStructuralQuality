public void loadTypeFunctions(Container container) {
    Evaluator evaluator = (Evaluator) this.getFunction(Uri.EVAL);

    for (Term module : reverse(container.getModuleNames())) {
        logVerbose(() -> Logger.msg("FunReg", "Looking for types in module: " + module), true);

        container.getMatchingEntries(module, Term.sym("#type"), Term.anonymousVar())
                 .forEach(entry -> processTypeEntry(entry, module, evaluator));

        logVerbose(Logger::decDepth, false);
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
    Term typeDefinition = evaluateTypeDefinition(entry, evaluator);

    Function typeFunction = isGeneric
            ? createGenericTypeChecker(entry, baseUri, typeDefinition, evaluator)
            : new TypeChecker(typeDefinition, evaluator);

    logVerbose(() -> Logger.msg("FunReg", "Registered " + (isGeneric ? "generic " : "") + "type: " + baseUri), false);
    this.addFunction(baseUri, typeFunction);
}

private Function createGenericTypeChecker(Entry entry, SymbolicTerm baseUri, Term typeDefinition, Evaluator evaluator) {
    TupleTerm name = (TupleTerm) entry.getName();
    Term genericArguments = extractGenericArguments(name);
    return new GenericTypeChecker(baseUri, genericArguments, typeDefinition, evaluator, this);
}

private Term evaluateTypeDefinition(Entry entry, Evaluator evaluator) {
    evaluator.setEvalAllReferences(true);
    Term typeDefinition = evaluator.apply(entry.getValue());
    evaluator.setEvalAllReferences(false);
    return typeDefinition;
}

private Term extractGenericArguments(TupleTerm name) {
    List<Term> genericArguments = name.subList(1, name.size());
    return genericArguments.size() == 1 ? genericArguments.get(0) : Term.tuple(genericArguments);
}

private List<Term> reverse(List<Term> list) {
    List<Term> reversed = new ArrayList<>(list);
    Collections.reverse(reversed);
    return reversed;
}

private void logVerbose(Runnable logAction, boolean increaseDepth) {
    if (verbose) {
        logAction.run();
        if (increaseDepth) {
            Logger.incDepth();
        }
    }
}