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
        }

        if (verbose >= 1) {
            Logger.decDepth();
            Logger.msg(name, "Usable goal: " + result.resultTerm);
        }
        
        if (result.resultTerm != null) {
            inferredGoals.add(result.resultTerm);
            new_goals = (SetTerm) new_goals.remove(result.originalGoal).add(result.resultTerm);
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

    List<Term> tupleResult = new ArrayList<>();
    boolean goalReachable = true;

    // Process tuple elements
    for (int i = 0; i < t_goal.size(); i++) {
        Term r = infer(t_goal.get(i), t_sig.get(i), KB);
        if (r != null) {
            tupleResult.add(r);
        } else {
            goalReachable = false;
            break;
        }
    }

    // Handle key-value specific inference
    Term resultTerm = null;
    if (goalReachable && isKeyValuePair) {
        Term r = infer(goal.getValue(), sig.getValue(), KB);
        if (r != null) {
            resultTerm = Term.keyVal(Term.tuple(tupleResult), r);
            tupleResult.add(r);
        } else {
            goalReachable = false;
        }
    } else if (goalReachable && !isKeyValuePair) {
        resultTerm = Term.tuple(tupleResult);
    }

    return new QueryResult(goal, resultTerm, goalReachable);
}

private static class QueryResult {
    final Term originalGoal;
    final Term resultTerm;
    final boolean goalReachable;

    QueryResult(Term originalGoal, Term resultTerm, boolean goalReachable) {
        this.originalGoal = originalGoal;
        this.resultTerm = resultTerm;
        this.goalReachable = goalReachable;
    }
}