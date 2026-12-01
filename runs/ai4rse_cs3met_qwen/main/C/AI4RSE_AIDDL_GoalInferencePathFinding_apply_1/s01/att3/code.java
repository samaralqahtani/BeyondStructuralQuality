public Term apply(Term args) {
    SetTerm g = args.get(PlanningTerm.Goal).asSet();
    SetTerm Q = args.get(Term.sym("query")).asSet();
    TupleTerm O = args.get(Term.sym("ontology")).asTuple();
    
    SetTerm new_goals = g;
    boolean sat = true;
    Set<Term> inferredGoals = new HashSet<>();
    
    for (Term q : Q) {
        QueryResult result = processQuery(q, O);
        
        if (!result.isSuccess()) {
            sat = false;
            break;
        }
        
        logProcessedGoal(result.getProcessedGoal());
        
        if (result.getProcessedGoal() != null) {
            inferredGoals.add(result.getProcessedGoal());
            new_goals = (SetTerm) new_goals.remove(result.getOriginalGoal()).add(result.getProcessedGoal());
        }
    }
    
    logFinalGoals(new_goals);
    return createResponse(sat, new_goals);
}

private QueryResult processQuery(Term query, TupleTerm ontology) {
    logQueryStart(query);
    
    Term goal = query.get(0);
    Term sig = query.get(1);
    
    boolean isKeyValuePair = (goal instanceof KeyValueTerm);
    TupleTerm tGoal = isKeyValuePair ? goal.getKey().asTuple() : goal.asTuple();
    TupleTerm tSig = isKeyValuePair ? sig.getKey().asTuple() : sig.asTuple();
    
    List<Term> tupleResult = new ArrayList<>();
    
    // Process each element in the tuple
    for (int i = 0; i < tGoal.size(); i++) {
        Term inferred = infer(tGoal.get(i), tSig.get(i), ontology);
        if (inferred == null) {
            logUnreachableGoal(goal);
            return QueryResult.failure(goal);
        }
        tupleResult.add(inferred);
    }
    
    // Handle key-value pair if applicable
    if (isKeyValuePair) {
        Term inferred = infer(goal.getValue(), sig.getValue(), ontology);
        if (inferred == null) {
            logUnreachableGoal(goal);
            return QueryResult.failure(goal);
        }
        tupleResult.add(inferred);
        return QueryResult.success(goal, Term.keyVal(Term.tuple(tupleResult)));
    } else {
        return QueryResult.success(goal, Term.tuple(tupleResult));
    }
}

private void logQueryStart(Term query) {
    if (verbose >= 1) {
        Logger.msg(name, "Query: " + query);
        Logger.incDepth();
    }
}

private void logUnreachableGoal(Term goal) {
    if (verbose >= 1) {
        Logger.msg(name, "Goal unreachable: " + goal);
    }
}

private void logProcessedGoal(Term processedGoal) {
    if (verbose >= 1) {
        Logger.decDepth();
        Logger.msg(name, "Usable goal: " + processedGoal);
    }
}

private void logFinalGoals(SetTerm newGoals) {
    if (verbose >= 1) {
        Logger.msg(name, "New set of goals: " + newGoals);
    }
}

private Term createResponse(boolean sat, SetTerm newGoals) {
    LockableList rList = new LockableList();
    rList.add(Term.keyVal(LogicTerm.SAT, Term.bool(sat)));
    rList.add(Term.keyVal(PlanningTerm.Goal, newGoals));
    return Term.list(rList);
}

private static class QueryResult {
    private final Term originalGoal;
    private final Term processedGoal;
    private final boolean success;
    
    private QueryResult(Term originalGoal, Term processedGoal, boolean success) {
        this.originalGoal = originalGoal;
        this.processedGoal = processedGoal;
        this.success = success;
    }
    
    static QueryResult success(Term originalGoal, Term processedGoal) {
        return new QueryResult(originalGoal, processedGoal, true);
    }
    
    static QueryResult failure(Term originalGoal) {
        return new QueryResult(originalGoal, null, false);
    }
    
    Term getOriginalGoal() { return originalGoal; }
    Term getProcessedGoal() { return processedGoal; }
    boolean isSuccess() { return success; }
}