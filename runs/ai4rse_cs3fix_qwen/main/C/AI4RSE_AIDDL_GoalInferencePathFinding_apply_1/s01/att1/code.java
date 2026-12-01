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
        if (!queryResult.isReachable()) {
            if (verbose >= 1) Logger.msg(name, "Goal unreachable: " + queryResult.getOriginalGoal());
            sat = false;
            if (verbose >= 1) Logger.decDepth();
            break;
        }
        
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
    for (int i = 0; i < t_goal.size(); i++) {
        Term inferred = infer(t_goal.get(i), t_sig.get(i), ontology);
        if (inferred == null) {
            return new QueryResult(false, goal, null);
        }
        tupleResult.add(inferred);
    }
    
    if (isKeyValuePair) {
        Term valueResult = infer(goal.getValue(), sig.getValue(), ontology);
        if (valueResult == null) {
            return new QueryResult(false, goal, null);
        }
        tupleResult.add(valueResult);
        return new QueryResult(true, goal, Term.keyVal(Term.tuple(tupleResult.subList(0, tupleResult.size() - 1)), valueResult));
    } else {
        return new QueryResult(true, goal, Term.tuple(tupleResult));
    }
}

private static class QueryResult {
    private final boolean reachable;
    private final Term originalGoal;
    private final Term result;
    
    public QueryResult(boolean reachable, Term originalGoal, Term result) {
        this.reachable = reachable;
        this.originalGoal = originalGoal;
        this.result = result;
    }
    
    public boolean isReachable() { return reachable; }
    public Term getOriginalGoal() { return originalGoal; }
    public Term getResult() { return result; }
}