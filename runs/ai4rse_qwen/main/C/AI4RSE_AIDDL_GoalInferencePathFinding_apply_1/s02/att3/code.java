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
        if (!result.goalReachable) {
            if (verbose >= 1) Logger.msg(this.name, "Goal unreachable: " + result.originalGoal);
            sat = false;
        }
        
        if (verbose >= 1) {
            Logger.decDepth();
            Logger.msg(this.name, "Usable goal: " + result.resultTerm);
        }
        
        if (result.resultTerm != null) {
            inferredGoals.add(result.resultTerm);
            new_goals = (SetTerm) new_goals.remove(result.originalGoal).add(result.resultTerm);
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

private static class QueryProcessingResult {
    final Term originalGoal;
    final Term resultTerm;
    final boolean goalReachable;
    
    QueryProcessingResult(Term originalGoal, Term resultTerm, boolean goalReachable) {
        this.originalGoal = originalGoal;
        this.resultTerm = resultTerm;
        this.goalReachable = goalReachable;
    }
}

private QueryProcessingResult processQuery(Term q, TupleTerm O) {
    Term goal = q.get(0);
    Term sig = q.get(1);
    
    boolean isKeyValuePair = (goal instanceof KeyValueTerm);
    TupleTerm t_goal = isKeyValuePair ? goal.getKey().asTuple() : goal.asTuple();
    TupleTerm t_sig = isKeyValuePair ? sig.getKey().asTuple() : sig.asTuple();
    
    List<Term> tuple_result = new ArrayList<>();
    boolean goal_reachable = true;
    
    // Process each element in the goal tuple
    for (int i = 0; i < t_goal.size(); i++) {
        Term r = infer(t_goal.get(i), t_sig.get(i), O);
        if (r != null) {
            tuple_result.add(r);
        } else {
            goal_reachable = false;
            break;
        }
    }
    
    // Handle value part for key-value pairs
    Term result = null;
    if (goal_reachable && isKeyValuePair) {
        Term r = infer(goal.getValue(), sig.getValue(), O);
        if (r != null) {
            result = Term.keyVal(Term.tuple(tuple_result), r);
            tuple_result.add(r);
        } else {
            goal_reachable = false;
        }
    } else if (goal_reachable && !isKeyValuePair) {
        result = Term.tuple(tuple_result);
    }
    
    return new QueryProcessingResult(goal, result, goal_reachable);
}