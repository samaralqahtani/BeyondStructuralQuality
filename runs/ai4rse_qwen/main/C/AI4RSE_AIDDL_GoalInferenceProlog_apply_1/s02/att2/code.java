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
        
        Term goal = q.get(0);
        Term sig = q.get(1);
        
        boolean isKeyValuePair = (goal instanceof KeyValueTerm);
        TupleTerm t_goal = isKeyValuePair ? goal.getKey().asTuple() : goal.asTuple();
        TupleTerm t_sig = isKeyValuePair ? sig.getKey().asTuple() : sig.asTuple();
        
        boolean goal_reachable = true;
        List<Term> tuple_result = new ArrayList<>();
        
        // Process tuple elements
        for (int i = 0; i < t_goal.size(); i++) {
            Term r = infer(t_goal.get(i), t_sig.get(i), KB);
            if (r != null) {
                tuple_result.add(r);
            } else {
                goal_reachable = false;
                sat = false;
                if (verbose >= 1) Logger.msg(name, "Goal unreachable: " + goal);
                break;
            }
        }
        
        Term result = null;
        if (goal_reachable) {
            if (isKeyValuePair) {
                Term r = infer(goal.getValue(), sig.getValue(), KB);
                if (r != null) {
                    result = Term.keyVal(Term.tuple(tuple_result), r);
                } else {
                    goal_reachable = false;
                    sat = false;
                    if (verbose >= 1) Logger.msg(name, "Goal unreachable: " + goal);
                }
            } else {
                result = Term.tuple(tuple_result);
            }
        }
        
        if (verbose >= 1) {
            Logger.decDepth();
            if (goal_reachable) {
                Logger.msg(name, "Usable goal: " + result);
            }
        }
        
        if (result != null) {
            inferredGoals.add(result);
            new_goals = (SetTerm) new_goals.remove(goal).add(result);
        }
        
        if (!goal_reachable) {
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