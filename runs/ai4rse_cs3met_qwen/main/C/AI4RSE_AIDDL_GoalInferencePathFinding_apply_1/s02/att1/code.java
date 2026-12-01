public Term apply(Term args) {
    SetTerm g = args.get(PlanningTerm.Goal).asSet();
    SetTerm Q = args.get(Term.sym("query")).asSet();
    TupleTerm O = args.get(Term.sym("ontology")).asTuple();
    
    SetTerm new_goals = g;
    boolean sat = true;
    Set<Term> inferredGoals = new HashSet<>();
    
    for (Term q : Q) {
        ProcessQueryResult result = processQuery(q, O);
        if (!result.goalReachable) {
            sat = false;
            break;
        }
        
        if (verbose >= 1) {
            Logger.decDepth();
            Logger.msg(name, "Usable goal: " + result.resultTerm);
        }
        
        if (result.resultTerm != null) {
            inferredGoals.add(result.resultTerm);
            new_goals = (SetTerm) new_goals.remove(result.originalGoal).add(result.resultTerm);
        }
    }
    
    if (verbose >= 1) {
        Logger.msg(name, "New set of goals: " + new_goals);
    }
    
    LockableList rList = new LockableList();
    rList.add(Term.keyVal(LogicTerm.SAT, Term.bool(sat)));
    rList.add(Term.keyVal(PlanningTerm.Goal, new_goals));
    return Term.list(rList);
}

private static class ProcessQueryResult {
    final boolean goalReachable;
    final Term resultTerm;
    final Term originalGoal;
    
    ProcessQueryResult(boolean goalReachable, Term resultTerm, Term originalGoal) {
        this.goalReachable = goalReachable;
        this.resultTerm = resultTerm;
        this.originalGoal = originalGoal;
    }
}

private ProcessQueryResult processQuery(Term q, TupleTerm ontology) {
    if (verbose >= 1) {
        Logger.msg(name, "Query: " + q);
        Logger.incDepth();
    }
    
    Term goal = q.get(0);
    Term sig = q.get(1);
    
    boolean isKeyValuePair = (goal instanceof KeyValueTerm);
    TupleTerm t_goal = isKeyValuePair ? goal.getKey().asTuple() : goal.asTuple();
    TupleTerm t_sig = isKeyValuePair ? sig.getKey().asTuple() : sig.asTuple();
    
    List<Term> tupleResult = new ArrayList<>();
    for (int i = 0; i < t_goal.size(); i++) {
        Term r = infer(t_goal.get(i), t_sig.get(i), ontology);
        if (r == null) {
            logUnreachableGoal(goal);
            return new ProcessQueryResult(false, null, goal);
        }
        tupleResult.add(r);
    }
    
    if (isKeyValuePair) {
        return processKeyValuePairGoal(goal, sig, ontology, tupleResult);
    } else {
        return new ProcessQueryResult(true, Term.tuple(tupleResult), goal);
    }
}

private ProcessQueryResult processKeyValuePairGoal(Term goal, Term sig, TupleTerm ontology, List<Term> tupleResult) {
    Term r = infer(goal.getValue(), sig.getValue(), ontology);
    if (r == null) {
        logUnreachableGoal(goal);
        return new ProcessQueryResult(false, null, goal);
    }
    
    tupleResult.add(r);
    Term result = Term.keyVal(Term.tuple(tupleResult.subList(0, tupleResult.size() - 1)), r);
    return new ProcessQueryResult(true, result, goal);
}

private void logUnreachableGoal(Term goal) {
    if (verbose >= 1) {
        Logger.msg(name, "Goal unreachable: " + goal);
    }
}