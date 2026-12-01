public Term apply(Term args) {
    SetTerm g = args.get(PlanningTerm.Goal).asSet();
    SetTerm Q = args.get(Term.sym("query")).asSet();
    Term KB = args.get(Term.sym("kb"));
    
    SetTerm newGoals = g;
    boolean sat = true;
    Set<Term> inferredGoals = new HashSet<>();
    
    for (Term q : Q) {
        QueryResult result = processQuery(q, KB, verbose, name);
        if (!result.isReachable()) {
            sat = false;
        }
        
        if (result.getResult() != null) {
            inferredGoals.add(result.getResult());
            newGoals = (SetTerm) newGoals.remove(result.getOriginalGoal()).add(result.getResult());
        }
    }
    
    if (verbose >= 1) {
        Logger.msg(name, "New set of goals: " + newGoals);
    }
    
    return createResult(sat, newGoals);
}

private QueryResult processQuery(Term q, Term KB, int verbose, String name) {
    if (verbose >= 1) {
        Logger.msg(name, "Query: " + q);
        Logger.incDepth();
    }
    
    Term goal = q.get(0);
    Term sig = q.get(1);
    
    boolean isKeyValuePair = (goal instanceof KeyValueTerm);
    TupleTerm tGoal = extractTuple(goal, isKeyValuePair);
    TupleTerm tSig = extractTuple(sig, isKeyValuePair);
    
    List<Term> tupleResult = new ArrayList<>();
    boolean goalReachable = inferTupleElements(tGoal, tSig, KB, tupleResult, verbose, name);
    
    Term result = null;
    if (goalReachable) {
        result = buildResult(goal, tupleResult, isKeyValuePair, KB, sig, verbose, name);
        if (result == null) {
            goalReachable = false;
        }
    }
    
    if (verbose >= 1) {
        Logger.decDepth();
        Logger.msg(name, "Usable goal: " + result);
    }
    
    return new QueryResult(goal, result, goalReachable);
}

private TupleTerm extractTuple(Term term, boolean isKeyValuePair) {
    if (isKeyValuePair) {
        return term.getKey().asTuple();
    } else {
        return term.asTuple();
    }
}

private boolean inferTupleElements(TupleTerm tGoal, TupleTerm tSig, Term KB, 
                                  List<Term> tupleResult, int verbose, String name) {
    for (int i = 0; i < tGoal.size(); i++) {
        Term r = infer(tGoal.get(i), tSig.get(i), KB);
        if (r != null) {
            tupleResult.add(r);
        } else {
            if (verbose >= 1) {
                Logger.msg(name, "Goal unreachable: " + tGoal);
            }
            return false;
        }
    }
    return true;
}

private Term buildResult(Term goal, List<Term> tupleResult, boolean isKeyValuePair,
                        Term KB, Term sig, int verbose, String name) {
    if (isKeyValuePair) {
        Term r = infer(goal.getValue(), sig.getValue(), KB);
        if (r != null) {
            tupleResult.add(r);
            return Term.keyVal(Term.tuple(tupleResult), r);
        } else {
            if (verbose >= 1) {
                Logger.msg(name, "Goal unreachable: " + goal);
            }
            return null;
        }
    } else {
        return Term.tuple(tupleResult);
    }
}

private Term createResult(boolean sat, SetTerm newGoals) {
    LockableList rList = new LockableList();
    rList.add(Term.keyVal(LogicTerm.SAT, Term.bool(sat)));
    rList.add(Term.keyVal(PlanningTerm.Goal, newGoals));
    return Term.list(rList);
}

private static class QueryResult {
    private final Term originalGoal;
    private final Term result;
    private final boolean reachable;
    
    public QueryResult(Term originalGoal, Term result, boolean reachable) {
        this.originalGoal = originalGoal;
        this.result = result;
        this.reachable = reachable;
    }
    
    public Term getOriginalGoal() { return originalGoal; }
    public Term getResult() { return result; }
    public boolean isReachable() { return reachable; }
}