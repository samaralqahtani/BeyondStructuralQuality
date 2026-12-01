public Term apply(Term args) {
    SetTerm goals = args.get(PlanningTerm.Goal).asSet();
    SetTerm queries = args.get(Term.sym("query")).asSet();
    TupleTerm ontology = args.get(Term.sym("ontology")).asTuple();

    SetTerm updatedGoals = goals;
    boolean isSatisfiable = true;
    Set<Term> inferredGoals = new HashSet<>();

    for (Term query : queries) {
        processQuery(query, ontology, inferredGoals, updatedGoals);
        if (!isSatisfiableQuery(query, ontology)) {
            isSatisfiable = false;
        }
    }

    logUpdatedGoals(updatedGoals);

    return buildResult(isSatisfiable, updatedGoals);
}

private void processQuery(Term query, TupleTerm ontology, Set<Term> inferredGoals, SetTerm updatedGoals) {
    if (verbose >= 1) {
        Logger.msg(name, "Query: " + query);
        Logger.incDepth();
    }

    Term goal = query.get(0);
    Term signature = query.get(1);

    TupleTerm goalTuple = extractTuple(goal);
    TupleTerm signatureTuple = extractTuple(signature);

    boolean isGoalReachable = processGoal(goal, signature, ontology, goalTuple, signatureTuple, inferredGoals);

    if (isGoalReachable) {
        updatedGoals = updateGoals(updatedGoals, goal, inferredGoals);
    }

    if (verbose >= 1) {
        Logger.decDepth();
    }
}

private boolean isSatisfiableQuery(Term query, TupleTerm ontology) {
    Term goal = query.get(0);
    Term signature = query.get(1);

    TupleTerm goalTuple = extractTuple(goal);
    TupleTerm signatureTuple = extractTuple(signature);

    return processGoal(goal, signature, ontology, goalTuple, signatureTuple, new HashSet<>());
}

private TupleTerm extractTuple(Term term) {
    if (term instanceof KeyValueTerm) {
        return term.getKey().asTuple();
    }
    return term.asTuple();
}

private boolean processGoal(Term goal, Term signature, TupleTerm ontology, TupleTerm goalTuple, TupleTerm signatureTuple, Set<Term> inferredGoals) {
    boolean isGoalReachable = true;
    List<Term> tupleResult = new ArrayList<>();

    for (int i = 0; i < goalTuple.size(); i++) {
        Term inferred = infer(goalTuple.get(i), signatureTuple.get(i), ontology);
        if (inferred != null) {
            tupleResult.add(inferred);
        } else {
            logUnreachableGoal(goal);
            isGoalReachable = false;
            break;
        }
    }

    if (isGoalReachable) {
        Term result = buildResultTerm(goal, signature, ontology, tupleResult);
        if (result != null) {
            inferredGoals.add(result);
        } else {
            isGoalReachable = false;
        }
    }

    return isGoalReachable;
}

private Term buildResultTerm(Term goal, Term signature, TupleTerm ontology, List<Term> tupleResult) {
    if (goal instanceof KeyValueTerm) {
        Term inferredValue = infer(goal.getValue(), signature.getValue(), ontology);
        if (inferredValue != null) {
            return Term.keyVal(Term.tuple(tupleResult), inferredValue);
        }
        logUnreachableGoal(goal);
        return null;
    }
    return Term.tuple(tupleResult);
}

private void logUnreachableGoal(Term goal) {
    if (verbose >= 1) {
        Logger.msg(name, "Goal unreachable: " + goal);
    }
}

private SetTerm updateGoals(SetTerm currentGoals, Term goal, Set<Term> inferredGoals) {
    Term inferredGoal = inferredGoals.iterator().next();
    return (SetTerm) currentGoals.remove(goal).add(inferredGoal);
}

private void logUpdatedGoals(SetTerm updatedGoals) {
    if (verbose >= 1) {
        Logger.msg(name, "New set of goals: " + updatedGoals);
    }
}

private Term buildResult(boolean isSatisfiable, SetTerm updatedGoals) {
    LockableList resultList = new LockableList();
    resultList.add(Term.keyVal(LogicTerm.SAT, Term.bool(isSatisfiable)));
    resultList.add(Term.keyVal(PlanningTerm.Goal, updatedGoals));
    return Term.list(resultList);
}