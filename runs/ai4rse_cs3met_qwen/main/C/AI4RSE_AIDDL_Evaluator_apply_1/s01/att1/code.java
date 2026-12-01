public Term apply(Term arg) {
    if (!this.evaluatable(arg)) {
        return arg;
    }

    recursion_depth++;
    updateCallCounter();
    updateMaxRecursionDepth();

    if (verbosity == 1) {
        Logger.msg("EVAL", arg.toString());
        Logger.incDepth();
    }

    Term result = evaluateTerm(arg);
    
    logResult(result, arg);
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

private Term evaluateTerm(Term arg) {
    if (!(arg instanceof TupleTerm) || arg.size() == 0) {
        return evaluateNonTupleTerm(arg);
    } else {
        return evaluateTupleTerm(arg);
    }
}

private Term evaluateNonTupleTerm(Term arg) {
    if (arg instanceof ListTerm) {
        return evaluateListTerm(arg);
    } else if (arg instanceof SetTerm) {
        return evaluateSetTerm(arg);
    } else if (arg instanceof KeyValueTerm) {
        return evaluateKeyValueTerm(arg);
    } else if (arg instanceof ReferenceTerm) {
        return evaluateReferenceTerm(arg);
    } else {
        logFunctionReference(arg);
        return arg;
    }
}

private Term evaluateListTerm(Term arg) {
    logEvaluation("List", arg);
    
    LockableList newCol = new LockableList();
    for (Term t : arg.asList()) {
        newCol.add(this.apply(t));
    }
    return Term.list(newCol);
}

private Term evaluateSetTerm(Term arg) {
    logEvaluation("Set", arg);
    
    LockableSet newCol = new LockableSet();
    for (Term t : arg.asSet()) {
        newCol.add(this.apply(t));
    }
    return Term.set(newCol);
}

private Term evaluateKeyValueTerm(Term arg) {
    logEvaluation("Key Value Term", arg);
    return Term.keyVal(this.apply(arg.getKey()), this.apply(arg.getValue()));
}

private Term evaluateReferenceTerm(Term arg) {
    logEvaluation("Reference", arg);
    
    if (this.follow_reference) {
        return this.apply(db.resolveReference((ReferenceTerm) arg));
    } else {
        return db.resolveReference((ReferenceTerm) arg);
    }
}

private void logEvaluation(String type, Term arg) {
    if (verbosity >= 2) {
        Logger.msg("EVAL", type + ": " + arg.toString().substring(0, Math.min(30, arg.toString().length())));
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

private Term evaluateTupleTerm(Term arg) {
    String tail = "";
    boolean doPop = false;
    Term operator = arg.get(0);

    operator = resolveOperator(operator);
    
    if (verbosity > 0) {
        tail = operator.toString();
        logFunctionEvaluation(arg);
    }

    LockableList resolvedArguments = new LockableList(LockableList.ListType.ArrayList, MapType.LinkedHashMap);
    
    Term processed_op = this.apply(operator);
    Function f = prepareFunction(processed_op, resolvedArguments);
    
    processArguments(arg, processed_op, f, resolvedArguments, doPop);
    
    Term processedArgs = createProcessedArguments(resolvedArguments);
    
    try {
        if (verbosity >= 1) {
            Logger.msg("EVAL", "Calling: " + operator + "  with " + processedArgs);
        }
        Term result = f.apply(processedArgs);
        if (doPop) selfStack.pop();
        return result;
    } catch (Exception e) {
        handleEvaluationException(operator, processedArgs, e);
        return null; // This line will never be reached due to System.exit(0)
    } catch (Error e) {
        handleError(operator, processedArgs, e);
        return null; // This line will never be reached due to System.exit(0)
    }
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

private void logFunctionEvaluation(Term arg) {
    if (verbosity >= 2) {
        Logger.msg("EVAL", "Function: " + arg.toString().substring(0, Math.min(30, arg.toString().length())));
        Logger.incDepth();
        Logger.msg("EVAL", "Argument", Logger.prettyPrint(arg, 0));
        Logger.msg("EVAL", "Recursive Eval");
        Logger.incDepth();
    }
}

private Function prepareFunction(Term processed_op, LockableList resolvedArguments) {
    if (!fReg.hasFunction(processed_op)) {
        resolvedArguments.add(processed_op);
    }
    return fReg.getFunctionOrDefault(processed_op, identity);
}

private void processArguments(Term arg, Term processed_op, Function f, 
                              LockableList resolvedArguments, boolean doPop) {
    for (int i = 1; i < arg.size(); i++) {
        if (!(f instanceof LazyFunction)) {
            Term res_arg = resolveArgumentIfNeeded(arg, i);
            res_arg = substituteSelfStack(processed_op, res_arg, i);
            
            if (shouldPushSelfStack(processed_op, i)) {
                doPop = pushSelfStack(resolvedArguments, res_arg);
            }
            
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

private Term substituteSelfStack(Term processed_op, Term res_arg, int i) {
    if (!this.selfStack.isEmpty()) {
        if (!processed_op.equals(Uri.TYPE)) {
            res_arg = res_arg.substitute(this.selfStack.peek());
        } else if (i == 1) {
            res_arg = res_arg.substitute(this.selfStack.peek());
        }
    }
    return res_arg;
}

private boolean shouldPushSelfStack(Term processed_op, int i) {
    return processed_op.equals(Uri.TYPE) && i == 2;
}

private boolean pushSelfStack(LockableList resolvedArguments, Term res_arg) {
    Substitution s = new Substitution();
    s.add(SELF, resolvedArguments.get(0));
    s.add(SELF_ALT, resolvedArguments.get(0));
    res_arg = res_arg.substitute(s);
    selfStack.push(s);
    return true;
}

private Term createProcessedArguments(LockableList resolvedArguments) {
    if (resolvedArguments.size() == 1) {
        return resolvedArguments.get(0);
    } else {
        return Term.tuple(resolvedArguments);
    }
}

private void handleEvaluationException(Term operator, Term processedArgs, Exception e) {
    System.err.println("Operator: " + Logger.prettyPrint(operator, 1));
    System.err.println("Arguments: " + Logger.prettyPrint(processedArgs, 1));
    e.printStackTrace();
    System.exit(0);
}

private void handleError(Term operator, Term processedArgs, Error e) {
    System.err.println("Operator: " + Logger.prettyPrint(operator, 1));
    System.err.println("Arguments: " + Logger.prettyPrint(processedArgs, 1));
    e.printStackTrace();
    System.exit(0);
}

private void logResult(Term result, Term arg) {
    if (verbosity > 0) {
        if (verbosity >= 2) {
            Logger.decDepth();
            Logger.msg("EVAL", "Result " + result.toString() + " // " + getOperatorName(arg), result.toString());
            Logger.decDepth();
        } else {
            Logger.decDepth();
            Logger.msg("EVAL", result.toString() + " // " + getOperatorName(arg));
        }
    }
}

private String getOperatorName(Term arg) {
    if (arg instanceof TupleTerm && arg.size() > 0) {
        return arg.get(0).toString();
    }
    return "";
}