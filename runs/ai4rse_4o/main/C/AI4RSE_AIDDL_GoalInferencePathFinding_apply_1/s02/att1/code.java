public Term apply(Term args) {
    SetTerm goals = args.get(PlanningTerm.Goal).asSet();
    SetTerm queries = args.get(Term.sym("query")).asSet();
    TupleTerm ontology = args.get(Term.sym("ontology")).asTuple();

    SetTerm updatedGoals = goals;
    boolean isSatisfiable = true;
    Set<Term> inferredGoals = new HashSet<>();

    for (Term query : queries) {
        if (verbose >= 1) {
            Logger.msg(name, "Query: " + query);
            Logger.incDepth();
        }

        Term goal = query.get(0);
        Term signature = query.get(1);

        TupleTerm goalTuple = extractTuple(goal);
        TupleTerm signatureTuple = extractTuple(signature);

        boolean isGoalReachable = processGoal(goal, signature, ontology, goalTuple, signatureTuple, inferredGoals);

        if (!isGoalReachable) {
            isSatisfiable = false;
        } else {
            updatedGoals = updateGoals(updatedGoals, goal, inferredGoals);
        }

        if (verbose >= 1) {
            Logger.decDepth();
        }
    }

    if (verbose >= 1) {
        Logger.msg(name, "New set of goals: " + updatedGoals);
    }

    return createResult(isSatisfiable, updatedGoals);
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
        Term result = createResultTerm(goal, signature, ontology, tupleResult);
        if (result != null) {
            inferredGoals.add(result);
        } else {
            isGoalReachable = false;
        }
    }

    return isGoalReachable;
}

private void logUnreachableGoal(Term goal) {
    if (verbose >= 1) {
        Logger.msg(name, "Goal unreachable: " + goal);
    }
}

private Term createResultTerm(Term goal, Term signature, TupleTerm ontology, List<Term> tupleResult) {
    if (goal instanceof KeyValueTerm) {
        Term inferredValue = infer(goal.getValue(), signature.getValue(), ontology);
        if (inferredValue != null) {
            return Term.keyVal(Term.tuple(tupleResult), inferredValue);
        }
    } else {
        return Term.tuple(tupleResult);
    }
    return null;
}

private SetTerm updateGoals(SetTerm currentGoals, Term originalGoal, Set<Term> inferredGoals) {
    Term inferredGoal = inferredGoals.iterator().next();
    return (SetTerm) currentGoals.remove(originalGoal).add(inferredGoal);
}

private Term createResult(boolean isSatisfiable, SetTerm updatedGoals) {
    LockableList resultList = new LockableList();
    resultList.add(Term.keyVal(LogicTerm.SAT, Term.bool(isSatisfiable)));
    resultList.add(Term.keyVal(PlanningTerm.Goal, updatedGoals));
    return Term.list(resultList);
}