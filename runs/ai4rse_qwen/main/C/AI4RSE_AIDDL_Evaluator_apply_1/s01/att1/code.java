public Term apply(Term arg) {
    if (!this.evaluatable(arg)) {
        return arg;
    }

    recursion_depth++;
    updateCallCounter();
    updateMaxRecursionDepth();

    if (verbosity == 1) {
        logEvaluationStart(arg);
    }

    Term result = processTerm(arg);

    logEvaluationResult(result);
    recursion_depth--;
    return result;
}

private void updateCallCounter() {
    call_counter.putIfAbsent(recursion_depth, 0);
    Integer current = call_counter.get(recursion_depth);
    call_counter.put(recursion_depth, current + 1);
}

private void updateMaxRecursionDepth() {
    if (recursion_depth > max_recursion_depth) {
        max_recursion_depth = recursion_depth;
    }
}

private void logEvaluationStart(Term arg) {
    Logger.msg("EVAL", arg.toString());
    Logger.incDepth();
}

private void logEvaluationResult(Term result) {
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

private Term processTerm(Term arg) {
    if (!(arg instanceof TupleTerm) || arg.size() == 0) {
        return processNonTupleTerm(arg);
    } else {
        return processTupleTerm(arg);
    }
}

private Term processNonTupleTerm(Term arg) {
    if (arg instanceof ListTerm) {
        return processListTerm(arg);
    } else if (arg instanceof SetTerm) {
        return processSetTerm(arg);
    } else if (arg instanceof KeyValueTerm) {
        return processKeyValueTerm(arg);
    } else if (arg instanceof ReferenceTerm) {
        return processReferenceTerm(arg);
    } else {
        logFunctionReference(arg);
        return arg;
    }
}

private Term processListTerm(Term arg) {
    logCollectionProcessing("List", arg);
    
    LockableList newCol = new LockableList();
    for (Term t : arg.asList()) {
        newCol.add(this.apply(t));
    }
    return Term.list(newCol);
}

private Term processSetTerm(Term arg) {
    logCollectionProcessing("Set", arg);
    
    LockableSet newCol = new LockableSet();
    for (Term t : arg.asSet()) {
        newCol.add(this.apply(t));
    }
    return Term.set(newCol);
}

private Term processKeyValueTerm(Term arg) {
    logKeyValueProcessing(arg);
    return Term.keyVal(this.apply(arg.getKey()), this.apply(arg.getValue()));
}

private Term processReferenceTerm(Term arg) {
    logReferenceProcessing(arg);
    if (this.follow_reference) {
        return this.apply(db.resolveReference((ReferenceTerm) arg));
    } else {
        return db.resolveReference((ReferenceTerm) arg);
    }
}

private Term processTupleTerm(Term arg) {
    Term operator = arg.get(0);
    operator = resolveOperator(operator);
    
    logFunctionProcessing(operator, arg);
    
    LockableList resolvedArguments = new LockableList(LockableList.ListType.ArrayList, MapType.LinkedHashMap);
    
    Term processed_op = this.apply(operator);
    boolean doPop = handleProcessedOperator(processed_op, resolvedArguments);
    
    Function f = fReg.getFunctionOrDefault(processed_op, identity);
    processFunctionArguments(arg, processed_op, f, resolvedArguments);
    
    Term processedArgs = createProcessedArguments(resolvedArguments);
    Term result = executeFunction(f, processedArgs, operator);
    
    if (doPop) selfStack.pop();
    return result;
}

private Term resolveOperator(Term operator) {
    if (operator instanceof ReferenceTerm) {
        if (operator.asRef().getRefTarget() instanceof SymbolicTerm) {
            SymbolicTerm uri = operator.asRef().convert2uri();
            if (fReg.getFunction(uri) != null) {
                operator = uri;
            } else {
                operator = db.resolveReference((ReferenceTerm) operator);
            }
        } else {
            operator = db.resolveReference((ReferenceTerm) operator);
        }
    }
    return operator;
}

private boolean handleProcessedOperator(Term processed_op, LockableList resolvedArguments) {
    boolean doPop = false;
    if (!fReg.hasFunction(processed_op)) {
        resolvedArguments.add(processed_op);
    }
    return doPop;
}

private void processFunctionArguments(Term arg, Term processed_op, Function f, LockableList resolvedArguments) {
    for (int i = 1; i < arg.size(); i++) {
        if (!(f instanceof LazyFunction)) {
            Term res_arg = resolveArgumentIfNeeded(arg, i);
            res_arg = applySubstitutions(res_arg, processed_op, i);
            res_arg = handleSelfStackForTypeFunction(res_arg, processed_op, i, resolvedArguments);
            res_arg = this.apply(res_arg);
            resolvedArguments.add(res_arg);
        } else {
            resolvedArguments.add(arg.get(i));
        }
    }
}

private Term resolveArgumentIfNeeded(Term arg, int index) {
    if (arg.get(index) instanceof ReferenceTerm) {
        return db.resolveReference((ReferenceTerm) arg.get(index));
    } else {
        return arg.get(index);
    }
}

private Term applySubstitutions(Term res_arg, Term processed_op, int i) {
    if (!this.selfStack.isEmpty()) {
        if (!processed_op.equals(Uri.TYPE)) {
            res_arg = res_arg.substitute(this.selfStack.peek());
        } else if (i == 1) {
            res_arg = res_arg.substitute(this.selfStack.peek());
        }
    }
    return res_arg;
}

private Term handleSelfStackForTypeFunction(Term res_arg, Term processed_op, int i, LockableList resolvedArguments) {
    if (processed_op.equals(Uri.TYPE) && i == 2) {
        Substitution s = new Substitution();
        s.add(SELF, resolvedArguments.get(0));
        s.add(SELF_ALT, resolvedArguments.get(0));
        res_arg = res_arg.substitute(s);
        selfStack.push(s);
    }
    return res_arg;
}

private Term createProcessedArguments(LockableList resolvedArguments) {
    if (resolvedArguments.size() == 1) {
        return resolvedArguments.get(0);
    } else {
        return Term.tuple(resolvedArguments);
    }
}

private Term executeFunction(Function f, Term processedArgs, Term operator) {
    try {
        if (verbosity >= 1) {
            Logger.msg("EVAL", "Calling: " + operator + " with " + processedArgs);
        }
        return f.apply(processedArgs);
    } catch (Exception e) {
        handleFunctionExecutionError(e, operator, processedArgs);
        return null;
    } catch (Error e) {
        handleFunctionExecutionError(e, operator, processedArgs);
        return null;
    }
}

private void handleFunctionExecutionError(Exception e, Term operator, Term processedArgs) {
    System.err.println("Operator: " + Logger.prettyPrint(operator, 1));
    System.err.println("Arguments: " + Logger.prettyPrint(processedArgs, 1));
    e.printStackTrace();
    System.exit(0);
}

private void handleFunctionExecutionError(Error e, Term operator, Term processedArgs) {
    System.err.println("Operator: " + Logger.prettyPrint(operator, 1));
    System.err.println("Arguments: " + Logger.prettyPrint(processedArgs, 1));
    e.printStackTrace();
    System.exit(0);
}

private void logCollectionProcessing(String type, Term arg) {
    if (verbosity >= 2) {
        Logger.msg("EVAL", type + ": " + arg.toString().substring(0, Math.min(30, arg.toString().length())));
        Logger.incDepth();
        Logger.msg("EVAL", "Argument", arg.toString());
        Logger.msg("EVAL", "Recursive Eval");
        Logger.incDepth();
    }
}

private void logKeyValueProcessing(Term arg) {
    if (verbosity >= 2) {
        Logger.msg("EVAL", "Key Value Term: " + arg.toString().substring(0, Math.min(30, arg.toString().length())));
        Logger.incDepth();
        Logger.msg("EVAL", "Argument", arg.toString());
        Logger.msg("EVAL", "Recursive Eval");
        Logger.incDepth();
    }
}

private void logReferenceProcessing(Term arg) {
    if (verbosity >= 2) {
        Logger.msg("EVAL", "Reference: " + arg.toString().substring(0, Math.min(30, arg.toString().length())));
        Logger.incDepth();
        Logger.msg("EVAL", "Argument", arg.toString());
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

private void logFunctionProcessing(Term operator, Term arg) {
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