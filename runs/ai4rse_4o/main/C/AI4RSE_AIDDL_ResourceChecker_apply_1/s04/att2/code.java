public Term apply(Term args) {
    CollectionTerm initialResources = args.get(0).asCollection();
    ListTerm plan = args.get(1).asList();
    Term constraints = args.get(2);
    SetTerm operators = args.get(3).asSet();

    Map<Term, LinkedList<NumericalTerm>> resourceProfile = initializeResourceProfile(initialResources);
    Map<Term, NumericalTerm> minValues = extractConstraintValues(constraints, "min");
    Map<Term, NumericalTerm> maxValues = extractConstraintValues(constraints, "max");

    boolean consistent = processPlan(plan, operators, resourceProfile, minValues, maxValues);

    if (verbose) {
        logResourceProfileConsistency(consistent, initialResources, constraints, resourceProfile);
    }

    return Term.bool(consistent);
}

private Map<Term, LinkedList<NumericalTerm>> initializeResourceProfile(CollectionTerm initialResources) {
    Map<Term, LinkedList<NumericalTerm>> resourceProfile = new HashMap<>();
    for (Term resourceEntry : initialResources.asCollection()) {
        if (verbose) {
            Logger.msg(name, "Setting initial resource state: " + resourceEntry);
        }
        Term resource = resourceEntry.getKey();
        LinkedList<NumericalTerm> profile = new LinkedList<>();
        profile.add(resourceEntry.getValue().asNum());
        resourceProfile.put(resource, profile);
    }
    return resourceProfile;
}

private Map<Term, NumericalTerm> extractConstraintValues(Term constraints, String key) {
    Map<Term, NumericalTerm> values = new HashMap<>();
    for (Term resource : constraints.asCollection()) {
        values.put(resource.getKey(), constraints.get(resource.getKey()).get(Term.sym(key)).asNum());
    }
    return values;
}

private boolean processPlan(ListTerm plan, SetTerm operators, Map<Term, LinkedList<NumericalTerm>> resourceProfile,
                            Map<Term, NumericalTerm> minValues, Map<Term, NumericalTerm> maxValues) {
    int step = 0;
    boolean consistent = true;

    for (Term action : plan) {
        step++;
        consistent &= processAction(action, operators, resourceProfile, minValues, maxValues, step);
    }
    return consistent;
}

private boolean processAction(Term action, SetTerm operators, Map<Term, LinkedList<NumericalTerm>> resourceProfile,
                              Map<Term, NumericalTerm> minValues, Map<Term, NumericalTerm> maxValues, int step) {
    for (Term operator : operators) {
        if (applyOperator(action, operator, resourceProfile, minValues, maxValues, step)) {
            return true;
        }
    }
    return false;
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

        validateResource(resource, resourceProfile, operator);

        NumericalTerm current = resourceProfile.get(resource).getLast();
        current = applyResourceChange(current, change);

        validateResourceConstraints(current, resource, minValues, maxValues);

        resourceProfile.get(resource).addLast(current);
    }
}

private void validateResource(Term resource, Map<Term, LinkedList<NumericalTerm>> resourceProfile, Term operator) {
    if (!resourceProfile.containsKey(resource)) {
        throw new IllegalArgumentException("Resource " + resource + " used in action:\n" + operator +
                "\nnot part of initial resource setting.");
    }
}

private void validateResourceConstraints(NumericalTerm current, Term resource, Map<Term, NumericalTerm> minValues,
                                         Map<Term, NumericalTerm> maxValues) {
    if (current.greaterThan(maxValues.get(resource)) || current.lessThan(minValues.get(resource))) {
        throw new IllegalStateException("Resource " + resource + " exceeded constraints.");
    }
}

private NumericalTerm applyResourceChange(NumericalTerm current, Term change) {
    switch (change.get(0).toString()) {
        case "+":
            return current.add(change.get(1).asNum());
        case "-":
            return current.sub(change.get(1).asNum());
        case "=":
            return change.get(1).asNum();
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

private void logResourceProfileConsistency(boolean consistent, CollectionTerm initialResources, Term constraints,
                                           Map<Term, LinkedList<NumericalTerm>> resourceProfile) {
    Logger.msg(name, "Profile consistent? " + consistent);
    Logger.incDepth();
    for (Term resourceEntry : initialResources) {
        Term resource = resourceEntry.getKey();
        Logger.msg(name, resource + " " + constraints.get(resource) + resourceProfile.get(resource));
    }
    Logger.decDepth();
}