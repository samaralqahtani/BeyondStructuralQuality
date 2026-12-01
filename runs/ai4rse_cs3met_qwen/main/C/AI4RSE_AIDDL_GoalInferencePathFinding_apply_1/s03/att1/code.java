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
        
        QueryResult result = processQuery(q, O);
        if (!result.isReachable()) {
            if (verbose >= 1) Logger.msg(name, "Goal unreachable: " + result.getGoal());
            sat = false;
            if (verbose >= 1) Logger.decDepth();
            break;
        }
        
        if (verbose >= 1) {
            Logger.decDepth();
            Logger.msg(name, "Usable goal: " + result.getResult());
        }
        
        if (result.getResult() != null) {
            inferredGoals.add(result.getResult());
            new_goals = (SetTerm) new_goals.remove(result.getGoal()).add(result.getResult());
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
            return new QueryResult(goal, false, null);
        }
        tupleResult.add(inferred);
    }
    
    if (isKeyValuePair) {
        Term inferred = infer(goal.getValue(), sig.getValue(), ontology);
        if (inferred == null) {
            return new QueryResult(goal, false, null);
        }
        tupleResult.add(inferred);
        return new QueryResult(goal, true, Term.keyVal(Term.tuple(tupleResult.subList(0, tupleResult.size() - 1)), inferred));
    } else {
        return new QueryResult(goal, true, Term.tuple(tupleResult));
    }
}

private static class QueryResult {
    private final Term goal;
    private final boolean reachable;
    private final Term result;
    
    QueryResult(Term goal, boolean reachable, Term result) {
        this.goal = goal;
        this.reachable = reachable;
        this.result = result;
    }
    
    public Term getGoal() { return goal; }
    public boolean isReachable() { return reachable; }
    public Term getResult() { return result; }
}