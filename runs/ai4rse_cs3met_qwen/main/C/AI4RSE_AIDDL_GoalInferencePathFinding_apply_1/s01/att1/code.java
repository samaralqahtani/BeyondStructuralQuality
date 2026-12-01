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
    final Term originalGoal;
    final Term resultTerm;
    final boolean goalReachable;
    
    ProcessQueryResult(Term originalGoal, Term resultTerm, boolean goalReachable) {
        this.originalGoal = originalGoal;
        this.resultTerm = resultTerm;
        this.goalReachable = goalReachable;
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
        Term inferred = infer(t_goal.get(i), t_sig.get(i), ontology);
        if (inferred == null) {
            if (verbose >= 1) Logger.msg(name, "Goal unreachable: " + goal);
            return new ProcessQueryResult(goal, null, false);
        }
        tupleResult.add(inferred);
    }
    
    if (isKeyValuePair) {
        Term inferred = infer(goal.getValue(), sig.getValue(), ontology);
        if (inferred == null) {
            if (verbose >= 1) Logger.msg(name, "Goal unreachable: " + goal);
            return new ProcessQueryResult(goal, null, false);
        }
        tupleResult.add(inferred);
        return new ProcessQueryResult(goal, Term.keyVal(Term.tuple(tupleResult)), true);
    } else {
        return new ProcessQueryResult(goal, Term.tuple(tupleResult), true);
    }
}