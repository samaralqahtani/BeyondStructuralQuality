public Term apply(Term arg) {
    if (!this.evaluatable(arg)) {
        return arg;
    }

    incrementRecursionTracking();
    logEvaluationStart(arg);

    try {
        Term result = evaluateTerm(arg);
        logEvaluationEnd(result, arg);
        return result;
    } finally {
        recursion_depth--;
    }
}

private void incrementRecursionTracking() {
    recursion_depth++;
    call_counter.putIfAbsent(recursion_depth, 0);
    Integer current = call_counter.get(recursion_depth);
    call_counter.put(recursion_depth, current + 1);
    if (recursion_depth > max_recursion_depth) {
        max_recursion_depth = recursion_depth;
    }
}

private void logEvaluationStart(Term arg) {
    if (verbosity == 1) {
        Logger.msg("EVAL", arg.toString());
        Logger.incDepth();
    }
}

private void logEvaluationEnd(Term result, Term arg) {
    String tail = getOperatorTail(arg);
    if (verbosity > 0) {
        if (verbosity >= 2) {
            Logger.decDepth();
            Logger.msg("EVAL", "Result " + result.toString() + " // " + tail, result.toString());
            Logger.decDepth();
        } else {
            Logger.decDepth();
            Logger.msg("EVAL", result.toString() + " // " + tail);
        }
    }
}

private String getOperatorTail(Term arg) {
    if (arg instanceof TupleTerm && arg.size() > 0) {
        Term operator = arg.get(0);
        if (operator instanceof ReferenceTerm) {
            return resolveOperatorName((ReferenceTerm) operator);
        }
        return operator.toString();
    }
    return "";
}

private String resolveOperatorName(ReferenceTerm referenceTerm) {
    if (referenceTerm.getRefTarget() instanceof SymbolicTerm) {
        SymbolicTerm uri = referenceTerm.convert2uri();
        if (fReg.getFunction(uri) != null) {
            return uri.toString();
        }
    }
    return referenceTerm.toString();
}

private Term evaluateTerm(Term arg) {
    if (!(arg instanceof TupleTerm) || arg.size() == 0) {
        return evaluateSimpleTerm(arg);
    } else {
        return evaluateTupleTerm(arg);
    }
}

private Term evaluateSimpleTerm(Term arg) {
    if (arg instanceof ListTerm) {
        return evaluateListTerm((ListTerm) arg);
    } else if (arg instanceof SetTerm) {
        return evaluateSetTerm((SetTerm) arg);
    } else if (arg instanceof KeyValueTerm) {
        return evaluateKeyValueTerm((KeyValueTerm) arg);
    } else if (arg instanceof ReferenceTerm) {
        return evaluateReferenceTerm((ReferenceTerm) arg);
    } else {
        logFunctionReference(arg);
        return arg;
    }
}

private Term evaluateListTerm(ListTerm listTerm) {
    logCollectionEvaluation("List", listTerm);
    LockableList newCol = new LockableList();
    for (Term t : listTerm.asList()) {
        newCol.add(this.apply(t));
    }
    return Term.list(newCol);
}

private Term evaluateSetTerm(SetTerm setTerm) {
    logCollectionEvaluation("Set", setTerm);
    LockableSet newCol = new LockableSet();
    for (Term t : setTerm.asSet()) {
        newCol.add(this.apply(t));
    }
    return Term.set(newCol);
}

private Term evaluateKeyValueTerm(KeyValueTerm kvTerm) {
    logSimpleTermEvaluation("Key Value Term", kvTerm);
    return Term.keyVal(this.apply(kvTerm.getKey()), this.apply(kvTerm.getValue()));
}

private Term evaluateReferenceTerm(ReferenceTerm refTerm) {
    logSimpleTermEvaluation("Reference", refTerm);
    if (this.follow_reference) {
        return this.apply(db.resolveReference(refTerm));
    } else {
        return db.resolveReference(refTerm);
    }
}

private void logCollectionEvaluation(String type, Term term) {
    if (verbosity >= 2) {
        Logger.msg("EVAL", type + ": " + term.toString().substring(0, Math.min(30, term.toString().length())));
        Logger.incDepth();
        Logger.msg("EVAL", "Argument", term.toString());
        Logger.msg("EVAL", "Recursive Eval");
        Logger.incDepth();
    }
}

private void logSimpleTermEvaluation(String type, Term term) {
    if (verbosity >= 2) {
        Logger.msg("EVAL", type + ": " + term.toString().substring(0, Math.min(30, term.toString().length())));
        Logger.incDepth();
        Logger.msg("EVAL", "Argument", term.toString());
        Logger.msg("EVAL", "Recursive Eval");
        Logger.incDepth();
    }
}

