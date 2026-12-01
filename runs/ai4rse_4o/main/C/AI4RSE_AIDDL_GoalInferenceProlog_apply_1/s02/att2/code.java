public Term apply(Term args) {
    SetTerm goals = args.get(PlanningTerm.Goal).asSet();
    SetTerm queries = args.get(Term.sym("query")).asSet();
    Term knowledgeBase = args.get(Term.sym("kb"));

    SetTerm updatedGoals = goals;
    boolean isSatisfiable = true;
    Set<Term> inferredGoals = new HashSet<>();

    for (Term query : queries) {
        QueryResult queryResult = processQuery(query, knowledgeBase);
        if (!queryResult.isGoalReachable) {
            isSatisfiable = false;
        }
        if (queryResult.result != null) {
            inferredGoals.add(queryResult.result);
            updatedGoals = (SetTerm) updatedGoals.remove(query.get(0)).add(queryResult.result);
        }
    }

    logUpdatedGoals(updatedGoals);

    return buildResult(isSatisfiable, updatedGoals);
}

private QueryResult processQuery(Term query, Term knowledgeBase) {
    logQuery(query);

    Term goal = query.get(0);
    Term signature = query.get(1);

    TupleTerm goalTuple = extractTuple(goal);
    TupleTerm signatureTuple = extractTuple(signature);

    boolean isKeyValuePair = goal instanceof KeyValueTerm;
    boolean goalReachable = true;

    List<Term> tupleResult = inferGoalTuples(goalTuple, signatureTuple, knowledgeBase);
    if (tupleResult == null) {
        goalReachable = false;
    }

    Term result = buildResultForQuery(goal, signature, knowledgeBase, isKeyValuePair, goalReachable, tupleResult);

    logUsableGoal(result);

    return new QueryResult(result, goalReachable);
}

private List<Term> inferGoalTuples(TupleTerm goalTuple, TupleTerm signatureTuple, Term knowledgeBase) {
    List<Term> tupleResult = new ArrayList<>();
    for (int i = 0; i < goalTuple.size(); i++) {
        Term result = infer(goalTuple.get(i), signatureTuple.get(i), knowledgeBase);
        if (result != null) {
            tupleResult.add(result);
        } else {
            logUnreachableGoal(goalTuple);
            return null;
        }
    }
    return tupleResult;
}

private TupleTerm extractTuple(Term term) {
    return term instanceof KeyValueTerm ? term.getKey().asTuple() : term.asTuple();
}

private Term buildResultForQuery(Term goal, Term signature, Term knowledgeBase, boolean isKeyValuePair, boolean goalReachable, List<Term> tupleResult) {
    if (!goalReachable) {
        return null;
    }

    if (isKeyValuePair) {
        Term valueResult = infer(goal.getValue(), signature.getValue(), knowledgeBase);
        if (valueResult != null) {
            return Term.keyVal(Term.tuple(tupleResult), valueResult);
        } else {
            logUnreachableGoal(goal);
            return null;
        }
    }

    return Term.tuple(tupleResult);
}

private Term buildResult(boolean isSatisfiable, SetTerm updatedGoals) {
    LockableList resultList = new LockableList();
    resultList.add(Term.keyVal(LogicTerm.SAT, Term.bool(isSatisfiable)));
    resultList.add(Term.keyVal(PlanningTerm.Goal, updatedGoals));
    return Term.list(resultList);
}

private void logQuery(Term query) {
    if (verbose >= 1) {
        Logger.msg(name, "Query: " + query);
        Logger.incDepth();
    }
}

private void logUnreachableGoal(Term goal) {
    if (verbose >= 1) {
        Logger.msg(name, "Goal unreachable: " + goal);
    }
}

private void logUsableGoal(Term result) {
    if (verbose >= 1) {
        Logger.decDepth();
        Logger.msg(name, "Usable goal: " + result);
    }
}

private void logUpdatedGoals(SetTerm updatedGoals) {
    if (verbose >= 1) {
        Logger.msg(name, "New set of goals: " + updatedGoals);
    }
}

private static class QueryResult {
    final Term result;
    final boolean isGoalReachable;

    QueryResult(Term result, boolean isGoalReachable) {
        this.result = result;
        this.isGoalReachable = isGoalReachable;
    }
}