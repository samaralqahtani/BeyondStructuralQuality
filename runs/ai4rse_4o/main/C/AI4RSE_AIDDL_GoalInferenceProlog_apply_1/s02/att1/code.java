public Term apply(Term args) {
    SetTerm goals = args.get(PlanningTerm.Goal).asSet();
    SetTerm queries = args.get(Term.sym("query")).asSet();
    Term knowledgeBase = args.get(Term.sym("kb"));

    SetTerm updatedGoals = goals;
    boolean isSatisfiable = true;
    Set<Term> inferredGoals = new HashSet<>();

    for (Term query : queries) {
        processQuery(query, knowledgeBase, inferredGoals, updatedGoals);
    }

    if (verbose >= 1) {
        Logger.msg(name, "New set of goals: " + updatedGoals);
    }

    return buildResult(isSatisfiable, updatedGoals);
}

private void processQuery(Term query, Term knowledgeBase, Set<Term> inferredGoals, SetTerm updatedGoals) {
    if (verbose >= 1) {
        Logger.msg(name, "Query: " + query);
        Logger.incDepth();
    }

    Term goal = query.get(0);
    Term signature = query.get(1);

    TupleTerm goalTuple = extractTuple(goal);
    TupleTerm signatureTuple = extractTuple(signature);

    boolean isKeyValuePair = goal instanceof KeyValueTerm;
    boolean goalReachable = true;

    List<Term> tupleResult = new ArrayList<>();
    for (int i = 0; i < goalTuple.size(); i++) {
        Term result = infer(goalTuple.get(i), signatureTuple.get(i), knowledgeBase);
        if (result != null) {
            tupleResult.add(result);
        } else {
            logUnreachableGoal(goal);
            goalReachable = false;
            break;
        }
    }

    Term result = buildResultForQuery(goal, signature, knowledgeBase, isKeyValuePair, goalReachable, tupleResult);
    if (result != null) {
        inferredGoals.add(result);
        updatedGoals = (SetTerm) updatedGoals.remove(goal).add(result);
    }

    if (verbose >= 1) {
        Logger.decDepth();
        Logger.msg(name, "Usable goal: " + result);
    }
}

private TupleTerm extractTuple(Term term) {
    if (term instanceof KeyValueTerm) {
        return term.getKey().asTuple();
    }
    return term.asTuple();
}

private void logUnreachableGoal(Term goal) {
    if (verbose >= 1) {
        Logger.msg(name, "Goal unreachable: " + goal);
    }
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