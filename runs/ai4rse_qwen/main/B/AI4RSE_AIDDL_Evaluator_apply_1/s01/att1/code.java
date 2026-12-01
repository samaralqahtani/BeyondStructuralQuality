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

    if (verbosity > 0) {
        logEvaluationEnd(result);
    }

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

private void logEvaluationEnd(Term result) {
    String tail = "";
    if (verbosity >= 2) {
        Logger.decDepth();
        Logger.msg("EVAL", "Result " + result.toString() + " // " + tail, result.toString());
        Logger.decDepth();
    } else {
        Logger.decDepth();
        Logger.msg("EVAL", result.toString() + " // " + tail);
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
        return processListTerm((ListTerm) arg);
    } else if (arg instanceof SetTerm) {
        return processSetTerm((SetTerm) arg);
    } else if (arg instanceof KeyValueTerm) {
        return processKeyValueTerm((KeyValueTerm) arg);
    } else if (arg instanceof ReferenceTerm) {
        return processReferenceTerm((ReferenceTerm) arg);
    } else {
        return processFunctionReference(arg);
    }
}

private Term processListTerm(ListTerm arg) {
    if (verbosity >= 2) {
        logCollectionProcessing("List", arg);
    }

    LockableList newCol = new LockableList();
    for (Term t : arg.asList()) {
        newCol.add(this.apply(t));
    }
    return Term.list(newCol);
}

private Term processSetTerm(SetTerm arg) {
    if (verbosity >= 2) {
        logCollectionProcessing("Set", arg);
    }

    LockableSet newCol = new LockableSet();
    for (Term t : arg.asSet()) {
        newCol.add(this.apply(t));
    }
    return Term.set(newCol);
}

private Term processKeyValueTerm(KeyValueTerm arg) {
    if (verbosity >= 2) {
        Logger.msg("EVAL", "Key Value Term: " + arg.toString().substring(0, Math.min(30, arg.toString().length())));
        Logger.incDepth();
        Logger.msg("EVAL", "Argument", arg.toString());
        Logger.msg("EVAL", "Recursive Eval");
        Logger.incDepth();
    }
    return Term.keyVal(this.apply(arg.getKey()), this.apply(arg.getValue()));
}

private Term processReferenceTerm(ReferenceTerm arg) {
    if (verbosity >= 2) {
        Logger.msg("EVAL", "Reference: " + arg.toString().substring(0, Math.min(30, arg.toString().length())));
        Logger.incDepth();
        Logger.msg("EVAL", "Argument", arg.toString());
        Logger.msg("EVAL", "Recursive Eval");
        Logger.incDepth();
    }
    if (this.follow_reference) {
        return this.apply(db.resolveReference(arg));
    } else {
        return db.resolveReference(arg);
    }
}

private Term processFunctionReference(Term arg) {
    if (verbosity >= 2) {
        Logger.msg("EVAL", "Function Reference: " + arg.toString());
        Logger.incDepth();
        Logger.incDepth();
    }
    return arg;
}

private void logCollectionProcessing(String type, Term arg) {
    Logger.msg("EVAL", type + ": " + arg.toString().substring(0, Math.min(30, arg.toString().length())));
    Logger.incDepth();
    Logger.msg("EVAL", "Argument", arg.toString());
    Logger.msg("EVAL", "Recursive Eval");
    Logger.incDepth();
}

private Term processTupleTerm(Term arg) {
    Term operator = arg.get(0);
    operator = resolveOperator(operator);

    String tail = logFunctionProcessing(arg, operator);

    LockableList resolvedArguments = new LockableList(LockableList.ListType.ArrayList, MapType.LinkedHashMap);
    boolean doPop = false;

    Term processed_op = this.apply(operator);
    if (!fReg.hasFunction(processed_op)) {
        resolvedArguments.add(processed_op);
    }

    Function f = fReg.getFunctionOrDefault(processed_op, identity);
    doPop = processFunctionArguments(arg, resolvedArguments, processed_op, f);

    Term processedArgs = createProcessedArgs(resolvedArguments);

    Term result = executeFunction(f, processed_op, processedArgs);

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

private String logFunctionProcessing(Term arg, Term operator) {
    String tail = "";
    if (verbosity > 0) {
        tail = operator.toString();
        if (verbosity >= 2) {
            Logger.msg("EVAL", "Function: " + arg.toString().substring(0, Math.min(30, arg.toString().length())));
            Logger.incDepth();
            Logger.msg("EVAL", "Argument", Logger.prettyPrint(arg, 0));
            Logger.msg("EVAL", "Recursive Eval");
            Logger.incDepth();
        }
    }
    return tail;
}

private boolean processFunctionArguments(Term arg, LockableList resolvedArguments, Term processed_op, Function f) {
    boolean doPop = false;
    for (int i = 1; i < arg.size(); i++) {
        if (!(f instanceof LazyFunction)) {
            Term res_arg = resolveArgumentIfNeeded(arg, i);
            res_arg = substituteSelfStack(processed_op, res_arg, i);
            
            if (processed_op.equals(Uri.TYPE) && i == 2) {
                doPop = handleTypeUriSpecialCase(resolvedArguments, res_arg);
            }
            
            res_arg = this.apply(res_arg);
            resolvedArguments.add(res_arg);
        } else {
            resolvedArguments.add(arg.get(i));
        }
    }
    return doPop;
}

private Term resolveArgumentIfNeeded(Term arg, int index) {
    Term argument = arg.get(index);
    if (argument instanceof ReferenceTerm) {
        return db.resolveReference((ReferenceTerm) argument);
    } else {
        return argument;
    }
}

private Term substituteSelfStack(Term processed_op, Term res_arg, int index) {
    if (!this.selfStack.isEmpty()) {
        if (!processed_op.equals(Uri.TYPE)) {
            res_arg = res_arg.substitute(this.selfStack.peek());
        } else if (index == 1) {
            res_arg = res_arg.substitute(this.selfStack.peek());
        }
    }
    return res_arg;
}

private boolean handleTypeUriSpecialCase(LockableList resolvedArguments, Term res_arg) {
    Substitution s = new Substitution();
    s.add(SELF, resolvedArguments.get(0));
    s.add(SELF_ALT, resolvedArguments.get(0));
    res_arg = res_arg.substitute(s);
    selfStack.push(s);
    return true;
}

private Term createProcessedArgs(LockableList resolvedArguments) {
    if (resolvedArguments.size() == 1) {
        return resolvedArguments.get(0);
    } else {
        return Term.tuple(resolvedArguments);
    }
}

private Term executeFunction(Function f, Term operator, Term processedArgs) {
    try {
        if (verbosity >= 1) {
            Logger.msg("EVAL", "Calling: " + operator + "  with " + processedArgs);
        }
        return f.apply(processedArgs);
    } catch (Exception e) {
        handleError(operator, processedArgs, e);
        return null;
    } catch (Error e) {
        handleError(operator, processedArgs, e);
        return null;
    }
}

private void handleError(Term operator, Term processedArgs, Throwable e) {
    System.err.println("Operator: " + Logger.prettyPrint(operator, 1));
    System.err.println("Arguments: " + Logger.prettyPrint(processedArgs, 1));
    e.printStackTrace();
    System.exit(0);
}