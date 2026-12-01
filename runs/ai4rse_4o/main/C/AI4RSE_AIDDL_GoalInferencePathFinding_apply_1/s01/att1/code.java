public Term apply(Term args) {
    SetTerm goals = args.get(PlanningTerm.Goal).asSet();
    SetTerm queries = args.get(Term.sym("query")).asSet();
    TupleTerm ontology = args.get(Term.sym("ontology")).asTuple();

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

        boolean isGoalReachable = processGoal(goal, signature, goalTuple, signatureTuple, ontology, inferredGoals);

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

private TupleTerm extractTuple(Term term) {
    if (term instanceof KeyValueTerm) {
        return term.getKey().asTuple();
    }
    return term.asTuple();
}

private boolean processGoal(Term goal, Term signature, TupleTerm goalTuple, TupleTerm signatureTuple, TupleTerm ontology, Set<Term> inferredGoals) {
    boolean isGoalReachable = true;
    List<Term> inferredTuple = new ArrayList<>();

    for (int i = 0; i < goalTuple.size(); i++) {
        Term inferred = infer(goalTuple.get(i), signatureTuple.get(i), ontology);
        if (inferred != null) {
            inferredTuple.add(inferred);
        } else {
            logUnreachableGoal(goal);
            isGoalReachable = false;
            break;
        }
    }

    if (isGoalReachable) {
        Term result = constructResult(goal, signature, inferredTuple, ontology);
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

private Term constructResult(Term goal, Term signature, List<Term> inferredTuple, TupleTerm ontology) {
    if (goal instanceof KeyValueTerm) {
        Term inferredValue = infer(goal.getValue(), signature.getValue(), ontology);
        if (inferredValue != null) {
            return Term.keyVal(Term.tuple(inferredTuple), inferredValue);
        }
        logUnreachableGoal(goal);
        return null;
    }
    return Term.tuple(inferredTuple);
}

private SetTerm updateGoals(SetTerm currentGoals, Term goal, Set<Term> inferredGoals) {
    for (Term inferredGoal : inferredGoals) {
        currentGoals = (SetTerm) currentGoals.remove(goal).add(inferredGoal);
    }
    return currentGoals;
}

private Term createResult(boolean isSatisfiable, SetTerm updatedGoals) {
    LockableList resultList = new LockableList();
    resultList.add(Term.keyVal(LogicTerm.SAT, Term.bool(isSatisfiable)));
    resultList.add(Term.keyVal(PlanningTerm.Goal, updatedGoals));
    return Term.list(resultList);
}