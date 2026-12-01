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

        GoalProcessingResult result = processGoal(goal, sig, KB);
        
        if (!result.isReachable) {
            sat = false;
            if (verbose >= 1) {
                Logger.msg(name, "Goal unreachable: " + goal);
            }
            if (verbose >= 1) {
                Logger.decDepth();
            }
            break;
        }

        if (verbose >= 1) {
            Logger.decDepth();
            Logger.msg(name, "Usable goal: " + result.processedGoal);
        }
        
        if (result.processedGoal != null) {
            inferredGoals.add(result.processedGoal);
            new_goals = (SetTerm) new_goals.remove(goal).add(result.processedGoal);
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

private GoalProcessingResult processGoal(Term goal, Term sig, Term KB) {
    boolean isKeyValuePair = (goal instanceof KeyValueTerm);
    TupleTerm t_goal = isKeyValuePair ? goal.getKey().asTuple() : goal.asTuple();
    TupleTerm t_sig = isKeyValuePair ? sig.getKey().asTuple() : sig.asTuple();

    List<Term> tupleResult = new ArrayList<>();
    
    // Process each element in the tuple
    for (int i = 0; i < t_goal.size(); i++) {
        Term inferred = infer(t_goal.get(i), t_sig.get(i), KB);
        if (inferred == null) {
            return new GoalProcessingResult(false, null);
        }
        tupleResult.add(inferred);
    }

    // Handle key-value pair case
    if (isKeyValuePair) {
        Term valueResult = infer(goal.getValue(), sig.getValue(), KB);
        if (valueResult == null) {
            return new GoalProcessingResult(false, null);
        }
        tupleResult.add(valueResult);
        return new GoalProcessingResult(true, Term.keyVal(Term.tuple(tupleResult), valueResult));
    } else {
        return new GoalProcessingResult(true, Term.tuple(tupleResult));
    }
}

private static class GoalProcessingResult {
    final boolean isReachable;
    final Term processedGoal;

    GoalProcessingResult(boolean isReachable, Term processedGoal) {
        this.isReachable = isReachable;
        this.processedGoal = processedGoal;
    }
}