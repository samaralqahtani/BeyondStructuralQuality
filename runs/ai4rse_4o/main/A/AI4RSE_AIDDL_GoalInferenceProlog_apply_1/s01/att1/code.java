public Term apply(Term args) {
    SetTerm goals = args.get(PlanningTerm.Goal).asSet();
    SetTerm queries = args.get(Term.sym("query")).asSet();
    Term knowledgeBase = args.get(Term.sym("kb"));

    SetTerm updatedGoals = goals;
    boolean isSatisfiable = true;
    Set<Term> inferredGoals = new HashSet<>();

    for (Term query : queries) {
        logVerbose(1, "Query: " + query);
        Logger.incDepth();

        Term goal = query.get(0);
        Term signature = query.get(1);

        TupleTerm goalTuple = extractTuple(goal);
        TupleTerm signatureTuple = extractTuple(signature);

        boolean goalReachable = true;
        List<Term> tupleResults = new ArrayList<>();

        for (int i = 0; i < goalTuple.size(); i++) {
            Term result = infer(goalTuple.get(i), signatureTuple.get(i), knowledgeBase);
            if (result != null) {
                tupleResults.add(result);
            } else {
                logVerbose(1, "Goal unreachable: " + goal);
                goalReachable = false;
                isSatisfiable = false;
                break;
            }
        }

        Term result = processGoalResult(goal, signature, knowledgeBase, goalReachable, tupleResults);

        if (result != null) {
            inferredGoals.add(result);
            updatedGoals = (SetTerm) updatedGoals.remove(goal).add(result);
        }

        logVerbose(1, "Usable goal: " + result);
        Logger.decDepth();
    }

    logVerbose(1, "New set of goals: " + updatedGoals);

    return createResultTerm(isSatisfiable, updatedGoals);
}

private TupleTerm extractTuple(Term term) {
    if (term instanceof KeyValueTerm) {
        return term.getKey().asTuple();
    }
    return term.asTuple();
}

private Term processGoalResult(Term goal, Term signature, Term knowledgeBase, boolean goalReachable, List<Term> tupleResults) {
    if (!goalReachable) {
        return null;
    }

    if (goal instanceof KeyValueTerm) {
        Term valueResult = infer(goal.getValue(), signature.getValue(), knowledgeBase);
        if (valueResult != null) {
            return Term.keyVal(Term.tuple(tupleResults), valueResult);
        } else {
            logVerbose(1, "Goal unreachable: " + goal);
            return null;
        }
    }

    return Term.tuple(tupleResults);
}

private Term createResultTerm(boolean isSatisfiable, SetTerm updatedGoals) {
    LockableList resultList = new LockableList();
    resultList.add(Term.keyVal(LogicTerm.SAT, Term.bool(isSatisfiable)));
    resultList.add(Term.keyVal(PlanningTerm.Goal, updatedGoals));
    return Term.list(resultList);
}

private void logVerbose(int level, String message) {
    if (verbose >= level) {
        Logger.msg(name, message);
    }
}