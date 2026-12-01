public Term apply(Term arg) {
    if (!this.evaluatable(arg)) {
        return arg;
    }

    recursion_depth++;
    updateCallCounter();
    
    if (verbosity == 1) {
        Logger.msg("EVAL", arg.toString());
        Logger.incDepth();
    }

    Term result = processTerm(arg);
    
    logResult(result, arg);
    recursion_depth--;
    
    return result;
}

private void updateCallCounter() {
    call_counter.putIfAbsent(recursion_depth, 0);
    Integer current = call_counter.get(recursion_depth);
    call_counter.put(recursion_depth, current + 1);
    if (recursion_depth > max_recursion_depth) {
        max_recursion_depth = recursion_depth;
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
    logCollectionProcessing("Key Value Term", arg);
    return Term.keyVal(this.apply(arg.getKey()), this.apply(arg.getValue()));
}

private Term processReferenceTerm(Term arg) {
    logCollectionProcessing("Reference", arg);
    if (this.follow_reference) {
        return this.apply(db.resolveReference((ReferenceTerm) arg));
    } else {
        return db.resolveReference((ReferenceTerm) arg);
    }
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

private void logFunctionReference(Term arg) {
    if (verbosity >= 2) {
        Logger.msg("EVAL", "Function Reference: " + arg.toString());
        Logger.incDepth();
        Logger.incDepth();
    }
}

private Term processTupleTerm(Term arg) {
    boolean doPop = false;
    Term operator = arg.get(0);
    operator = resolveOperator(operator);
    
    String tail = logTupleProcessing(operator, arg);
    
    LockableList resolvedArguments = new LockableList(LockableList.ListType.ArrayList, MapType.LinkedHashMap);
    
    Term processed_op = this.apply(operator);
    Function f = prepareFunction(processed_op, resolvedArguments);
    
    processArguments(arg, processed_op, resolvedArguments, f);
    
    Term processedArgs = createProcessedArgs(resolvedArguments);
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

private String logTupleProcessing(Term operator, Term arg) {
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

private Function prepareFunction(Term processed_op, LockableList resolvedArguments) {
    if (!fReg.hasFunction(processed_op)) {
        resolvedArguments.add(processed_op);
    }
    return fReg.getFunctionOrDefault(processed_op, identity);
}

private void processArguments(Term arg, Term processed_op, LockableList resolvedArguments, Function f) {
    for (int i = 1; i < arg.size(); i++) {
        if (!(f instanceof LazyFunction)) {
            Term res_arg = resolveArgumentIfNeeded(arg, i);
            res_arg = substituteSelfStack(processed_op, res_arg, i);
            res_arg = handleTypeSpecialCase(processed_op, resolvedArguments, res_arg, i);
            res_arg = this.apply(res_arg);
            resolvedArguments.add(res_arg);
        } else {
            resolvedArguments.add(arg.get(i));
        }
    }
}

private Term resolveArgumentIfNeeded(Term arg, int index) {
    if (arg.get(index) instanceof ReferenceTerm)
        return db.resolveReference((ReferenceTerm) arg.get(index));
    else
        return arg.get(index);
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

private Term handleTypeSpecialCase(Term processed_op, LockableList resolvedArguments, Term res_arg, int i) {
    if (processed_op.equals(Uri.TYPE) && i == 2) {
        Substitution s = new Substitution();
        s.add(SELF, resolvedArguments.get(0));
        s.add(SELF_ALT, resolvedArguments.get(0));
        res_arg = res_arg.substitute(s);
        selfStack.push(s);
    }
    return res_arg;
}

private Term createProcessedArgs(LockableList resolvedArguments) {
    if (resolvedArguments.size() == 1) {
        return resolvedArguments.get(0);
    } else {
        return Term.tuple(resolvedArguments);
    }
}

private Term executeFunction(Function f, Term processedArgs, Term operator) {
    try {
        if (verbosity >= 1) {
            Logger.msg("EVAL", "Calling: " + operator + "  with " + processedArgs);
        }
        return f.apply(processedArgs);
    } catch (Exception e) {
        handleError(e, operator, processedArgs);
        return null;
    } catch (Error e) {
        handleError(e, operator, processedArgs);
        return null;
    }
}

private void handleError(Throwable e, Term operator, Term processedArgs) {
    System.err.println("Operator: " + Logger.prettyPrint(operator, 1));
    System.err.println("Arguments: " + Logger.prettyPrint(processedArgs, 1));
    e.printStackTrace();
    System.exit(0);
}

private void logResult(Term result, Term arg) {
    if (verbosity > 0) {
        if (verbosity >= 2) {
            Logger.decDepth();
            Logger.msg("EVAL", "Result " + result.toString() + " // " + getTailForLogging(arg), result.toString());
            Logger.decDepth();
        } else {
            Logger.decDepth();
            Logger.msg("EVAL", result.toString() + " // " + getTailForLogging(arg));
        }
    }
}

private String getTailForLogging(Term arg) {
    if (!(arg instanceof TupleTerm) || arg.size() == 0) {
        return "";
    }
    Term operator = arg.get(0);
    if (operator instanceof ReferenceTerm) {
        if (operator.asRef().getRefTarget() instanceof SymbolicTerm) {
            SymbolicTerm uri = operator.asRef().convert2uri();
            if (fReg.getFunction(uri) != null) {
                return uri.toString();
            } else {
                return db.resolveReference((ReferenceTerm) operator).toString();
            }
        } else {
            return db.resolveReference((ReferenceTerm) operator).toString();
        }
    }
    return operator.toString();
}