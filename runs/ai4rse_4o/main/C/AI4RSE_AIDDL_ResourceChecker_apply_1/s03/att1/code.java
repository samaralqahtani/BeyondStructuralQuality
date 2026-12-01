public Term apply(Term args) {
    CollectionTerm r0 = args.get(0).asCollection();
    ListTerm plan = args.get(1).asList();
    Term constraints = args.get(2);
    SetTerm O = args.get(3).asSet();

    Map<Term, LinkedList<NumericalTerm>> resourceProfile = initializeResourceProfile(r0, constraints);
    Map<Term, NumericalTerm> minValue = extractConstraintValues(constraints, "min");
    Map<Term, NumericalTerm> maxValue = extractConstraintValues(constraints, "max");

    boolean consistent = processPlan(plan, O, resourceProfile, minValue, maxValue);

    if (verbose) {
        logResourceProfileConsistency(consistent, r0, constraints, resourceProfile);
    }

    return Term.bool(consistent);
}

private Map<Term, LinkedList<NumericalTerm>> initializeResourceProfile(CollectionTerm r0, Term constraints) {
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

private Map<Term, NumericalTerm> extractConstraintValues(Term constraints, String key) {
    Map<Term, NumericalTerm> values = new HashMap<>();
    for (Term resource : constraints.asCollection()) {
        NumericalTerm value = constraints.get(resource).get(Term.sym(key)).asNum();
        values.put(resource, value);
    }
    return values;
}

private boolean processPlan(ListTerm plan, SetTerm O, Map<Term, LinkedList<NumericalTerm>> resourceProfile,
                            Map<Term, NumericalTerm> minValue, Map<Term, NumericalTerm> maxValue) {
    int step = 0;
    boolean consistent = true;

    for (Term action : plan) {
        step++;
        for (Term o : O) {
            Term oName = o.get(PlanningTerm.Name);
            Substitution s = oName.match(action);
            if (s != null) {
                Term oSub = o.substitute(s);
                consistent = updateResourceProfile(oSub, resourceProfile, minValue, maxValue, step) && consistent;
                advanceUnusedResources(resourceProfile, step);
                break;
            }
        }
    }
    return consistent;
}

private boolean updateResourceProfile(Term oSub, Map<Term, LinkedList<NumericalTerm>> resourceProfile,
                                      Map<Term, NumericalTerm> minValue, Map<Term, NumericalTerm> maxValue, int step) {
    boolean consistent = true;

    for (Term rUsage : oSub.getOrDefault(Term.sym("resource"), Term.set()).asCollection()) {
        Term resource = rUsage.getKey();
        Term change = rUsage.getValue();

        if (!resourceProfile.containsKey(resource)) {
            throw new IllegalArgumentException("Resource " + resource + " used in action:\n" + oSub +
                    "\nnot part of initial resource setting.");
        }

        NumericalTerm current = resourceProfile.get(resource).getLast();
        current = applyResourceChange(current, change);

        if (current.greaterThan(maxValue.get(resource)) || current.lessThan(minValue.get(resource))) {
            consistent = false;
        }

        resourceProfile.get(resource).addLast(current);
    }
    return consistent;
}

private NumericalTerm applyResourceChange(NumericalTerm current, Term change) {
    switch (change.get(0).toString()) {
        case "+":
            return current.add((NumericalTerm) change.get(1));
        case "-":
            return current.sub((NumericalTerm) change.get(1));
        case "=":
            return (NumericalTerm) change.get(1);
        default:
            throw new IllegalArgumentException("Unsupported resource change " + change + ".\n"
                    + "\tUse (= n), (+ n), or (- n) to set, increase, or decrease current value to/by numerical n.");
    }
}

private void advanceUnusedResources(Map<Term, LinkedList<NumericalTerm>> resourceProfile, int step) {
    for (Term resource : resourceProfile.keySet()) {
        LinkedList<NumericalTerm> profile = resourceProfile.get(resource);
        if (profile.size() < step + 1) {
            profile.add(profile.getLast());
        }
    }
}

private void logResourceProfileConsistency(boolean consistent, CollectionTerm r0, Term constraints,
                                           Map<Term, LinkedList<NumericalTerm>> resourceProfile) {
    Logger.msg(name, "Profile consistent? " + consistent);
    Logger.incDepth();
    for (Term r0Kvp : r0) {
        Logger.msg(name, r0Kvp.getKey() + " " + constraints.get(r0Kvp.getKey()) + resourceProfile.get(r0Kvp.getKey()));
    }
    Logger.decDepth();
}