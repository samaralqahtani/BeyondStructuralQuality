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
        return evaluateKeyValueTerm(arg);
    } else if (arg instanceof ReferenceTerm) {
        return evaluateReferenceTerm(arg);
    } else {
        logFunctionReference(arg);
        return arg;
    }
}

private Term evaluateCollection(Iterable<Term> collection, java.util.function.Function<LockableList, Term> termConstructor) {
    logCollectionEvaluation(collection);
    LockableList newCol = new LockableList();
    for (Term t : collection) {
        newCol.add(this.apply(t));
    }
    return termConstructor.apply(newCol);
}

private void logCollectionEvaluation(Iterable<Term> collection) {
    if (verbosity >= 2) {
        Logger.msg("EVAL", "Collection: " + collection.toString());
        Logger.incDepth();
        Logger.msg("EVAL", "Recursive Eval");
        Logger.incDepth();
    }
}

private Term evaluateKeyValueTerm(Term arg) {
    logKeyValueEvaluation(arg);
    return Term.keyVal(this.apply(arg.getKey()), this.apply(arg.getValue()));
}

private void logKeyValueEvaluation(Term arg) {
    if (verbosity >= 2) {
        Logger.msg("EVAL", "Key Value Term: " + arg.toString());
        Logger.incDepth();
        Logger.msg("EVAL", "Recursive Eval");
        Logger.incDepth();
    }
}

private Term evaluateReferenceTerm(Term arg) {
    logReferenceEvaluation(arg);
    if (this.follow_reference) {
        return this.apply(db.resolveReference((ReferenceTerm) arg));
    } else {
        return db.resolveReference((ReferenceTerm) arg);
    }
}

private void logReferenceEvaluation(Term arg) {
    if (verbosity >= 2) {
        Logger.msg("EVAL", "Reference: " + arg.toString());
        Logger.incDepth();
        Logger.msg("EVAL", "Recursive Eval");
        Logger.incDepth();
    }
}

private void logFunctionReference(Term arg) {
    if (verbosity >= 2) {
        Logger.msg("EVAL", "Function Reference: " + arg.toString());
        Logger.incDepth();
    }
}

private Term evaluateTupleTerm(Term arg) {
    Term operator = resolveOperator(arg.get(0));
    LockableList resolvedArguments = resolveArguments(arg, operator);
    return applyFunction(operator, resolvedArguments);
}

private Term resolveOperator(Term operator) {
    if (operator instanceof ReferenceTerm) {
        operator = resolveReferenceOperator(operator);
    }
    return this.apply(operator);
}

private Term resolveReferenceOperator(Term operator) {
    if (operator.asRef().getRefTarget() instanceof SymbolicTerm) {
        SymbolicTerm uri = operator.asRef().convert2uri();
        if (fReg.getFunction(uri) != null) {
            return uri;
        }
    }
    return db.resolveReference((ReferenceTerm) operator);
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
        return this.apply(arg);
    }
    return arg;
}

private Term resolveReferenceIfNeeded(Term arg) {
    if (arg instanceof ReferenceTerm) {
        return db.resolveReference((ReferenceTerm) arg);
    }
    return arg;
}

private Term substituteSelfIfNeeded(Term arg, Term operator, int index) {
    if (!this.selfStack.isEmpty()) {
        if (!operator.equals(Uri.TYPE) || index == 1) {
            arg = arg.substitute(this.selfStack.peek());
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
        logFunctionCall(operator, processedArgs);
        return f.apply(processedArgs);
    } catch (Exception | Error e) {
        handleFunctionError(operator, processedArgs, e);
        return null; // Unreachable, as handleFunctionError exits the program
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