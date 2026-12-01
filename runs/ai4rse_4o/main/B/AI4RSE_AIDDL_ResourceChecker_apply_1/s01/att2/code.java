public Term apply(Term args) {
    CollectionTerm r0 = args.get(0).asCollection();
    ListTerm plan = args.get(1).asList();
    Term constraints = args.get(2);
    SetTerm O = args.get(3).asSet();

    Map<Term, LinkedList<NumericalTerm>> resourceProfile = initializeResourceProfile(r0);
    Map<Term, NumericalTerm> minValue = extractConstraintValues(constraints, "min");
    Map<Term, NumericalTerm> maxValue = extractConstraintValues(constraints, "max");

    boolean consistent = processPlan(plan, O, resourceProfile, minValue, maxValue);

    if (verbose) {
        logResourceProfileConsistency(consistent, r0, constraints, resourceProfile);
    }

    return Term.bool(consistent);
}

private Map<Term, LinkedList<NumericalTerm>> initializeResourceProfile(CollectionTerm r0) {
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
        consistent &= processAction(action, O, resourceProfile, minValue, maxValue, step);
    }
    return consistent;
}

private boolean processAction(Term action, SetTerm O, Map<Term, LinkedList<NumericalTerm>> resourceProfile,
                              Map<Term, NumericalTerm> minValue, Map<Term, NumericalTerm> maxValue, int step) {
    for (Term operator : O) {
        if (applyOperator(action, operator, resourceProfile, minValue, maxValue, step)) {
            return true;
        }
    }
    return false;
}

private boolean applyOperator(Term action, Term operator, Map<Term, LinkedList<NumericalTerm>> resourceProfile,
                              Map<Term, NumericalTerm> minValue, Map<Term, NumericalTerm> maxValue, int step) {
    Term operatorName = operator.get(PlanningTerm.Name);
    Substitution substitution = operatorName.match(action);

    if (substitution != null) {
        Term substitutedOperator = operator.substitute(substitution);
        updateResourceProfile(substitutedOperator, resourceProfile, minValue, maxValue);
        advanceUnusedResources(resourceProfile, step);
        return true;
    }
    return false;
}

private void updateResourceProfile(Term operator, Map<Term, LinkedList<NumericalTerm>> resourceProfile,
                                   Map<Term, NumericalTerm> minValue, Map<Term, NumericalTerm> maxValue) {
    for (Term resourceUsage : operator.getOrDefault(Term.sym("resource"), Term.set()).asCollection()) {
        Term resource = resourceUsage.getKey();
        Term change = resourceUsage.getValue();

        validateResource(resource, resourceProfile, operator);

        NumericalTerm current = resourceProfile.get(resource).getLast();
        current = applyResourceChange(current, change);

        validateResourceBounds(resource, current, minValue, maxValue);

        resourceProfile.get(resource).addLast(current);
    }
}

private void validateResource(Term resource, Map<Term, LinkedList<NumericalTerm>> resourceProfile, Term operator) {
    if (!resourceProfile.containsKey(resource)) {
        throw new IllegalArgumentException("Resource " + resource + " used in action:\n" + operator +
                "\nnot part of initial resource setting.");
    }
}

private void validateResourceBounds(Term resource, NumericalTerm current, Map<Term, NumericalTerm> minValue,
                                    Map<Term, NumericalTerm> maxValue) {
    if (current.greaterThan(maxValue.get(resource)) || current.lessThan(minValue.get(resource))) {
        throw new IllegalStateException("Resource value out of bounds for resource: " + resource);
    }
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
        if (resourceProfile.get(resource).size() < step + 1) {
            resourceProfile.get(resource).add(resourceProfile.get(resource).getLast());
        }
    }
}

private void logResourceProfileConsistency(boolean consistent, CollectionTerm r0, Term constraints,
                                           Map<Term, LinkedList<NumericalTerm>> resourceProfile) {
    Logger.msg(name, "Profile consistent? " + consistent);
    Logger.incDepth();
    for (Term r0Entry : r0) {
        Logger.msg(name, r0Entry.getKey() + " " + constraints.get(r0Entry.getKey()) +
                resourceProfile.get(r0Entry.getKey()));
    }
    Logger.decDepth();
}