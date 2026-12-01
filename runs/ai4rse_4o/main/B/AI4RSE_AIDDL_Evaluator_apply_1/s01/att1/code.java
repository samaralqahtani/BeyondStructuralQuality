public Term apply(Term arg) {
    if (!this.evaluatable(arg)) {
        return arg;
    }

    incrementRecursionDepth();
    logEvaluationStart(arg);

    Term result = evaluateTerm(arg);

    logEvaluationEnd(result);
    recursion_depth--;
    return result;
}

private void incrementRecursionDepth() {
    recursion_depth++;
    call_counter.putIfAbsent(recursion_depth, 0);
    call_counter.put(recursion_depth, call_counter.get(recursion_depth) + 1);
    max_recursion_depth = Math.max(max_recursion_depth, recursion_depth);
}

private void logEvaluationStart(Term arg) {
    if (verbosity == 1) {
        Logger.msg("EVAL", arg.toString());
        Logger.incDepth();
    }
}

private void logEvaluationEnd(Term result) {
    if (verbosity > 0) {
        if (verbosity >= 2) {
            Logger.decDepth();
            Logger.msg("EVAL", "Result " + result.toString(), result.toString());
            Logger.decDepth();
        } else {
            Logger.decDepth();
            Logger.msg("EVAL", result.toString());
        }
    }
}

private Term evaluateTerm(Term arg) {
    if (!(arg instanceof TupleTerm) || arg.size() == 0) {
        return evaluateNonTupleTerm(arg);
    } else {
        return evaluateTupleTerm(arg);
    }
}

private Term evaluateNonTupleTerm(Term arg) {
    if (arg instanceof ListTerm) {
        return evaluateCollection(arg.asList(), LockableList::new, Term::list);
    } else if (arg instanceof SetTerm) {
        return evaluateCollection(arg.asSet(), LockableSet::new, Term::set);
    } else if (arg instanceof KeyValueTerm) {
        return Term.keyVal(this.apply(arg.getKey()), this.apply(arg.getValue()));
    } else if (arg instanceof ReferenceTerm) {
        return evaluateReferenceTerm((ReferenceTerm) arg);
    } else {
        return arg;
    }
}

private Term evaluateCollection(Iterable<Term> terms, Supplier<Collection<Term>> collectionSupplier, Function<Collection<Term>, Term> termConstructor) {
    logVerbose("Collection", terms);
    Collection<Term> newCollection = collectionSupplier.get();
    for (Term t : terms) {
        newCollection.add(this.apply(t));
    }
    return termConstructor.apply(newCollection);
}

private Term evaluateReferenceTerm(ReferenceTerm ref) {
    logVerbose("Reference", ref);
    return follow_reference ? this.apply(db.resolveReference(ref)) : db.resolveReference(ref);
}

private Term evaluateTupleTerm(Term arg) {
    Term operator = resolveOperator(arg.get(0));
    LockableList resolvedArguments = resolveArguments(arg, operator);
    return applyFunction(operator, resolvedArguments);
}

private Term resolveOperator(Term operator) {
    if (operator instanceof ReferenceTerm) {
        operator = resolveReferenceOperator((ReferenceTerm) operator);
    }
    return this.apply(operator);
}

private Term resolveReferenceOperator(ReferenceTerm ref) {
    if (ref.getRefTarget() instanceof SymbolicTerm) {
        SymbolicTerm uri = ref.convert2uri();
        return fReg.getFunction(uri) != null ? uri : db.resolveReference(ref);
    } else {
        return db.resolveReference(ref);
    }
}

private LockableList resolveArguments(Term arg, Term operator) {
    LockableList resolvedArguments = new LockableList();
    Function function = fReg.getFunctionOrDefault(operator, identity);

    for (int i = 1; i < arg.size(); i++) {
        Term resolvedArg = resolveArgument(arg.get(i), operator, function, i);
        resolvedArguments.add(resolvedArg);
    }
    return resolvedArguments;
}

private Term resolveArgument(Term arg, Term operator, Function function, int index) {
    if (!(function instanceof LazyFunction)) {
        arg = resolveReferenceIfNeeded(arg);
        arg = applySelfSubstitution(arg, operator, index);
        return this.apply(arg);
    } else {
        return arg;
    }
}

private Term resolveReferenceIfNeeded(Term arg) {
    return arg instanceof ReferenceTerm ? db.resolveReference((ReferenceTerm) arg) : arg;
}

private Term applySelfSubstitution(Term arg, Term operator, int index) {
    if (!selfStack.isEmpty() && !operator.equals(Uri.TYPE)) {
        return arg.substitute(selfStack.peek());
    } else if (operator.equals(Uri.TYPE) && index == 2) {
        Substitution substitution = createSelfSubstitution();
        selfStack.push(substitution);
        return arg.substitute(substitution);
    }
    return arg;
}

private Substitution createSelfSubstitution() {
    Substitution substitution = new Substitution();
    substitution.add(SELF, selfStack.peek().get(SELF));
    substitution.add(SELF_ALT, selfStack.peek().get(SELF_ALT));
    return substitution;
}

private Term applyFunction(Term operator, LockableList resolvedArguments) {
    Term processedArgs = resolvedArguments.size() == 1 ? resolvedArguments.get(0) : Term.tuple(resolvedArguments);
    Function function = fReg.getFunctionOrDefault(operator, identity);

    try {
        logVerbose("Calling Function", operator, processedArgs);
        return function.apply(processedArgs);
    } catch (Exception | Error e) {
        handleFunctionApplicationError(operator, processedArgs, e);
        return null; // Unreachable due to System.exit, but required for compilation.
    }
}

private void handleFunctionApplicationError(Term operator, Term processedArgs, Throwable e) {
    System.err.println("Operator: " + Logger.prettyPrint(operator, 1));
    System.err.println("Arguments: " + Logger.prettyPrint(processedArgs, 1));
    e.printStackTrace();
    System.exit(0);
}

private void logVerbose(String context, Object... details) {
    if (verbosity >= 2) {
        Logger.msg("EVAL", context + ": " + Arrays.toString(details));
        Logger.incDepth();
    }
}