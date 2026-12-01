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

        boolean goalReachable = true;
        List<Term> tupleResult = new ArrayList<>();

        goalReachable = processGoalTuple(goalTuple, signatureTuple, knowledgeBase, tupleResult);

        Term result = null;
        if (goalReachable) {
            result = processKeyValuePair(goal, signature, knowledgeBase, tupleResult);
            if (result == null) {
                goalReachable = false;
                isSatisfiable = false;
            }
        }

        if (goalReachable && result == null) {
            result = Term.tuple(tupleResult);
        }

        if (verbose >= 1) {
            logUsableGoal(result);
        }

        if (result != null) {
            inferredGoals.add(result);
            updatedGoals = (SetTerm) updatedGoals.remove(goal).add(result);
        }
    }

    if (verbose >= 1) {
        Logger.msg(name, "New set of goals: " + updatedGoals);
    }

    return createResultTerm(isSatisfiable, updatedGoals);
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

private boolean processGoalTuple(TupleTerm goalTuple, TupleTerm signatureTuple, Term knowledgeBase, List<Term> tupleResult) {
    for (int i = 0; i < goalTuple.size(); i++) {
        Term inferred = infer(goalTuple.get(i), signatureTuple.get(i), knowledgeBase);
        if (inferred != null) {
            tupleResult.add(inferred);
        } else {
            if (verbose >= 1) {
                Logger.msg(name, "Goal unreachable: " + goalTuple);
            }
            return false;
        }
    }
    return true;
}

private Term processKeyValuePair(Term goal, Term signature, Term knowledgeBase, List<Term> tupleResult) {
    if (goal instanceof KeyValueTerm) {
        Term inferredValue = infer(goal.getValue(), signature.getValue(), knowledgeBase);
        if (inferredValue != null) {
            Term result = Term.keyVal(Term.tuple(tupleResult), inferredValue);
            tupleResult.add(inferredValue);
            return result;
        } else {
            if (verbose >= 1) {
                Logger.msg(name, "Goal unreachable: " + goal);
            }
            return null;
        }
    }
    return null;
}

private void logUsableGoal(Term result) {
    Logger.decDepth();
    Logger.msg(name, "Usable goal: " + result);
}

private Term createResultTerm(boolean isSatisfiable, SetTerm updatedGoals) {
    LockableList resultList = new LockableList();
    resultList.add(Term.keyVal(LogicTerm.SAT, Term.bool(isSatisfiable)));
    resultList.add(Term.keyVal(PlanningTerm.Goal, updatedGoals));
    return Term.list(resultList);
}