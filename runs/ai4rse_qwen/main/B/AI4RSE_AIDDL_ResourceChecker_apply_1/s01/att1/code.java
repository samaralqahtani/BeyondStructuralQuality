public Term apply(Term args) {
    CollectionTerm r0 = args.get(0).asCollection();
    ListTerm plan = args.get(1).asList();
    Term constraints = args.get(2);
    SetTerm O = args.get(3).asSet();

    Map<Term, LinkedList<NumericalTerm>> resourceProfile = initializeResourceProfiles(r0, constraints);
    Map<Term, NumericalTerm> minValue = new HashMap<>();
    Map<Term, NumericalTerm> maxValue = new HashMap<>();
    
    populateResourceBounds(constraints, r0, minValue, maxValue);

    boolean consistent = updateResourceProfiles(plan, O, resourceProfile, minValue, maxValue);
    
    logResults(resourceProfile, constraints, r0, consistent);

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

private void populateResourceBounds(Term constraints, CollectionTerm r0, 
                                   Map<Term, NumericalTerm> minValue, 
                                   Map<Term, NumericalTerm> maxValue) {
    for (Term r0Entry : r0) {
        Term resource = r0Entry.getKey();
        NumericalTerm min = constraints.get(resource).get(Term.sym("min")).asNum();
        NumericalTerm max = constraints.get(resource).get(Term.sym("max")).asNum();
        minValue.put(resource, min);
        maxValue.put(resource, max);
    }
}

private boolean updateResourceProfiles(ListTerm plan, SetTerm O, 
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
                consistent = processResourceUsage(oSub, resourceProfile, minValue, maxValue, consistent);
                advanceUnusedResources(resourceProfile, step);
                break;
            }
        }
    }
    
    return consistent;
}

private boolean processResourceUsage(Term oSub, 
                                    Map<Term, LinkedList<NumericalTerm>> resourceProfile,
                                    Map<Term, NumericalTerm> minValue,
                                    Map<Term, NumericalTerm> maxValue,
                                    boolean consistent) {
    boolean result = consistent;
    
    for (Term rUsage : oSub.getOrDefault(Term.sym("resource"), Term.set()).asCollection()) {
        Term resource = rUsage.getKey();
        Term change = rUsage.getValue();
        
        if (!resourceProfile.containsKey(resource)) {
            throw new IllegalArgumentException("Resource " + resource + " used in action:\n" + oSub + "\nnot part of initial resource setting.");
        }
        
        NumericalTerm current = resourceProfile.get(resource).getLast();
        current = calculateNewValue(change, current);
        
        if (current.greaterThan(maxValue.get(resource)) || current.lessThan(minValue.get(resource))) {
            result = false;
        }
        
        resourceProfile.get(resource).addLast(current);
    }
    
    return result;
}

private NumericalTerm calculateNewValue(Term change, NumericalTerm current) {
    Term operation = change.get(0);
    NumericalTerm value = (NumericalTerm) change.get(1);
    
    if (operation.equals(Term.sym("+"))) {
        return current.add(value);
    } else if (operation.equals(Term.sym("-"))) {
        return current.sub(value);
    } else if (operation.equals(Term.sym("="))) {
        return value;
    } else {
        throw new IllegalArgumentException("Unsupported resource change " + change + ".\n"
                + "\tUse (= n), (+ n), or (- n) to set, increase, or decrease current value to/by numerical n.");
    }
}

private void advanceUnusedResources(Map<Term, LinkedList<NumericalTerm>> resourceProfile, int step) {
    for (Term resource : resourceProfile.keySet()) {
        if (resourceProfile.get(resource).size() < step + 1) {
            resourceProfile.get(resource).add(resourceProfile.get(resource).getLast());
        }
    }
}

private void logResults(Map<Term, LinkedList<NumericalTerm>> resourceProfile, 
                       Term constraints, CollectionTerm r0, boolean consistent) {
    if (verbose) {
        Logger.msg(name, "Profile consistent? " + consistent);
        Logger.incDepth();
        for (Term r0Kvp : r0) {
            Logger.msg(name, r0Kvp.getKey() + " " + constraints.get(r0Kvp.getKey()) + resourceProfile.get(r0Kvp.getKey()));
        }
        Logger.decDepth();
    }
}