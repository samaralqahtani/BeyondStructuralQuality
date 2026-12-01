public Term apply(Term args) {
    CollectionTerm initialResources = args.get(0).asCollection();
    ListTerm plan = args.get(1).asList();
    Term constraints = args.get(2);
    SetTerm operators = args.get(3).asSet();

    Map<Term, LinkedList<NumericalTerm>> resourceProfile = initializeResourceProfile(initialResources, constraints);
    Map<Term, NumericalTerm> minValues = extractConstraintValues(constraints, "min");
    Map<Term, NumericalTerm> maxValues = extractConstraintValues(constraints, "max");

    boolean consistent = processPlan(plan, operators, resourceProfile, minValues, maxValues);

    logResourceProfile(initialResources, constraints, resourceProfile, consistent);

    return Term.bool(consistent);
}

private Map<Term, LinkedList<NumericalTerm>> initializeResourceProfile(CollectionTerm initialResources, Term constraints) {
    Map<Term, LinkedList<NumericalTerm>> resourceProfile = new HashMap<>();
    for (Term resourceEntry : initialResources.asCollection()) {
        if (verbose) {
            Logger.msg(name, "Setting initial resource state: " + resourceEntry);
        }
        Term resource = resourceEntry.getKey();
        LinkedList<NumericalTerm> profile = new LinkedList<>();
        profile.add((NumericalTerm) resourceEntry.getValue());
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

private boolean processPlan(ListTerm plan, SetTerm operators, Map<Term, LinkedList<NumericalTerm>> resourceProfile,
                            Map<Term, NumericalTerm> minValues, Map<Term, NumericalTerm> maxValues) {
    int step = 0;
    boolean consistent = true;

    for (Term action : plan) {
        step++;
        for (Term operator : operators) {
            if (applyOperator(action, operator, resourceProfile, minValues, maxValues, step)) {
                break;
            }
        }
    }
    return consistent;
}

private boolean applyOperator(Term action, Term operator, Map<Term, LinkedList<NumericalTerm>> resourceProfile,
                              Map<Term, NumericalTerm> minValues, Map<Term, NumericalTerm> maxValues, int step) {
    Term operatorName = operator.get(PlanningTerm.Name);
    Substitution substitution = operatorName.match(action);

    if (substitution != null) {
        Term substitutedOperator = operator.substitute(substitution);
        updateResourceProfile(substitutedOperator, resourceProfile, minValues, maxValues);
        advanceUnusedResources(resourceProfile, step);
        return true;
    }
    return false;
}

private void updateResourceProfile(Term operator, Map<Term, LinkedList<NumericalTerm>> resourceProfile,
                                   Map<Term, NumericalTerm> minValues, Map<Term, NumericalTerm> maxValues) {
    for (Term resourceUsage : operator.getOrDefault(Term.sym("resource"), Term.set()).asCollection()) {
        Term resource = resourceUsage.getKey();
        Term change = resourceUsage.getValue();

        if (!resourceProfile.containsKey(resource)) {
            throw new IllegalArgumentException("Resource " + resource + " used in action:\n" + operator +
                    "\nnot part of initial resource setting.");
        }

        NumericalTerm current = resourceProfile.get(resource).getLast();
        current = applyChange(current, change);

        if (current.greaterThan(maxValues.get(resource)) || current.lessThan(minValues.get(resource))) {
            throw new IllegalStateException("Resource profile inconsistent for resource: " + resource);
        }

        resourceProfile.get(resource).addLast(current);
    }
}

private NumericalTerm applyChange(NumericalTerm current, Term change) {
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

private void logResourceProfile(CollectionTerm initialResources, Term constraints,
                                Map<Term, LinkedList<NumericalTerm>> resourceProfile, boolean consistent) {
    if (verbose) {
        Logger.msg(name, "Profile consistent? " + consistent);
        Logger.incDepth();
        for (Term resourceEntry : initialResources) {
            Logger.msg(name, resourceEntry.getKey() + " " + constraints.get(resourceEntry.getKey()) +
                    resourceProfile.get(resourceEntry.getKey()));
        }
        Logger.decDepth();
    }
}