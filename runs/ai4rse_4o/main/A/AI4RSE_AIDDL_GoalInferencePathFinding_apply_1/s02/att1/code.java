public Term apply(Term args) {
    SetTerm goals = args.get(PlanningTerm.Goal).asSet();
    SetTerm queries = args.get(Term.sym("query")).asSet();
    TupleTerm ontology = args.get(Term.sym("ontology")).asTuple();

    SetTerm updatedGoals = goals;
    boolean isSatisfiable = true;
    Set<Term> inferredGoals = new HashSet<>();

    for (Term query : queries) {
        logVerbose(1, "Query: " + query, true);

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

        logVerbose(1, "Usable goal: " + inferredGoals, false);
    }

    logVerbose(1, "New set of goals: " + updatedGoals, false);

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
            logVerbose(1, "Goal unreachable: " + goal, false);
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

private Term createResultTerm(Term goal, Term signature, TupleTerm ontology, List<Term> tupleResult) {
    if (goal instanceof KeyValueTerm) {
        Term valueResult = infer(goal.getValue(), signature.getValue(), ontology);
        if (valueResult != null) {
            return Term.keyVal(Term.tuple(tupleResult), valueResult);
        } else {
            logVerbose(1, "Goal unreachable: " + goal, false);
            return null;
        }
    }
    return Term.tuple(tupleResult);
}

private SetTerm updateGoals(SetTerm goals, Term goal, Set<Term> inferredGoals) {
    Term inferredGoal = inferredGoals.iterator().next();
    return (SetTerm) goals.remove(goal).add(inferredGoal);
}

private Term createResult(boolean isSatisfiable, SetTerm updatedGoals) {
    LockableList resultList = new LockableList();
    resultList.add(Term.keyVal(LogicTerm.SAT, Term.bool(isSatisfiable)));
    resultList.add(Term.keyVal(PlanningTerm.Goal, updatedGoals));
    return Term.list(resultList);
}

private void logVerbose(int level, String message, boolean increaseDepth) {
    if (verbose >= level) {
        Logger.msg(name, message);
        if (increaseDepth) {
            Logger.incDepth();
        } else {
            Logger.decDepth();
        }
    }
}