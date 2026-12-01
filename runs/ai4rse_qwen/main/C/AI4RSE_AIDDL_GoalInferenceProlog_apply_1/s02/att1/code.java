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
        
        QueryResult result = processQuery(q, KB);
        
        if (!result.goalReachable) {
            if (verbose >= 1) Logger.msg(name, "Goal unreachable: " + result.originalGoal);
            sat = false;
            if (verbose >= 1) Logger.decDepth();
            break;
        }
        
        if (verbose >= 1) {
            Logger.decDepth();
            Logger.msg(name, "Usable goal: " + result.resultTerm);
        }
        
        if (result.resultTerm != null) {
            inferredGoals.add(result.resultTerm);
            new_goals = (SetTerm) new_goals.remove(result.originalGoal).add(result.resultTerm);
        }
        
        if (verbose >= 1) Logger.decDepth();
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
        if (r == null) {
            return new QueryResult(false, goal, null);
        }
        tuple_result.add(r);
    }
    
    // Handle key-value pair value if applicable
    if (isKeyValuePair) {
        Term r = infer(goal.getValue(), sig.getValue(), KB);
        if (r == null) {
            return new QueryResult(false, goal, null);
        }
        tuple_result.add(r);
        return new QueryResult(true, goal, Term.keyVal(Term.tuple(tuple_result.subList(0, tuple_result.size()-1)), r));
    } else {
        return new QueryResult(true, goal, Term.tuple(tuple_result));
    }
}

private static class QueryResult {
    final boolean goalReachable;
    final Term originalGoal;
    final Term resultTerm;
    
    QueryResult(boolean goalReachable, Term originalGoal, Term resultTerm) {
        this.goalReachable = goalReachable;
        this.originalGoal = originalGoal;
        this.resultTerm = resultTerm;
    }
}