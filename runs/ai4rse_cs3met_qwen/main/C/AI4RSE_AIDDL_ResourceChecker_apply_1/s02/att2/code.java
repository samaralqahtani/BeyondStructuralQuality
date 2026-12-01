public Term apply(Term args) {
    CollectionTerm r0 = args.get(0).asCollection();
    ListTerm plan = args.get(1).asList();
    Term constraints = args.get(2);
    SetTerm O = args.get(3).asSet();

    ResourceState state = initializeResourceState(r0, constraints);
    boolean consistent = processPlan(plan, O, state);

    if (verbose) {
        logResourceProfiles(r0, constraints, state.resourceProfile, consistent);
    }

    return Term.bool(consistent);
}

private ResourceState initializeResourceState(CollectionTerm r0, Term constraints) {
    Map<Term, LinkedList<NumericalTerm>> resourceProfile = new HashMap<>();
    Map<Term, NumericalTerm> minValue = new HashMap<>();
    Map<Term, NumericalTerm> maxValue = new HashMap<>();
    
    for (Term r0Entry : r0.asCollection()) {
        if (verbose) {
            Logger.msg(name, "Setting initial resource state: " + r0Entry);
        }
        
        Term resource = r0Entry.getKey();
        LinkedList<NumericalTerm> profile = new LinkedList<>();
        profile.add((NumericalTerm) r0Entry.getValue());
        resourceProfile.put(resource, profile);
        
        NumericalTerm min = constraints.get(resource).get(Term.sym("min")).asNum();
        NumericalTerm max = constraints.get(resource).get(Term.sym("max")).asNum();
        minValue.put(resource, min);
        maxValue.put(resource, max);
    }
    
    return new ResourceState(resourceProfile, minValue, maxValue);
}

private boolean processPlan(ListTerm plan, SetTerm operators, ResourceState state) {
    int step = 0;
    boolean consistent = true;
    
    for (Term action : plan) {
        step++;
        ProcessingResult result = processAction(action, operators, state, step, consistent);
        consistent = result.consistent;
        
        advanceResources(state.resourceProfile, step, result.actionProcessed);
    }
    
    return consistent;
}

private ProcessingResult processAction(Term action, SetTerm operators, 
                                     ResourceState state, int step, boolean consistent) {
    for (Term operator : operators) {
        Term operatorName = operator.get(PlanningTerm.Name);
        Substitution substitution = operatorName.match(action);
        
        if (substitution != null) {
            Term substitutedOperator = operator.substitute(substitution);
            boolean result = processOperatorResources(substitutedOperator, state, consistent);
            return new ProcessingResult(true, result);
        }
    }
    
    return new ProcessingResult(false, consistent);
}

private boolean processOperatorResources(Term operator, ResourceState state, boolean consistent) {
    Term resourceUsage = operator.getOrDefault(Term.sym("resource"), Term.set());
    
    for (Term usage : resourceUsage.asCollection()) {
        Term resource = usage.getKey();
        Term change = usage.getValue();
        
        if (!state.resourceProfile.containsKey(resource)) {
            throw new IllegalArgumentException("Resource " + resource + " used in action:\n" + operator + "\nnot part of initial resource setting.");
        }
        
        LinkedList<NumericalTerm> profile = state.resourceProfile.get(resource);
        NumericalTerm current = profile.getLast();
        NumericalTerm newValue = calculateNewValue(current, change);
        
        if (!isWithinBounds(resource, newValue, state.minValue, state.maxValue)) {
            return false;
        }
        
        profile.addLast(newValue);
    }
    
    return consistent;
}

private NumericalTerm calculateNewValue(NumericalTerm current, Term change) {
    Term operation = change.get(0);
    
    if (operation.equals(Term.sym("+"))) {
        return current.add((NumericalTerm) change.get(1));
    } else if (operation.equals(Term.sym("-"))) {
        return current.sub((NumericalTerm) change.get(1));
    } else if (operation.equals(Term.sym("="))) {
        return (NumericalTerm) change.get(1);
    } else {
        throw new IllegalArgumentException("Unsupported resource change " + change + ".\n"
                + "\tUse (= n), (+ n), or (- n) to set, increase, or decrease current value to/by numerical n.");
    }
}

private boolean isWithinBounds(Term resource, NumericalTerm value,
                              Map<Term, NumericalTerm> minValue,
                              Map<Term, NumericalTerm> maxValue) {
    return !value.greaterThan(maxValue.get(resource)) 
           && !value.lessThan(minValue.get(resource));
}

private void advanceResources(Map<Term, LinkedList<NumericalTerm>> resourceProfile, 
                             int step, boolean actionProcessed) {
    for (Term resource : resourceProfile.keySet()) {
        LinkedList<NumericalTerm> profile = resourceProfile.get(resource);
        if (profile.size() < step + 1) {
            profile.add(profile.getLast());
        }
    }
}

private void logResourceProfiles(CollectionTerm r0, Term constraints, 
                                Map<Term, LinkedList<NumericalTerm>> resourceProfile, 
                                boolean consistent) {
    Logger.msg(name, "Profile consistent? " + consistent);
    Logger.incDepth();
    
    for (Term r0Kvp : r0) {
        Logger.msg(name, r0Kvp.getKey() + " " + constraints.get(r0Kvp.getKey()) + resourceProfile.get(r0Kvp.getKey()));
    }
    
    Logger.decDepth();
}

private static class ResourceState {
    final Map<Term, LinkedList<NumericalTerm>> resourceProfile;
    final Map<Term, NumericalTerm> minValue;
    final Map<Term, NumericalTerm> maxValue;
    
    ResourceState(Map<Term, LinkedList<NumericalTerm>> resourceProfile,
                  Map<Term, NumericalTerm> minValue,
                  Map<Term, NumericalTerm> maxValue) {
        this.resourceProfile = resourceProfile;
        this.minValue = minValue;
        this.maxValue = maxValue;
    }
}

private static class ProcessingResult {
    final boolean actionProcessed;
    final boolean consistent;
    
    ProcessingResult(boolean actionProcessed, boolean consistent) {
        this.actionProcessed = actionProcessed;
        this.consistent = consistent;
    }
}