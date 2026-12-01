public Term apply( Term args ) {
    CollectionTerm r0 = args.get(0).asCollection();
    ListTerm plan = args.get(1).asList();
    Term constraints = args.get(2);
    SetTerm O = args.get(3).asSet();		
    
    Map<Term, LinkedList<NumericalTerm>> resource_profile = new HashMap<>();
    Map<Term, NumericalTerm> min_value = new HashMap<>();
    Map<Term, NumericalTerm> max_value = new HashMap<>();
    
    initializeResourceState(r0, constraints, resource_profile, min_value, max_value);
    
    boolean consistent = executePlan(plan, O, resource_profile, min_value, max_value);
    
    logResults(r0, constraints, resource_profile, consistent);

    return Term.bool(consistent);
}

private void initializeResourceState(CollectionTerm r0, Term constraints, 
        Map<Term, LinkedList<NumericalTerm>> resource_profile,
        Map<Term, NumericalTerm> min_value, 
        Map<Term, NumericalTerm> max_value) {
    for ( Term r0_entry : r0.asCollection() ) {
        if ( verbose ) {
            Logger.msg(name, "Setting initial resource state: " + r0_entry);
        }
        Term resource = r0_entry.getKey();
        LinkedList<NumericalTerm> profile = new LinkedList<>();
        profile.add((NumericalTerm)r0_entry.getValue());
        resource_profile.put(resource, profile);
        
        NumericalTerm min = constraints.get(resource).get(Term.sym("min")).asNum();
        NumericalTerm max = constraints.get(resource).get(Term.sym("max")).asNum();
        
        min_value.put(resource, min);
        max_value.put(resource, max);
    }
}

private boolean executePlan(ListTerm plan, SetTerm O,
        Map<Term, LinkedList<NumericalTerm>> resource_profile,
        Map<Term, NumericalTerm> min_value,
        Map<Term, NumericalTerm> max_value) {
    boolean consistent = true;
    int step = 0;
    
    for ( Term action : plan ) {
        step++;
        Term matchingOperator = findMatchingOperator(action, O);
        if (matchingOperator != null) {
            consistent = processOperator(matchingOperator, resource_profile, min_value, max_value, step, consistent);
        }
    }
    
    return consistent;
}

private Term findMatchingOperator(Term action, SetTerm O) {
    for ( Term o : O ) {
        Term o_name = o.get(PlanningTerm.Name);
        Substitution s = o_name.match(action);
        if ( s != null ) {
            return o.substitute(s);
        }
    }
    return null;
}

private boolean processOperator(Term operator,
        Map<Term, LinkedList<NumericalTerm>> resource_profile,
        Map<Term, NumericalTerm> min_value,
        Map<Term, NumericalTerm> max_value,
        int step, boolean consistent) {
    
    CollectionTerm resourceUsages = operator.getOrDefault(Term.sym("resource"), Term.set()).asCollection();
    
    // Process resource changes
    for ( Term r_usage : resourceUsages ) {
        consistent = updateResource(r_usage, operator, resource_profile, min_value, max_value, consistent);
    }
    
    // Advance unused resources
    advanceUnusedResources(resource_profile, step);
    
    return consistent;
}

private boolean updateResource(Term r_usage, Term operator,
        Map<Term, LinkedList<NumericalTerm>> resource_profile,
        Map<Term, NumericalTerm> min_value,
        Map<Term, NumericalTerm> max_value,
        boolean consistent) {
    
    Term resource = r_usage.getKey();
    Term change = r_usage.getValue();
    
    if ( !resource_profile.containsKey(resource) ) {
        throw new IllegalArgumentException("Resource " + resource + " used in action:\n" + operator + "\nnot part of initial resource setting." );
    }
    
    NumericalTerm current = resource_profile.get(resource).getLast();
    NumericalTerm newValue = calculateNewValue(change, current);
    
    if ( newValue.greaterThan(max_value.get(resource)) || newValue.lessThan(min_value.get(resource)) ) {
        consistent = false;
    }
    
    resource_profile.get(resource).addLast(newValue);
    return consistent;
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

private void advanceUnusedResources(Map<Term, LinkedList<NumericalTerm>> resource_profile, int step) {
    for ( Term resource : resource_profile.keySet() ) {
        LinkedList<NumericalTerm> profile = resource_profile.get(resource);
        if (profile.size() < step + 1) {
            profile.addLast(profile.getLast());
        }
    }
}

private void logResults(CollectionTerm r0, Term constraints, 
        Map<Term, LinkedList<NumericalTerm>> resource_profile, 
        boolean consistent) {
    if ( verbose ) {
        Logger.msg(name, "Profile consistent? " + consistent);
        Logger.incDepth();
        for ( Term r0_kvp : r0 ) {
            Logger.msg(name, r0_kvp.getKey() + " " + constraints.get(r0_kvp.getKey()) + resource_profile.get(r0_kvp.getKey()));
        }
        Logger.decDepth();
    }
}