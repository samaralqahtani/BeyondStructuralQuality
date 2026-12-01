public Term apply(Term args) {
    SetTerm g = args.get(PlanningTerm.Goal).asSet();
    SetTerm Q = args.get(Term.sym("query")).asSet();
    TupleTerm O = args.get(Term.sym("ontology")).asTuple();
    
    SetTerm new_goals = g;
    boolean sat = true;
    Set<Term> inferredGoals = new HashSet<>();
    
    for (Term q : Q) {
        QueryProcessor processor = new QueryProcessor(q, O, verbose, name);
        ProcessResult result = processor.process();
        
        if (!result.isReachable()) {
            sat = false;
            break;
        }
        
        logResult(result.getResultTerm());
        
        if (result.getResultTerm() != null) {
            inferredGoals.add(result.getResultTerm());
            new_goals = (SetTerm) new_goals.remove(result.getOriginalGoal()).add(result.getResultTerm());
        }
    }
    
    logFinalGoals(new_goals);
    
    return buildResult(sat, new_goals);
}

private void logResult(Term resultTerm) {
    if (verbose >= 1) {
        Logger.decDepth();
        Logger.msg(name, "Usable goal: " + resultTerm);
    }
}

private void logFinalGoals(SetTerm newGoals) {
    if (verbose >= 1) {
        Logger.msg(name, "New set of goals: " + newGoals);
    }
}

private Term buildResult(boolean sat, SetTerm newGoals) {
    LockableList rList = new LockableList();
    rList.add(Term.keyVal(LogicTerm.SAT, Term.bool(sat)));
    rList.add(Term.keyVal(PlanningTerm.Goal, newGoals));
    return Term.list(rList);
}

private static class QueryProcessor {
    private final Term query;
    private final TupleTerm ontology;
    private final int verbose;
    private final String name;
    private final Term goal;
    private final Term sig;
    private final boolean isKeyValuePair;
    private final TupleTerm tGoal;
    private final TupleTerm tSig;

    QueryProcessor(Term query, TupleTerm ontology, int verbose, String name) {
        this.query = query;
        this.ontology = ontology;
        this.verbose = verbose;
        this.name = name;
        this.goal = query.get(0);
        this.sig = query.get(1);
        this.isKeyValuePair = (goal instanceof KeyValueTerm);
        this.tGoal = isKeyValuePair ? goal.getKey().asTuple() : goal.asTuple();
        this.tSig = isKeyValuePair ? sig.getKey().asTuple() : sig.asTuple();
    }

    ProcessResult process() {
        logQuery();
        
        List<Term> tupleResult = new ArrayList<>();
        if (!processTupleElements(tupleResult)) {
            return new ProcessResult(goal, null, false);
        }
        
        if (isKeyValuePair) {
            return processKeyValue(tupleResult);
        } else {
            return new ProcessResult(goal, Term.tuple(tupleResult), true);
        }
    }

    private void logQuery() {
        if (verbose >= 1) {
            Logger.msg(name, "Query: " + query);
            Logger.incDepth();
        }
    }

    private boolean processTupleElements(List<Term> tupleResult) {
        for (int i = 0; i < tGoal.size(); i++) {
            Term inferred = inferElement(tGoal.get(i), tSig.get(i));
            if (inferred == null) {
                logUnreachableGoal();
                return false;
            }
            tupleResult.add(inferred);
        }
        return true;
    }

    private ProcessResult processKeyValue(List<Term> tupleResult) {
        Term inferred = inferElement(goal.getValue(), sig.getValue());
        if (inferred == null) {
            logUnreachableGoal();
            return new ProcessResult(goal, null, false);
        }
        tupleResult.add(inferred);
        return new ProcessResult(goal, Term.keyVal(Term.tuple(tupleResult)), true);
    }

    private Term inferElement(Term goalElement, Term sigElement) {
        return infer(goalElement, sigElement, ontology);
    }

    private void logUnreachableGoal() {
        if (verbose >= 1) {
            Logger.msg(name, "Goal unreachable: " + goal);
        }
    }
}

private static class ProcessResult {
    private final Term originalGoal;
    private final Term resultTerm;
    private final boolean reachable;

    ProcessResult(Term originalGoal, Term resultTerm, boolean reachable) {
        this.originalGoal = originalGoal;
        this.resultTerm = resultTerm;
        this.reachable = reachable;
    }

    public Term getOriginalGoal() { return originalGoal; }
    public Term getResultTerm() { return resultTerm; }
    public boolean isReachable() { return reachable; }
}