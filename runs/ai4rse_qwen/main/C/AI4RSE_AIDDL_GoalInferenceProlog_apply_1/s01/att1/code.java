public Term apply(Term args) {
    SetTerm g = args.get(PlanningTerm.Goal).asSet();
    SetTerm Q = args.get(Term.sym("query")).asSet();
    Term KB = args.get(Term.sym("kb"));

    SetTerm newGoals = g;
    boolean sat = true;
    Set<Term> inferredGoals = new HashSet<>();

    for (Term q : Q) {
        QueryResult queryResult = processQuery(q, KB);
        
        if (!queryResult.goalReachable) {
            sat = false;
            break;
        }

        if (verbose >= 1) {
            Logger.decDepth();
            Logger.msg(name, "Usable goal: " + queryResult.result);
        }
        
        if (queryResult.result != null) {
            inferredGoals.add(queryResult.result);
            newGoals = (SetTerm) newGoals.remove(queryResult.originalGoal).add(queryResult.result);
        }
    }

    if (verbose >= 1) {
        Logger.msg(name, "New set of goals: " + newGoals);
    }
    
    return createResult(sat, newGoals);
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
    for (int i = 0; i < tGoal.size(); i++) {
        Term r = infer(tGoal.get(i), tSig.get(i), KB);
        if (r != null) {
            tupleResult.add(r);
        } else {
            if (verbose >= 1) Logger.msg(name, "Goal unreachable: " + goal);
            return new QueryResult(false, null, goal);
        }
    }

    return buildResultFromTuple(goal, sig, KB, isKeyValuePair, tupleResult);
}

private QueryResult buildResultFromTuple(Term goal, Term sig, Term KB, 
        boolean isKeyValuePair, List<Term> tupleResult) {
    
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

private Term createResult(boolean sat, SetTerm newGoals) {
    LockableList rList = new LockableList();
    rList.add(Term.keyVal(LogicTerm.SAT, Term.bool(sat)));
    rList.add(Term.keyVal(PlanningTerm.Goal, newGoals));
    return Term.list(rList);
}

private static class QueryResult {
    final boolean goalReachable;
    final Term result;
    final Term originalGoal;

    QueryResult(boolean goalReachable, Term result, Term originalGoal) {
        this.goalReachable = goalReachable;
        this.result = result;
        this.originalGoal = originalGoal;
    }
}