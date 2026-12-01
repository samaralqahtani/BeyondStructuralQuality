public Term apply(Term arg) {
    if (!this.evaluatable(arg)) {
        return arg;
    }

    incrementRecursionDepth();
    logEvaluationStart(arg);

    if (arg instanceof TupleTerm && arg.size() > 0) {
        return evaluateFunction(arg);
    }

    return evaluateTerm(arg);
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

private Term evaluateTerm(Term arg) {
    if (arg instanceof ListTerm) {
        return evaluateCollection(arg, Term::list, arg.asList());
    } else if (arg instanceof SetTerm) {
        return evaluateCollection(arg, Term::set, arg.asSet());
    } else if (arg instanceof KeyValueTerm) {
        return evaluateKeyValueTerm(arg);
    } else if (arg instanceof ReferenceTerm) {
        return evaluateReferenceTerm(arg);
    } else {
        logSimpleTerm(arg);
        return arg;
    }
}

private Term evaluateCollection(Term arg, Function<Collection<Term>, Term> termConstructor, Collection<Term> collection) {
    logVerbose("Collection", arg);
    Collection<Term> newCollection = collection instanceof Set ? new LockableSet() : new LockableList();
    for (Term t : collection) {
        newCollection.add(this.apply(t));
    }
    return termConstructor.apply(newCollection);
}

private Term evaluateKeyValueTerm(Term arg) {
    logVerbose("Key Value Term", arg);
    return Term.keyVal(this.apply(arg.getKey()), this.apply(arg.getValue()));
}

private Term evaluateReferenceTerm(Term arg) {
    logVerbose("Reference", arg);
    ReferenceTerm refTerm = (ReferenceTerm) arg;
    Term resolved = db.resolveReference(refTerm);
    return this.follow_reference ? this.apply(resolved) : resolved;
}

private void logVerbose(String type, Term arg) {
    if (verbosity >= 2) {
        Logger.msg("EVAL", type + ": " + truncate(arg.toString()));
        Logger.incDepth();
        Logger.msg("EVAL", "Argument", arg.toString());
        Logger.msg("EVAL", "Recursive Eval");
        Logger.incDepth();
    }
}

private void logSimpleTerm(Term arg) {
    if (verbosity >= 2) {
        Logger.msg("EVAL", "Function Reference: " + arg.toString());
        Logger.incDepth();
        Logger.incDepth();
    }
}

private Term evaluateFunction(Term arg) {
    Term operator = resolveOperator(arg.get(0));
    logFunctionEvaluation(arg, operator);

    LockableList resolvedArguments = resolveArguments(arg, operator);
    Term processedArgs = processArguments(resolvedArguments);

    return applyFunction(operator, processedArgs);
}

private Term resolveOperator(Term operator) {
    if (operator instanceof ReferenceTerm) {
        ReferenceTerm ref = operator.asRef();
        if (ref.getRefTarget() instanceof SymbolicTerm) {
            SymbolicTerm uri = ref.convert2uri();
            return fReg.getFunction(uri) != null ? uri : db.resolveReference(ref);
        } else {
            return db.resolveReference(ref);
        }
    }
    return operator;
}

private void logFunctionEvaluation(Term arg, Term operator) {
    if (verbosity > 0) {
        String tail = operator.toString();
        if (verbosity >= 2) {
            Logger.msg("EVAL", "Function: " + truncate(arg.toString()));
            Logger.incDepth();
            Logger.msg("EVAL", "Argument", Logger.prettyPrint(arg, 0));
            Logger.msg("EVAL", "Recursive Eval");
            Logger.incDepth();
        }
    }
}

private LockableList resolveArguments(Term arg, Term operator) {
    LockableList resolvedArguments = new LockableList(LockableList.ListType.ArrayList, MapType.LinkedHashMap);
    Term processedOp = this.apply(operator);

    if (!fReg.hasFunction(processedOp)) {
        resolvedArguments.add(processedOp);
    }

    Function f = fReg.getFunctionOrDefault(processedOp, identity);
    for (int i = 1; i < arg.size(); i++) {
        Term resArg = resolveArgument(arg.get(i), processedOp, i);
        if (!(f instanceof LazyFunction)) {
            resArg = this.apply(resArg);
        }
        resolvedArguments.add(resArg);
    }
    return resolvedArguments;
}

private Term resolveArgument(Term arg, Term processedOp, int index) {
    Term resArg = arg instanceof ReferenceTerm ? db.resolveReference((ReferenceTerm) arg) : arg;

    if (!this.selfStack.isEmpty()) {
        if (!processedOp.equals(Uri.TYPE)) {
            resArg = resArg.substitute(this.selfStack.peek());
        } else if (index == 1) {
            resArg = resArg.substitute(this.selfStack.peek());
        }
    }

    if (processedOp.equals(Uri.TYPE) && index == 2) {
        Substitution s = new Substitution();
        s.add(SELF, resArg);
        s.add(SELF_ALT, resArg);
        resArg = resArg.substitute(s);
        selfStack.push(s);
    }

    return resArg;
}

private Term processArguments(LockableList resolvedArguments) {
    return resolvedArguments.size() == 1 ? resolvedArguments.get(0) : Term.tuple(resolvedArguments);
}

private Term applyFunction(Term operator, Term processedArgs) {
    try {
        if (verbosity >= 1) {
            Logger.msg("EVAL", "Calling: " + operator + " with " + processedArgs);
        }
        return fReg.getFunctionOrDefault(operator, identity).apply(processedArgs);
    } catch (Exception | Error e) {
        handleError(operator, processedArgs, e);
        return null; // Unreachable due to System.exit, but required for compilation
    } finally {
        if (verbosity > 0) {
            logEvaluationResult(processedArgs);
        }
        recursion_depth--;
    }
}

private void handleError(Term operator, Term processedArgs, Throwable e) {
    System.err.println("Operator: " + Logger.prettyPrint(operator, 1));
    System.err.println("Arguments: " + Logger.prettyPrint(processedArgs, 1));
    e.printStackTrace();
    System.exit(0);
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

private String truncate(String str) {
    return str.substring(0, Math.min(30, str.length()));
}