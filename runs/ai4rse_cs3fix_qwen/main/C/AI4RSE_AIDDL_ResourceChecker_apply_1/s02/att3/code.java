public Term apply( Term args ) {
    CollectionTerm r0 = args.get(0).asCollection();
    ListTerm plan = args.get(1).asList();
    Term constraints = args.get(2);
    SetTerm O = args.get(3).asSet();		
    
    ResourceState state = initializeResourceState(r0, constraints);
    
    boolean consistent = executePlan(plan, O, state);
    
    logResults(r0, constraints, state.resource_profile, consistent);

    return Term.bool(consistent);
}

private ResourceState initializeResourceState(CollectionTerm r0, Term constraints) {
    ResourceState state = new ResourceState();
    
    for ( Term r0_entry : r0.asCollection() ) {
        if ( verbose ) {
            Logger.msg(name, "Setting initial resource state: " + r0_entry);
        }
        Term resource = r0_entry.getKey();
        LinkedList<NumericalTerm> profile = new LinkedList<>();
        profile.add((NumericalTerm)r0_entry.getValue());
        state.resource_profile.put(resource, profile);
        
        NumericalTerm min = constraints.get(resource).get(Term.sym("min")).asNum();
        NumericalTerm max = constraints.get(resource).get(Term.sym("max")).asNum();
        
        state.min_value.put(resource, min);
        state.max_value.put(resource, max);
    }
    
    return state;
}

private boolean executePlan(ListTerm plan, SetTerm O, ResourceState state) {
    boolean consistent = true;
    int step = 0;
    
    for ( Term action : plan ) {
        step++;
        Term matchingOperator = findMatchingOperator(action, O);
        if (matchingOperator != null) {
            consistent = processOperator(matchingOperator, state, step, consistent);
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

private boolean processOperator(Term operator, ResourceState state, int step, boolean consistent) {
    CollectionTerm resourceUsages = operator.getOrDefault(Term.sym("resource"), Term.set()).asCollection();
    
    // Process resource changes
    for ( Term r_usage : resourceUsages ) {
        consistent = updateResource(r_usage, operator, state, consistent);
    }
    
    // Advance unused resources
    advanceUnusedResources(state.resource_profile, step);
    
    return consistent;
}

private boolean updateResource(Term r_usage, Term operator, ResourceState state, boolean consistent) {
    Term resource = r_usage.getKey();
    Term change = r_usage.getValue();
    
    if ( !state.resource_profile.containsKey(resource) ) {
        throw new IllegalArgumentException("Resource " + resource + " used in action:\n" + operator + "\nnot part of initial resource setting." );
    }
    
    NumericalTerm current = state.resource_profile.get(resource).getLast();
    NumericalTerm newValue = calculateNewValue(change, current);
    
    if ( isOutOfBounds(newValue, resource, state) ) {
        consistent = false;
    }
    
    state.resource_profile.get(resource).addLast(newValue);
    return consistent;
}

private boolean isOutOfBounds(NumericalTerm value, Term resource, ResourceState state) {
    return value.greaterThan(state.max_value.get(resource)) || 
           value.lessThan(state.min_value.get(resource));
}

private NumericalTerm calculateNewValue(Term change, NumericalTerm current) {
    Term operation = change.get(0);
    NumericalTerm value = (NumericalTerm) change.get(1);
    
    switch (operation.toString()) {
        case "+":
            return current.add(value);
        case "-":
            return current.sub(value);
        case "=":
            return value;
        default:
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

private static class ResourceState {
    final Map<Term, LinkedList<NumericalTerm>> resource_profile = new HashMap<>();
    final Map<Term, NumericalTerm> min_value = new HashMap<>();
    final Map<Term, NumericalTerm> max_value = new HashMap<>();
}