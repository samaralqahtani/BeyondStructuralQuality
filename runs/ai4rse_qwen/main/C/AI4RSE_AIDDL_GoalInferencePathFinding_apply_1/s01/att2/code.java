public Term apply(Term args) {
    SetTerm g = args.get(PlanningTerm.Goal).asSet();
    SetTerm Q = args.get(Term.sym("query")).asSet();
    TupleTerm O = args.get(Term.sym("ontology")).asTuple();
    
    SetTerm new_goals = g;
    boolean sat = true;
    Set<Term> inferredGoals = new HashSet<>();
    
    for (Term q : Q) {
        if (verbose >= 1) {
            Logger.msg(this.name, "Query: " + q);
            Logger.incDepth();
        }
        
        QueryProcessingResult result = processQuery(q, O);
        sat = sat && result.satisfiable;
        
        if (verbose >= 1) {
            Logger.decDepth();
            Logger.msg(this.name, "Usable goal: " + result.inferredGoal);
        }
        
        if (result.inferredGoal != null) {
            inferredGoals.add(result.inferredGoal);
            new_goals = (SetTerm) new_goals.remove(result.originalGoal).add(result.inferredGoal);
        }
    }
    
    if (verbose >= 1) {
        Logger.msg(this.name, "New set of goals: " + new_goals);
    }
    
    LockableList rList = new LockableList();
    rList.add(Term.keyVal(LogicTerm.SAT, Term.bool(sat)));
    rList.add(Term.keyVal(PlanningTerm.Goal, new_goals));
    return Term.list(rList);
}

private QueryProcessingResult processQuery(Term q, TupleTerm ontology) {
    Term goal = q.get(0);
    Term sig = q.get(1);
    
    boolean isKeyValuePair = (goal instanceof KeyValueTerm);
    TupleTerm t_goal = isKeyValuePair ? goal.getKey().asTuple() : goal.asTuple();
    TupleTerm t_sig = isKeyValuePair ? sig.getKey().asTuple() : sig.asTuple();
    
    List<Term> tupleResult = new ArrayList<>();
    boolean goalReachable = true;
    
    // Process each element in the goal tuple
    for (int i = 0; i < t_goal.size(); i++) {
        Term inferred = infer(t_goal.get(i), t_sig.get(i), ontology);
        if (inferred != null) {
            tupleResult.add(inferred);
        } else {
            logUnreachableGoal(goal);
            return new QueryProcessingResult(false, null, goal);
        }
    }
    
    // Handle key-value pair value if applicable
    if (isKeyValuePair) {
        Term valueResult = infer(goal.getValue(), sig.getValue(), ontology);
        if (valueResult != null) {
            Term keyValueResult = Term.keyVal(Term.tuple(tupleResult), valueResult);
            tupleResult.add(valueResult);
            return new QueryProcessingResult(true, keyValueResult, goal);
        } else {
            logUnreachableGoal(goal);
            return new QueryProcessingResult(false, null, goal);
        }
    } else {
        return new QueryProcessingResult(true, Term.tuple(tupleResult), goal);
    }
}

private void logUnreachableGoal(Term goal) {
    if (verbose >= 1) {
        Logger.msg(this.name, "Goal unreachable: " + goal);
    }
}

private static class QueryProcessingResult {
    final boolean satisfiable;
    final Term inferredGoal;
    final Term originalGoal;
    
    QueryProcessingResult(boolean satisfiable, Term inferredGoal, Term originalGoal) {
        this.satisfiable = satisfiable;
        this.inferredGoal = inferredGoal;
        this.originalGoal = originalGoal;
    }
}