private void logFunctionReference(Term arg) {
    if (verbosity >= 2) {
        Logger.msg("EVAL", "Function Reference: " + arg.toString());
        Logger.incDepth();
        Logger.incDepth();
    }
}

private Term evaluateTupleTerm(Term arg) {
    Term operator = arg.get(0);
    operator = resolveOperator(operator);
    
    logTupleEvaluation(arg, operator);
    
    LockableList resolvedArguments = new LockableList(LockableList.ListType.ArrayList, MapType.LinkedHashMap);
    boolean doPop = false;
    
    Term processed_op = this.apply(operator);
    if (!fReg.hasFunction(processed_op)) {
        resolvedArguments.add(processed_op);
    }
    
    Function f = fReg.getFunctionOrDefault(processed_op, identity);
    doPop = processArguments(arg, resolvedArguments, f, processed_op);
    
    Term result = executeFunction(f, resolvedArguments, processed_op);
    
    if (doPop) selfStack.pop();
    return result;
}

private Term resolveOperator(Term operator) {
    if (operator instanceof ReferenceTerm) {
        ReferenceTerm refTerm = (ReferenceTerm) operator;
        if (refTerm.getRefTarget() instanceof SymbolicTerm) {
            SymbolicTerm uri = refTerm.convert2uri();
            if (fReg.getFunction(uri) != null) {
                return uri;
            }
        }
        return db.resolveReference(refTerm);
    }
    return operator;
}

private void logTupleEvaluation(Term arg, Term operator) {
    if (verbosity > 0) {
        if (verbosity >= 2) {
            Logger.msg("EVAL", "Function: " + arg.toString().substring(0, Math.min(30, arg.toString().length())));
            Logger.incDepth();
            Logger.msg("EVAL", "Argument", Logger.prettyPrint(arg, 0));
            Logger.msg("EVAL", "Recursive Eval");
            Logger.incDepth();
        }
    }
}

private boolean processArguments(Term arg, LockableList resolvedArguments, Function f, Term processed_op) {
    boolean doPop = false;
    for (int i = 1; i < arg.size(); i++) {
        if (!(f instanceof LazyFunction)) {
            doPop = processEagerArgument(arg, resolvedArguments, processed_op, i, doPop);
        } else {
            resolvedArguments.add(arg.get(i));
        }
    }
    return doPop;
}

private boolean processEagerArgument(Term arg, LockableList resolvedArguments, Term processed_op, int i, boolean doPop) {
    Term res_arg = resolveArgumentReference(arg.get(i));
    
    if (!this.selfStack.isEmpty()) {
        if (!processed_op.equals(Uri.TYPE)) {
            res_arg = res_arg.substitute(this.selfStack.peek());
        } else if (i == 1) {
            res_arg = res_arg.substitute(this.selfStack.peek());
        }
    }

    if (processed_op.equals(Uri.TYPE) && i == 2) {
        doPop = handleTypeFunction(resolvedArguments, res_arg);
    }
    
    res_arg = this.apply(res_arg);
    resolvedArguments.add(res_arg);
    return doPop;
}

private Term resolveArgumentReference(Term argTerm) {
    if (argTerm instanceof ReferenceTerm) {
        return db.resolveReference((ReferenceTerm) argTerm);
    }
    return argTerm;
}

private boolean handleTypeFunction(LockableList resolvedArguments, Term res_arg) {
    Substitution s = new Substitution();
    s.add(SELF, resolvedArguments.get(0));
    s.add(SELF_ALT, resolvedArguments.get(0));
    res_arg = res_arg.substitute(s);
    selfStack.push(s);
    return true;
}

private Term executeFunction(Function f, LockableList resolvedArguments, Term processed_op) {
    Term processedArgs = createProcessedArguments(resolvedArguments);
    
    if (verbosity >= 1) {
        Logger.msg("EVAL", "Calling: " + processed_op + "  with " + processedArgs);
    }
    
    try {
        return f.apply(processedArgs);
    } catch (Exception e) {
        handleFunctionError(e, processed_op, processedArgs);
        return null;
    } catch (Error e) {
        handleFunctionError(e, processed_op, processedArgs);
        return null;
    }
}

private Term createProcessedArguments(LockableList resolvedArguments) {
    if (resolvedArguments.size() == 1) {
        return resolvedArguments.get(0);
    } else {
        return Term.tuple(resolvedArguments);
    }
}

private void handleFunctionError(Throwable e, Term operator, Term arguments) {
    System.err.println("Operator: " + Logger.prettyPrint(operator, 1));
    System.err.println("Arguments: " + Logger.prettyPrint(arguments, 1));
    e.printStackTrace();
    System.exit(0);
}