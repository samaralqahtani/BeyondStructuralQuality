public Term apply(Term args) {
    CollectionTerm r0 = args.get(0).asCollection();
    ListTerm plan = args.get(1).asList();
    Term constraints = args.get(2);
    SetTerm O = args.get(3).asSet();

    Map<Term, LinkedList<NumericalTerm>> resourceProfile = initializeResourceProfiles(r0, constraints);
    Map<Term, NumericalTerm> minValue = new HashMap<>();
    Map<Term, NumericalTerm> maxValue = new HashMap<>();
    
    extractMinMaxValues(r0, constraints, minValue, maxValue);

    boolean consistent = processPlan(plan, O, resourceProfile, minValue, maxValue);

    if (verbose) {
        logResourceProfiles(r0, constraints, resourceProfile, consistent);
    }

    return Term.bool(consistent);
}

private Map<Term, LinkedList<NumericalTerm>> initializeResourceProfiles(CollectionTerm r0, Term constraints) {
    Map<Term, LinkedList<NumericalTerm>> resourceProfile = new HashMap<>();
    
    for (Term r0Entry : r0.asCollection()) {
        if (verbose) {
            Logger.msg(name, "Setting initial resource state: " + r0Entry);
        }
        
        Term resource = r0Entry.getKey();
        LinkedList<NumericalTerm> profile = new LinkedList<>();
        profile.add((NumericalTerm) r0Entry.getValue());
        resourceProfile.put(resource, profile);
    }
    
    return resourceProfile;
}

private void extractMinMaxValues(CollectionTerm r0, Term constraints, 
                                Map<Term, NumericalTerm> minValue, 
                                Map<Term, NumericalTerm> maxValue) {
    for (Term r0Entry : r0.asCollection()) {
        Term resource = r0Entry.getKey();
        NumericalTerm min = constraints.get(resource).get(Term.sym("min")).asNum();
        NumericalTerm max = constraints.get(resource).get(Term.sym("max")).asNum();
        minValue.put(resource, min);
        maxValue.put(resource, max);
    }
}

private boolean processPlan(ListTerm plan, SetTerm O, 
                           Map<Term, LinkedList<NumericalTerm>> resourceProfile,
                           Map<Term, NumericalTerm> minValue,
                           Map<Term, NumericalTerm> maxValue) {
    int step = 0;
    boolean consistent = true;
    
    for (Term action : plan) {
        step++;
        boolean actionMatched = false;
        
        for (Term o : O) {
            Term oName = o.get(PlanningTerm.Name);
            Substitution s = oName.match(action);
            
            if (s != null) {
                actionMatched = true;
                Term oSub = o.substitute(s);
                consistent = processActionResources(oSub, resourceProfile, minValue, maxValue, step, consistent);
                advanceUnusedResources(resourceProfile, step);
                break;
            }
        }
        
        if (!actionMatched) {
            advanceAllResources(resourceProfile, step);
        }
    }
    
    return consistent;
}

private boolean processActionResources(Term oSub, 
                                      Map<Term, LinkedList<NumericalTerm>> resourceProfile,
                                      Map<Term, NumericalTerm> minValue,
                                      Map<Term, NumericalTerm> maxValue,
                                      int step,
                                      boolean consistent) {
    boolean result = consistent;
    Term resourceUsage = oSub.getOrDefault(Term.sym("resource"), Term.set());
    
    for (Term rUsage : resourceUsage.asCollection()) {
        Term resource = rUsage.getKey();
        Term change = rUsage.getValue();
        
        if (!resourceProfile.containsKey(resource)) {
            throw new IllegalArgumentException("Resource " + resource + " used in action:\n" + oSub + "\nnot part of initial resource setting.");
        }
        
        NumericalTerm current = resourceProfile.get(resource).getLast();
        current = calculateNewValue(current, change);
        result = checkResourceBounds(resource, current, minValue, maxValue, result);
        resourceProfile.get(resource).addLast(current);
    }
    
    return result;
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

private boolean checkResourceBounds(Term resource, NumericalTerm current,
                                    Map<Term, NumericalTerm> minValue,
                                    Map<Term, NumericalTerm> maxValue,
                                    boolean consistent) {
    if (current.greaterThan(maxValue.get(resource)) 
        || current.lessThan(minValue.get(resource))) {
        return false;
    }
    return consistent;
}

private void advanceUnusedResources(Map<Term, LinkedList<NumericalTerm>> resourceProfile, int step) {
    for (Term resource : resourceProfile.keySet()) {
        if (resourceProfile.get(resource).size() < step + 1) {
            resourceProfile.get(resource).add(resourceProfile.get(resource).getLast());
        }
    }
}

private void advanceAllResources(Map<Term, LinkedList<NumericalTerm>> resourceProfile, int step) {
    for (Term resource : resourceProfile.keySet()) {
        if (resourceProfile.get(resource).size() < step + 1) {
            resourceProfile.get(resource).add(resourceProfile.get(resource).getLast());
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