public Term apply(Term args) {
    SetTerm g = args.get(PlanningTerm.Goal).asSet();
    SetTerm Q = args.get(Term.sym("query")).asSet();
    Term KB = args.get(Term.sym("kb"));

    SetTerm new_goals = g;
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
    if (verbose >= 1) {
        Logger.msg(name, "Query: " + q);
        Logger.incDepth();
    }

    Term goal = q.get(0);
    Term sig = q.get(1);

    boolean isKeyValuePair = (goal instanceof KeyValueTerm);
    TupleTerm t_goal = isKeyValuePair ? goal.getKey().asTuple() : goal.asTuple();
    TupleTerm t_sig = isKeyValuePair ? sig.getKey().asTuple() : sig.asTuple();

    List<Term> tupleResult = new ArrayList<>();
    for (int i = 0; i < t_goal.size(); i++) {
        Term r = infer(t_goal.get(i), t_sig.get(i), KB);
        if (r != null) {
            tupleResult.add(r);
        } else {
            if (verbose >= 1) Logger.msg(name, "Goal unreachable: " + goal);
            return new QueryResult(false, null, goal);
        }
    }

    return createResult(goal, sig, KB, isKeyValuePair, tupleResult);
}

private QueryResult createResult(Term goal, Term sig, Term KB, boolean isKeyValuePair, List<Term> tupleResult) {
    if (isKeyValuePair) {
        Term r = infer(goal.getValue(), sig.getValue(), KB);
        if (r != null) {
            tupleResult.add(r);
            return new QueryResult(true, Term.keyVal(Term.tuple(tupleResult), r), goal);
        } else {
            if (verbose >= 1) Logger.msg(name, "Goal unreachable: " + goal);
            return new QueryResult(false, null, goal);
        }
    } else {
        return new QueryResult(true, Term.tuple(tupleResult), goal);
    }
}

private static class QueryResult {
    final boolean goalReachable;
    final Term resultTerm;
    final Term originalGoal;

    QueryResult(boolean goalReachable, Term resultTerm, Term originalGoal) {
        this.goalReachable = goalReachable;
        this.resultTerm = resultTerm;
        this.originalGoal = originalGoal;
    }
}