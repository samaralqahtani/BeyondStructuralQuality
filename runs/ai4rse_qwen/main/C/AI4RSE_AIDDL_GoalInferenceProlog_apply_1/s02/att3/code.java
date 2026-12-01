public Term apply(Term args) {
    SetTerm g = args.get(PlanningTerm.Goal).asSet();
    SetTerm Q = args.get(Term.sym("query")).asSet();
    Term KB = args.get(Term.sym("kb"));
    
    SetTerm new_goals = g;
    boolean sat = true;
    Set<Term> inferredGoals = new HashSet<>();
    
    for (Term q : Q) {
        if (verbose >= 1) {
            Logger.msg(name, "Query: " + q);
            Logger.incDepth();
        }
        
        QueryResult queryResult = processQuery(q, KB);
        sat &= queryResult.isReachable();
        
        if (verbose >= 1) {
            Logger.decDepth();
            if (queryResult.isReachable()) {
                Logger.msg(name, "Usable goal: " + queryResult.getResult());
            }
        }
        
        if (queryResult.isReachable() && queryResult.getResult() != null) {
            inferredGoals.add(queryResult.getResult());
            new_goals = (SetTerm) new_goals.remove(queryResult.getOriginalGoal()).add(queryResult.getResult());
        }
        
        if (!queryResult.isReachable()) {
            break;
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

private QueryResult processQuery(Term q, Term KB) {
    Term goal = q.get(0);
    Term sig = q.get(1);
    
    boolean isKeyValuePair = (goal instanceof KeyValueTerm);
    TupleTerm t_goal = isKeyValuePair ? goal.getKey().asTuple() : goal.asTuple();
    TupleTerm t_sig = isKeyValuePair ? sig.getKey().asTuple() : sig.asTuple();
    
    List<Term> tuple_result = new ArrayList<>();
    
    // Process tuple elements
    for (int i = 0; i < t_goal.size(); i++) {
        Term r = infer(t_goal.get(i), t_sig.get(i), KB);
        if (r != null) {
            tuple_result.add(r);
        } else {
            if (verbose >= 1) Logger.msg(name, "Goal unreachable: " + goal);
            return new QueryResult(false, null, goal);
        }
    }
    
    Term result = buildResult(tuple_result, goal, sig, KB, isKeyValuePair);
    if (result == null) {
        return new QueryResult(false, null, goal);
    }
    
    return new QueryResult(true, result, goal);
}

private Term buildResult(List<Term> tuple_result, Term goal, Term sig, Term KB, boolean isKeyValuePair) {
    if (isKeyValuePair) {
        Term r = infer(goal.getValue(), sig.getValue(), KB);
        if (r != null) {
            return Term.keyVal(Term.tuple(tuple_result), r);
        } else {
            if (verbose >= 1) Logger.msg(name, "Goal unreachable: " + goal);
            return null;
        }
    } else {
        return Term.tuple(tuple_result);
    }
}

private static class QueryResult {
    private final boolean reachable;
    private final Term result;
    private final Term originalGoal;
    
    QueryResult(boolean reachable, Term result, Term originalGoal) {
        this.reachable = reachable;
        this.result = result;
        this.originalGoal = originalGoal;
    }
    
    boolean isReachable() {
        return reachable;
    }
    
    Term getResult() {
        return result;
    }
    
    Term getOriginalGoal() {
        return originalGoal;
    }
}