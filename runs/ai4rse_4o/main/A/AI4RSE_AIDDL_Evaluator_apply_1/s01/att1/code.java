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
        logSimpleEvaluation(arg);
        return arg;
    }
}

private Term evaluateCollection(Term arg, Function<Collection<Term>, Term> termConstructor, Collection<Term> collection) {
    logVerboseEvaluation(arg, "Collection");
    Collection<Term> newCollection = createNewCollection(collection);
    return termConstructor.apply(newCollection);
}

private Collection<Term> createNewCollection(Collection<Term> collection) {
    Collection<Term> newCollection = collection instanceof List ? new LockableList() : new LockableSet();
    for (Term t : collection) {
        newCollection.add(this.apply(t));
    }
    return newCollection;
}

private Term evaluateKeyValueTerm(Term arg) {
    logVerboseEvaluation(arg, "Key Value Term");
    return Term.keyVal(this.apply(arg.getKey()), this.apply(arg.getValue()));
}

private Term evaluateReferenceTerm(Term arg) {
    logVerboseEvaluation(arg, "Reference");
    ReferenceTerm refTerm = (ReferenceTerm) arg;
    return this.follow_reference ? this.apply(db.resolveReference(refTerm)) : db.resolveReference(refTerm);
}

private void logVerboseEvaluation(Term arg, String type) {
    if (verbosity >= 2) {
        Logger.msg("EVAL", type + ": " + truncate(arg.toString()));
        Logger.incDepth();
        Logger.msg("EVAL", "Argument", arg.toString());
        Logger.msg("EVAL", "Recursive Eval");
        Logger.incDepth();
    }
}

private String truncate(String input) {
    return input.substring(0, Math.min(30, input.length()));
}

private void logSimpleEvaluation(Term arg) {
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
        ReferenceTerm refTerm = operator.asRef();
        if (refTerm.getRefTarget() instanceof SymbolicTerm) {
            SymbolicTerm uri = refTerm.convert2uri();
            return fReg.getFunction(uri) != null ? uri : db.resolveReference(refTerm);
        }
        return db.resolveReference(refTerm);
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
        resolvedArguments.add(resolveArgument(arg.get(i), processedOp, f, i));
    }
    return resolvedArguments;
}

private Term resolveArgument(Term argument, Term processedOp, Function f, int index) {
    Term resolvedArg = argument instanceof ReferenceTerm ? db.resolveReference((ReferenceTerm) argument) : argument;

    if (!this.selfStack.isEmpty()) {
        resolvedArg = substituteSelf(resolvedArg, processedOp, index);
    }

    if (processedOp.equals(Uri.TYPE) && index == 2) {
        resolvedArg = substituteSelfAlt(resolvedArg);
    }

    return !(f instanceof LazyFunction) ? this.apply(resolvedArg) : argument;
}

private Term substituteSelf(Term resolvedArg, Term processedOp, int index) {
    if (!processedOp.equals(Uri.TYPE) || index == 1) {
        return resolvedArg.substitute(this.selfStack.peek());
    }
    return resolvedArg;
}

private Term substituteSelfAlt(Term resolvedArg) {
    Substitution s = new Substitution();
    s.add(SELF, resolvedArg);
    s.add(SELF_ALT, resolvedArg);
    selfStack.push(s);
    return resolvedArg.substitute(s);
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
        logError(operator, processedArgs, e);
        throw e;
    } finally {
        if (verbosity > 0) {
            logEvaluationResult(processedArgs);
        }
        recursion_depth--;
    }
}

private void logError(Term operator, Term processedArgs, Throwable e) {
    System.err.println("Operator: " + Logger.prettyPrint(operator, 1));
    System.err.println("Arguments: " + Logger.prettyPrint(processedArgs, 1));
    e.printStackTrace();
}

private void logEvaluationResult(Term result) {
    if (verbosity >= 2) {
        Logger.decDepth();
        Logger.msg("EVAL", "Result " + result.toString(), result.toString());
        Logger.decDepth();
    } else {
        Logger.decDepth();
        Logger.msg("EVAL", result.toString());
    }
}