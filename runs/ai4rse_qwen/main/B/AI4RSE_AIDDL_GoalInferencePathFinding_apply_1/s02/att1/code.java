public Term apply(Term args) {
    SetTerm g = args.get(PlanningTerm.Goal).asSet();
    SetTerm Q = args.get(Term.sym("query")).asSet();
    TupleTerm O = args.get(Term.sym("ontology")).asTuple();

    SetTerm new_goals = g;
    boolean sat = true;
    Set<Term> inferredGoals = new HashSet<>();

    for (Term q : Q) {
        ProcessQueryResult result = processQuery(q, O);
        if (!result.goalReachable) {
            sat = false;
        }
        
        if (result.result != null) {
            inferredGoals.add(result.result);
            new_goals = (SetTerm) new_goals.remove(result.originalGoal).add(result.result);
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

private static class ProcessQueryResult {
    final Term originalGoal;
    final Term result;
    final boolean goalReachable;
    
    ProcessQueryResult(Term originalGoal, Term result, boolean goalReachable) {
        this.originalGoal = originalGoal;
        this.result = result;
        this.goalReachable = goalReachable;
    }
}

private ProcessQueryResult processQuery(Term q, TupleTerm O) {
    if (verbose >= 1) {
        Logger.msg(name, "Query: " + q);
        Logger.incDepth();
    }

    Term goal = q.get(0);
    Term sig = q.get(1);

    boolean isKeyValuePair = (goal instanceof KeyValueTerm);
    TupleTerm t_goal = isKeyValuePair ? goal.getKey().asTuple() : goal.asTuple();
    TupleTerm t_sig = isKeyValuePair ? sig.getKey().asTuple() : sig.asTuple();

    List<Term> tuple_result = new ArrayList<>();
    boolean goal_reachable = true;

    for (int i = 0; i < t_goal.size(); i++) {
        Term r = infer(t_goal.get(i), t_sig.get(i), O);
        if (r != null) {
            tuple_result.add(r);
        } else {
            if (verbose >= 1) Logger.msg(name, "Goal unreachable: " + goal);
            goal_reachable = false;
            break;
        }
    }

    Term result = null;
    if (goal_reachable) {
        if (isKeyValuePair) {
            result = processKeyValuePair(goal, sig, O, tuple_result);
            if (result == null) {
                goal_reachable = false;
            }
        } else {
            result = Term.tuple(tuple_result);
        }
    }

    if (verbose >= 1) {
        Logger.decDepth();
        Logger.msg(name, "Usable goal: " + result);
    }

    return new ProcessQueryResult(goal, result, goal_reachable);
}

private Term processKeyValuePair(Term goal, Term sig, TupleTerm O, List<Term> tuple_result) {
    Term r = infer(goal.getValue(), sig.getValue(), O);
    if (r != null) {
        tuple_result.add(r);
        return Term.keyVal(Term.tuple(tuple_result), r);
    } else {
        if (verbose >= 1) Logger.msg(name, "Goal unreachable: " + goal);
        return null;
    }
}