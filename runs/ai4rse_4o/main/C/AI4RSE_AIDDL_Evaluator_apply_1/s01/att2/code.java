public Term apply(Term arg) {
    if (!this.evaluatable(arg)) {
        return arg;
    }

    incrementRecursionDepth();
    logEvaluationStart(arg);

    Term result;
    if (isSimpleTerm(arg)) {
        result = evaluateSimpleTerm(arg);
    } else {
        result = evaluateComplexTerm(arg);
    }

    logEvaluationEnd(result);
    decrementRecursionDepth();
    return result;
}

private void incrementRecursionDepth() {
    recursion_depth++;
    call_counter.putIfAbsent(recursion_depth, 0);
    call_counter.put(recursion_depth, call_counter.get(recursion_depth) + 1);
    max_recursion_depth = Math.max(max_recursion_depth, recursion_depth);
}

private void decrementRecursionDepth() {
    recursion_depth--;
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
            Logger.msg("EVAL", "Result: " + result.toString());
            Logger.decDepth();
        } else {
            Logger.decDepth();
            Logger.msg("EVAL", result.toString());
        }
    }
}

private boolean isSimpleTerm(Term arg) {
    return !(arg instanceof TupleTerm) || arg.size() == 0;
}

private Term evaluateSimpleTerm(Term arg) {
    if (arg instanceof ListTerm) {
        return evaluateCollection(arg.asList(), Term::list);
    } else if (arg instanceof SetTerm) {
        return evaluateCollection(arg.asSet(), Term::set);
    } else if (arg instanceof KeyValueTerm) {
        return evaluateKeyValueTerm(arg);
    } else if (arg instanceof ReferenceTerm) {
        return evaluateReferenceTerm((ReferenceTerm) arg);
    } else {
        return arg;
    }
}

private Term evaluateCollection(Iterable<Term> collection, java.util.function.Function<LockableList, Term> constructor) {
    logVerbose("Collection", collection.toString());
    LockableList newCol = new LockableList();
    for (Term t : collection) {
        newCol.add(this.apply(t));
    }
    return constructor.apply(newCol);
}

private Term evaluateKeyValueTerm(Term arg) {
    logVerbose("KeyValueTerm", arg.toString());
    return Term.keyVal(this.apply(arg.getKey()), this.apply(arg.getValue()));
}

private Term evaluateReferenceTerm(ReferenceTerm ref) {
    logVerbose("ReferenceTerm", ref.toString());
    return follow_reference ? this.apply(db.resolveReference(ref)) : db.resolveReference(ref);
}

private Term evaluateComplexTerm(Term arg) {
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
    }
    return db.resolveReference(ref);
}

private LockableList resolveArguments(Term arg, Term operator) {
    LockableList resolvedArguments = new LockableList();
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
    if (!selfStack.isEmpty()) {
        if (!operator.equals(Uri.TYPE) || index == 1) {
            arg = arg.substitute(selfStack.peek());
        }
        if (operator.equals(Uri.TYPE) && index == 2) {
            Substitution s = createSelfSubstitution(arg);
            selfStack.push(s);
        }
    }
    return arg;
}

private Substitution createSelfSubstitution(Term arg) {
    Substitution s = new Substitution();
    s.add(SELF, arg);
    s.add(SELF_ALT, arg);
    return s;
}

private Term applyFunction(Term operator, LockableList resolvedArguments) {
    Term processedArgs = resolvedArguments.size() == 1 ? resolvedArguments.get(0) : Term.tuple(resolvedArguments);
    Function f = fReg.getFunctionOrDefault(operator, identity);

    try {
        logVerbose("Calling Function", operator + " with " + processedArgs);
        return f.apply(processedArgs);
    } catch (Exception | Error e) {
        handleFunctionError(operator, processedArgs, e);
        return null; // Unreachable due to System.exit, but required for compilation
    }
}

private void handleFunctionError(Term operator, Term processedArgs, Throwable e) {
    System.err.println("Operator: " + Logger.prettyPrint(operator, 1));
    System.err.println("Arguments: " + Logger.prettyPrint(processedArgs, 1));
    e.printStackTrace();
    System.exit(0);
}

private void logVerbose(String context, String message) {
    if (verbosity >= 2) {
        Logger.msg("EVAL", context + ": " + message.substring(0, Math.min(30, message.length())));
        Logger.incDepth();
    }
}