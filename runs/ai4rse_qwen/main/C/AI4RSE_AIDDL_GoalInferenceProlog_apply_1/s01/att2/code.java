public Term apply(Term args) {
    SetTerm g = args.get(PlanningTerm.Goal).asSet();
    SetTerm Q = args.get(Term.sym("query")).asSet();
    Term KB = args.get(Term.sym("kb"));

    SetTerm new_goals = g;
    boolean sat = true;
    Set<Term> inferredGoals = new HashSet<>();

    for (Term q : Q) {
        if (verbose >= 1) {
            Logger.msg(name, "Query: " + q);
            Logger.incDepth();
        }

        Term goal = q.get(0);
        Term sig = q.get(1);

        ProcessingResult result = processGoalAndSignature(goal, sig, KB);
        
        if (!result.goalReachable) {
            sat = false;
            if (verbose >= 1) {
                Logger.msg(name, "Goal unreachable: " + goal);
            }
            break;
        }

        if (verbose >= 1) {
            Logger.decDepth();
            Logger.msg(name, "Usable goal: " + result.result);
        }
        
        if (result.result != null) {
            inferredGoals.add(result.result);
            new_goals = (SetTerm) new_goals.remove(goal).add(result.result);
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

private ProcessingResult processGoalAndSignature(Term goal, Term sig, Term KB) {
    boolean isKeyValuePair = (goal instanceof KeyValueTerm);
    TupleTerm t_goal = isKeyValuePair ? goal.getKey().asTuple() : goal.asTuple();
    TupleTerm t_sig = isKeyValuePair ? sig.getKey().asTuple() : sig.asTuple();

    List<Term> tuple_result = new ArrayList<>();
    
    // Process each element in the tuple
    for (int i = 0; i < t_goal.size(); i++) {
        Term r = infer(t_goal.get(i), t_sig.get(i), KB);
        if (r == null) {
            return new ProcessingResult(false, null, goal);
        }
        tuple_result.add(r);
    }

    // Handle key-value pair case
    if (isKeyValuePair) {
        Term r = infer(goal.getValue(), sig.getValue(), KB);
        if (r == null) {
            return new ProcessingResult(false, null, goal);
        }
        tuple_result.add(r);
        return new ProcessingResult(true, Term.keyVal(Term.tuple(tuple_result), r), goal);
    } else {
        return new ProcessingResult(true, Term.tuple(tuple_result), goal);
    }
}

private static class ProcessingResult {
    final boolean goalReachable;
    final Term result;
    final Term originalGoal;

    ProcessingResult(boolean goalReachable, Term result, Term originalGoal) {
        this.goalReachable = goalReachable;
        this.result = result;
        this.originalGoal = originalGoal;
    }
}