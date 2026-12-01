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

        TupleTerm goalTuple = extractTuple(goal, true);
        TupleTerm signatureTuple = extractTuple(signature, false);

        boolean isGoalReachable = processGoal(goal, signature, goalTuple, signatureTuple, knowledgeBase, inferredGoals);

        if (!isGoalReachable) {
            isSatisfiable = false;
        } else {
            updatedGoals = updateGoals(updatedGoals, goal, inferredGoals);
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

private TupleTerm extractTuple(Term term, boolean isGoal) {
    if (term instanceof KeyValueTerm) {
        return isGoal ? term.getKey().asTuple() : term.getValue().asTuple();
    }
    return term.asTuple();
}

private boolean processGoal(Term goal, Term signature, TupleTerm goalTuple, TupleTerm signatureTuple, Term knowledgeBase, Set<Term> inferredGoals) {
    boolean isGoalReachable = true;
    List<Term> resultTuple = new ArrayList<>();

    for (int i = 0; i < goalTuple.size(); i++) {
        Term inferred = infer(goalTuple.get(i), signatureTuple.get(i), knowledgeBase);
        if (inferred != null) {
            resultTuple.add(inferred);
        } else {
            logUnreachableGoal(goal);
            isGoalReachable = false;
            break;
        }
    }

    if (isGoalReachable) {
        Term result = createResultTerm(goal, signature, resultTuple, knowledgeBase);
        if (result != null) {
            inferredGoals.add(result);
        } else {
            isGoalReachable = false;
        }
    }

    if (verbose >= 1) {
        Logger.decDepth();
    }

    return isGoalReachable;
}

private void logUnreachableGoal(Term goal) {
    if (verbose >= 1) {
        Logger.msg(name, "Goal unreachable: " + goal);
    }
}

private Term createResultTerm(Term goal, Term signature, List<Term> resultTuple, Term knowledgeBase) {
    if (goal instanceof KeyValueTerm) {
        Term inferredValue = infer(goal.getValue(), signature.getValue(), knowledgeBase);
        if (inferredValue != null) {
            return Term.keyVal(Term.tuple(resultTuple), inferredValue);
        }
    } else {
        return Term.tuple(resultTuple);
    }
    logUnreachableGoal(goal);
    return null;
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