public Term apply(Term args) {
    SetTerm goals = args.get(PlanningTerm.Goal).asSet();
    SetTerm queries = args.get(Term.sym("query")).asSet();
    Term knowledgeBase = args.get(Term.sym("kb"));

    SetTerm updatedGoals = goals;
    boolean isSatisfiable = true;
    Set<Term> inferredGoals = new HashSet<>();

    for (Term query : queries) {
        logVerbose("Query: " + query, true);

        Term goal = query.get(0);
        Term signature = query.get(1);

        TupleTerm goalTuple = extractTuple(goal);
        TupleTerm signatureTuple = extractTuple(signature);

        boolean isGoalReachable = processGoal(goal, signature, goalTuple, signatureTuple, knowledgeBase, inferredGoals);

        if (!isGoalReachable) {
            isSatisfiable = false;
        } else {
            updatedGoals = updateGoals(updatedGoals, goal, inferredGoals);
        }
    }

    logVerbose("New set of goals: " + updatedGoals, false);

    return createResult(isSatisfiable, updatedGoals);
}

private TupleTerm extractTuple(Term term) {
    return term instanceof KeyValueTerm ? term.getKey().asTuple() : term.asTuple();
}

private boolean processGoal(Term goal, Term signature, TupleTerm goalTuple, TupleTerm signatureTuple, Term knowledgeBase, Set<Term> inferredGoals) {
    boolean isKeyValuePair = goal instanceof KeyValueTerm;
    boolean isGoalReachable = true;

    List<Term> tupleResult = inferTuple(goalTuple, signatureTuple, knowledgeBase);
    if (tupleResult == null) {
        logVerbose("Goal unreachable: " + goal, false);
        return false;
    }

    Term result = inferKeyValue(goal, signature, knowledgeBase, isKeyValuePair, tupleResult);
    if (result == null) {
        logVerbose("Goal unreachable: " + goal, false);
        return false;
    }

    logVerbose("Usable goal: " + result, false);
    inferredGoals.add(result);
    return isGoalReachable;
}

private List<Term> inferTuple(TupleTerm goalTuple, TupleTerm signatureTuple, Term knowledgeBase) {
    List<Term> tupleResult = new ArrayList<>();
    for (int i = 0; i < goalTuple.size(); i++) {
        Term inferred = infer(goalTuple.get(i), signatureTuple.get(i), knowledgeBase);
        if (inferred == null) {
            return null;
        }
        tupleResult.add(inferred);
    }
    return tupleResult;
}

private Term inferKeyValue(Term goal, Term signature, Term knowledgeBase, boolean isKeyValuePair, List<Term> tupleResult) {
    if (isKeyValuePair) {
        Term inferredValue = infer(goal.getValue(), signature.getValue(), knowledgeBase);
        if (inferredValue == null) {
            return null;
        }
        return Term.keyVal(Term.tuple(tupleResult), inferredValue);
    }
    return Term.tuple(tupleResult);
}

private SetTerm updateGoals(SetTerm currentGoals, Term goal, Set<Term> inferredGoals) {
    Term inferredGoal = inferredGoals.iterator().next();
    return (SetTerm) currentGoals.remove(goal).add(inferredGoal);
}

private Term createResult(boolean isSatisfiable, SetTerm updatedGoals) {
    LockableList resultList = new LockableList();
    resultList.add(Term.keyVal(LogicTerm.SAT, Term.bool(isSatisfiable)));
    resultList.add(Term.keyVal(PlanningTerm.Goal, updatedGoals));
    return Term.list(resultList);
}

private void logVerbose(String message, boolean increaseDepth) {
    if (verbose >= 1) {
        Logger.msg(name, message);
        if (increaseDepth) {
            Logger.incDepth();
        } else {
            Logger.decDepth();
        }
    }
}