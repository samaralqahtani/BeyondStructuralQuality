public Term apply(Term args) {
    SetTerm goals = args.get(PlanningTerm.Goal).asSet();
    SetTerm queries = args.get(Term.sym("query")).asSet();
    Term knowledgeBase = args.get(Term.sym("kb"));

    SetTerm updatedGoals = goals;
    boolean isSatisfiable = true;
    Set<Term> inferredGoals = new HashSet<>();

    for (Term query : queries) {
        if (verbose >= 1) {
            logQuery(query);
        }

        Term goal = query.get(0);
        Term signature = query.get(1);

        TupleTerm goalTuple = extractTuple(goal);
        TupleTerm signatureTuple = extractTuple(signature);

        boolean isGoalReachable = processGoal(goal, signature, goalTuple, signatureTuple, knowledgeBase, inferredGoals);

        if (!isGoalReachable) {
            isSatisfiable = false;
        } else {
            updatedGoals = (SetTerm) updatedGoals.remove(goal).add(inferredGoals.iterator().next());
        }
    }

    if (verbose >= 1) {
        Logger.msg(name, "New set of goals: " + updatedGoals);
    }

    return createResult(isSatisfiable, updatedGoals);
}

private void logQuery(Term query) {
    Logger.msg(name, "Query: " + query);
    Logger.incDepth();
}

private TupleTerm extractTuple(Term term) {
    if (term instanceof KeyValueTerm) {
        return term.getKey().asTuple();
    }
    return term.asTuple();
}

private boolean processGoal(Term goal, Term signature, TupleTerm goalTuple, TupleTerm signatureTuple, Term knowledgeBase, Set<Term> inferredGoals) {
    boolean isKeyValuePair = goal instanceof KeyValueTerm;
    boolean goalReachable = true;

    List<Term> tupleResult = new ArrayList<>();
    for (int i = 0; i < goalTuple.size(); i++) {
        Term inferred = infer(goalTuple.get(i), signatureTuple.get(i), knowledgeBase);
        if (inferred != null) {
            tupleResult.add(inferred);
        } else {
            logUnreachableGoal(goal);
            return false;
        }
    }

    Term result = constructResult(goal, signature, isKeyValuePair, tupleResult, knowledgeBase);
    if (result != null) {
        inferredGoals.add(result);
        logUsableGoal(result);
    }

    return goalReachable;
}

private void logUnreachableGoal(Term goal) {
    if (verbose >= 1) {
        Logger.msg(name, "Goal unreachable: " + goal);
    }
}

private Term constructResult(Term goal, Term signature, boolean isKeyValuePair, List<Term> tupleResult, Term knowledgeBase) {
    if (isKeyValuePair) {
        Term inferredValue = infer(goal.getValue(), signature.getValue(), knowledgeBase);
        if (inferredValue != null) {
            return Term.keyVal(Term.tuple(tupleResult), inferredValue);
        } else {
            logUnreachableGoal(goal);
            return null;
        }
    }
    return Term.tuple(tupleResult);
}

private void logUsableGoal(Term result) {
    if (verbose >= 1) {
        Logger.decDepth();
        Logger.msg(name, "Usable goal: " + result);
    }
}

private Term createResult(boolean isSatisfiable, SetTerm updatedGoals) {
    LockableList resultList = new LockableList();
    resultList.add(Term.keyVal(LogicTerm.SAT, Term.bool(isSatisfiable)));
    resultList.add(Term.keyVal(PlanningTerm.Goal, updatedGoals));
    return Term.list(resultList);
}