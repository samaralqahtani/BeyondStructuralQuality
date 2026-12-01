public Term apply(Term args) {
    SetTerm g = args.get(PlanningTerm.Goal).asSet();
    SetTerm Q = args.get(Term.sym("query")).asSet();
    Term KB = args.get(Term.sym("kb"));

    SetTerm newGoals = g;
    boolean sat = true;
    Set<Term> inferredGoals = new HashSet<>();

    for (Term q : Q) {
        QueryResult result = processQuery(q, KB);
        
        if (!result.goalReachable) {
            sat = false;
            break;
        }

        if (verbose >= 1) {
            Logger.decDepth();
            Logger.msg(name, "Usable goal: " + result.resultTerm);
        }
        
        if (result.resultTerm != null) {
            inferredGoals.add(result.resultTerm);
            newGoals = (SetTerm) newGoals.remove(result.originalGoal).add(result.resultTerm);
        }
    }

    if (verbose >= 1) {
        Logger.msg(name, "New set of goals: " + newGoals);
    }
    
    LockableList rList = new LockableList();
    rList.add(Term.keyVal(LogicTerm.SAT, Term.bool(sat)));
    rList.add(Term.keyVal(PlanningTerm.Goal, newGoals));
    return Term.list(rList);
}

private QueryResult processQuery(Term q, Term KB) {
    if (verbose >= 1) {
        Logger.msg(name, "Query: " + q);
        Logger.incDepth();
    }

    Term goal = q.get(0);
    Term sig = q.get(1);

    boolean isKeyValuePair = (goal instanceof KeyValueTerm);
    
    TupleTerm tGoal = isKeyValuePair ? goal.getKey().asTuple() : goal.asTuple();
    TupleTerm tSig = isKeyValuePair ? sig.getKey().asTuple() : sig.asTuple();

    List<Term> tupleResult = new ArrayList<>();
    boolean goalReachable = true;

    // Process each element in the tuple
    for (int i = 0; i < tGoal.size(); i++) {
        Term r = infer(tGoal.get(i), tSig.get(i), KB);
        if (r != null) {
            tupleResult.add(r);
        } else {
            if (verbose >= 1) Logger.msg(name, "Goal unreachable: " + goal);
            goalReachable = false;
            break;
        }
    }

    Term resultTerm = null;
    
    if (goalReachable && isKeyValuePair) {
        Term r = infer(goal.getValue(), sig.getValue(), KB);
        if (r != null) {
            resultTerm = Term.keyVal(Term.tuple(tupleResult), r);
            tupleResult.add(r);
        } else {
            if (verbose >= 1) Logger.msg(name, "Goal unreachable: " + goal);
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