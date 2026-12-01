public Term apply(Term arg) {
    if (!this.evaluatable(arg)) {
        return arg;
    }

    incrementRecursionDepth();

    if (verbosity == 1) {
        logEvaluationStart(arg);
    }

    Term result = evaluateTerm(arg);

    if (verbosity > 0) {
        logEvaluationResult(result);
    }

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
    Logger.msg("EVAL", arg.toString());
    Logger.incDepth();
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
        return evaluateCollection(arg.asList(), Term::list);
    } else if (arg instanceof SetTerm) {
        return evaluateCollection(arg.asSet(), Term::set);
    } else if (arg instanceof KeyValueTerm) {
        return evaluateKeyValueTerm((KeyValueTerm) arg);
    } else if (arg instanceof ReferenceTerm) {
        return evaluateReferenceTerm((ReferenceTerm) arg);
    } else {
        return arg;
    }
}

private Term evaluateCollection(Iterable<Term> collection, Function<LockableList, Term> constructor) {
    logVerbose("Collection", collection.toString());
    LockableList newCol = new LockableList();
    for (Term t : collection) {
        newCol.add(this.apply(t));
    }
    return constructor.apply(newCol);
}

private Term evaluateKeyValueTerm(KeyValueTerm arg) {
    logVerbose("KeyValueTerm", arg.toString());
    return Term.keyVal(this.apply(arg.getKey()), this.apply(arg.getValue()));
}

private Term evaluateReferenceTerm(ReferenceTerm arg) {
    logVerbose("ReferenceTerm", arg.toString());
    return follow_reference ? this.apply(db.resolveReference(arg)) : db.resolveReference(arg);
}

private Term evaluateTupleTerm(Term arg) {
    Term operator = resolveOperator(arg.get(0));
    LockableList resolvedArguments = resolveArguments(arg, operator);
    Term processedArgs = processArguments(resolvedArguments);

    return applyFunction(operator, processedArgs, resolvedArguments);
}

private Term resolveOperator(Term operator) {
    if (operator instanceof ReferenceTerm) {
        operator = resolveReferenceOperator((ReferenceTerm) operator);
    }
    return this.apply(operator);
}

private Term resolveReferenceOperator(ReferenceTerm operator) {
    if (operator.asRef().getRefTarget() instanceof SymbolicTerm) {
        SymbolicTerm uri = operator.asRef().convert2uri();
        return fReg.getFunction(uri) != null ? uri : db.resolveReference(operator);
    } else {
        return db.resolveReference(operator);
    }
}

private LockableList resolveArguments(Term arg, Term operator) {
    LockableList resolvedArguments = new LockableList(LockableList.ListType.ArrayList, MapType.LinkedHashMap);
    Function f = fReg.getFunctionOrDefault(operator, identity);

    for (int i = 1; i < arg.size(); i++) {
        Term resArg = resolveArgument(arg.get(i), operator, f, i);
        resolvedArguments.add(resArg);
    }
    return resolvedArguments;
}

private Term resolveArgument(Term arg, Term operator, Function f, int index) {
    if (!(f instanceof LazyFunction)) {
        arg = resolveReferenceIfNeeded(arg);
        arg = substituteSelfIfNeeded(arg, operator, index);
        arg = this.apply(arg);
    }
    return arg;
}

private Term resolveReferenceIfNeeded(Term arg) {
    return arg instanceof ReferenceTerm ? db.resolveReference((ReferenceTerm) arg) : arg;
}

private Term substituteSelfIfNeeded(Term arg, Term operator, int index) {
    if (!this.selfStack.isEmpty() && !operator.equals(Uri.TYPE)) {
        return arg.substitute(this.selfStack.peek());
    } else if (operator.equals(Uri.TYPE) && index == 2) {
        Substitution s = createSelfSubstitution(arg);
        selfStack.push(s);
        return arg.substitute(s);
    }
    return arg;
}

private Substitution createSelfSubstitution(Term arg) {
    Substitution s = new Substitution();
    s.add(SELF, arg);
    s.add(SELF_ALT, arg);
    return s;
}

private Term processArguments(LockableList resolvedArguments) {
    return resolvedArguments.size() == 1 ? resolvedArguments.get(0) : Term.tuple(resolvedArguments);
}

private Term applyFunction(Term operator, Term processedArgs, LockableList resolvedArguments) {
    try {
        logFunctionCall(operator, processedArgs);
        Function f = fReg.getFunctionOrDefault(operator, identity);
        return f.apply(processedArgs);
    } catch (Exception | Error e) {
        handleFunctionError(operator, processedArgs, e);
        return null; // Unreachable due to System.exit, but required for compilation
    }
}

private void logFunctionCall(Term operator, Term processedArgs) {
    if (verbosity >= 1) {
        Logger.msg("EVAL", "Calling: " + operator + " with " + processedArgs);
    }
}

private void handleFunctionError(Term operator, Term processedArgs, Throwable e) {
    System.err.println("Operator: " + Logger.prettyPrint(operator, 1));
    System.err.println("Arguments: " + Logger.prettyPrint(processedArgs, 1));
    e.printStackTrace();
    System.exit(0);
}

private void logVerbose(String type, String message) {
    if (verbosity >= 2) {
        Logger.msg("EVAL", type + ": " + message.substring(0, Math.min(30, message.length())));
        Logger.incDepth();
    }
}

private void logEvaluationResult(Term result) {
    if (verbosity >= 2) {
        Logger.decDepth();
        Logger.msg("EVAL", "Result " + result.toString());
        Logger.decDepth();
    } else {
        Logger.decDepth();
        Logger.msg("EVAL", result.toString());
    }
}