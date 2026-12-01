public Term apply( Term args ) {
    CollectionTerm r0 = args.get(0).asCollection();
    ListTerm plan = args.get(1).asList();
    Term constraints = args.get(2);
    SetTerm O = args.get(3).asSet();        
    
    Map<Term, LinkedList<NumericalTerm>> resource_profile = new HashMap<>();
    Map<Term, NumericalTerm> min_value = new HashMap<>();
    Map<Term, NumericalTerm> max_value = new HashMap<>();
    
    initializeResources(r0, constraints, resource_profile, min_value, max_value);
    
    boolean consistent = executePlan(plan, O, resource_profile, min_value, max_value);
    
    logResults(r0, constraints, resource_profile, consistent);

    return Term.bool(consistent);
}

private void initializeResources(CollectionTerm r0, Term constraints, 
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

private boolean executePlan(ListTerm plan, SetTerm operators,
        Map<Term, LinkedList<NumericalTerm>> resource_profile,
        Map<Term, NumericalTerm> min_value,
        Map<Term, NumericalTerm> max_value) {
    int step = 0;
    boolean consistent = true;
    
    for ( Term action : plan ) {
        step += 1;
        Term matchedOperator = findMatchingOperator(action, operators);
        
        if (matchedOperator != null) {
            consistent = processAction(matchedOperator, resource_profile, 
                                     min_value, max_value, consistent);
        }
        
        advanceUnusedResources(step, resource_profile);
    }
    
    return consistent;
}

private Term findMatchingOperator(Term action, SetTerm operators) {
    for ( Term o : operators ) {
        Term o_name = o.get(PlanningTerm.Name);
        Substitution s = o_name.match(action);
        if ( s != null ) {
            return o.substitute(s);
        }
    }
    return null;
}

private boolean processAction(Term operator,
        Map<Term, LinkedList<NumericalTerm>> resource_profile,
        Map<Term, NumericalTerm> min_value,
        Map<Term, NumericalTerm> max_value,
        boolean consistent) {
    CollectionTerm resourceUsages = operator.getOrDefault(Term.sym("resource"), Term.set()).asCollection();
    
    for ( Term r_usage : resourceUsages ) {
        Term resource = r_usage.getKey();
        Term change = r_usage.getValue();
        
        if ( !resource_profile.containsKey(resource) ) {
            throw new IllegalArgumentException("Resource " + resource + " used in action:\n" + operator + "\nnot part of initial resource setting." );
        }
        
        NumericalTerm current = applyResourceChange(resource_profile.get(resource).getLast(), change);
        
        if ( isOutOfBounds(current, resource, min_value, max_value) ) {
            consistent = false;
        }
        
        resource_profile.get(resource).addLast(current);
    }
    
    return consistent;
}

private NumericalTerm applyResourceChange(NumericalTerm current, Term change) {
    if ( change.get(0).equals(Term.sym("+")) ) {
        return current.add((NumericalTerm)change.get(1));
    } else if ( change.get(0).equals(Term.sym("-")) ) {
        return current.sub((NumericalTerm)change.get(1));
    } else if ( change.get(0).equals(Term.sym("=")) ) {
        return (NumericalTerm)change.get(1);
    } else {
        throw new IllegalArgumentException("Unsupported resource change " + change + ".\n"
                + "\tUse (= n), (+ n), or (- n) to set, increase, or decrese current value to/by numerical n.");
    }
}

private boolean isOutOfBounds(NumericalTerm current, Term resource,
        Map<Term, NumericalTerm> min_value,
        Map<Term, NumericalTerm> max_value) {
    return current.greaterThan(max_value.get(resource)) 
        || current.lessThan(min_value.get(resource));
}

private void advanceUnusedResources(int step, Map<Term, LinkedList<NumericalTerm>> resource_profile) {
    for ( Term resource : resource_profile.keySet() ) {
        if ( resource_profile.get(resource).size() < step+1 ) {
            resource_profile.get(resource).add(resource_profile.get(resource).getLast());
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