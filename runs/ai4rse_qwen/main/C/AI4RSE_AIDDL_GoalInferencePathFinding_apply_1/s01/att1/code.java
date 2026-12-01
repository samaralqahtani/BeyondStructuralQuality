public Term apply(Term args) {
    SetTerm g = args.get(PlanningTerm.Goal).asSet();
    SetTerm Q = args.get(Term.sym("query")).asSet();
    TupleTerm O = args.get(Term.sym("ontology")).asTuple();
    
    SetTerm new_goals = g;
    boolean sat = true;
    Set<Term> inferredGoals = new HashSet<>();
    
    for (Term q : Q) {
        if (verbose >= 1) {
            Logger.msg(name, "Query: " + q);
            Logger.incDepth();
        }
        
        QueryResult queryResult = processQuery(q, O);
        sat = sat && queryResult.isSatisfiable();
        
        if (verbose >= 1) {
            Logger.decDepth();
            Logger.msg(name, "Usable goal: " + queryResult.getResult());
        }
        
        if (queryResult.getResult() != null) {
            inferredGoals.add(queryResult.getResult());
            new_goals = (SetTerm) new_goals.remove(queryResult.getOriginalGoal()).add(queryResult.getResult());
        }
    }
    
    if (verbose >= 1) {
        Logger.msg(name, "New set of goals: " + new_goals);
    }
    
    LockableList rList = new LockableList();
    rList.add(Term.keyVal(LogicTerm.SAT, Term.bool(sat)));
    rList.add(Term.keyVal(PlanningTerm.Goal, new_goals));
    return Term.list(rList);
}

private QueryResult processQuery(Term q, TupleTerm ontology) {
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
            return new QueryResult(false, null, goal);
        }
    }
    
    // Handle key-value pair value if applicable
    if (isKeyValuePair) {
        Term valueResult = infer(goal.getValue(), sig.getValue(), ontology);
        if (valueResult != null) {
            Term keyValueResult = Term.keyVal(Term.tuple(tupleResult), valueResult);
            tupleResult.add(valueResult);
            return new QueryResult(true, keyValueResult, goal);
        } else {
            logUnreachableGoal(goal);
            return new QueryResult(false, null, goal);
        }
    } else {
        return new QueryResult(true, Term.tuple(tupleResult), goal);
    }
}

private void logUnreachableGoal(Term goal) {
    if (verbose >= 1) {
        Logger.msg(name, "Goal unreachable: " + goal);
    }
}

private static class QueryResult {
    private final boolean satisfiable;
    private final Term result;
    private final Term originalGoal;
    
    public QueryResult(boolean satisfiable, Term result, Term originalGoal) {
        this.satisfiable = satisfiable;
        this.result = result;
        this.originalGoal = originalGoal;
    }
    
    public boolean isSatisfiable() { return satisfiable; }
    public Term getResult() { return result; }
    public Term getOriginalGoal() { return originalGoal; }
}