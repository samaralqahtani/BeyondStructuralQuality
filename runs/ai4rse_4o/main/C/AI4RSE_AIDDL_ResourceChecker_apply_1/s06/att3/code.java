public Term apply(Term args) {
    CollectionTerm initialResources = args.get(0).asCollection();
    ListTerm plan = args.get(1).asList();
    Term constraints = args.get(2);
    SetTerm operators = args.get(3).asSet();

    Map<Term, LinkedList<NumericalTerm>> resourceProfile = initializeResourceProfile(initialResources, constraints);
    boolean consistent = processPlan(plan, operators, resourceProfile, constraints);

    if (verbose) {
        logResourceProfile(consistent, initialResources, constraints, resourceProfile);
    }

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
        profile.add(resourceEntry.getValue().asNum());
        resourceProfile.put(resource, profile);
    }
    return resourceProfile;
}

private boolean processPlan(ListTerm plan, SetTerm operators, Map<Term, LinkedList<NumericalTerm>> resourceProfile, Term constraints) {
    int step = 0;
    boolean consistent = true;

    for (Term action : plan) {
        step++;
        consistent &= processAction(action, operators, resourceProfile, constraints, step);
    }

    return consistent;
}

private boolean processAction(Term action, SetTerm operators, Map<Term, LinkedList<NumericalTerm>> resourceProfile, Term constraints, int step) {
    for (Term operator : operators) {
        if (applyOperator(action, operator, resourceProfile, constraints, step)) {
            return true;
        }
    }
    return false;
}

private boolean applyOperator(Term action, Term operator, Map<Term, LinkedList<NumericalTerm>> resourceProfile, Term constraints, int step) {
    Term operatorName = operator.get(PlanningTerm.Name);
    Substitution substitution = operatorName.match(action);

    if (substitution != null) {
        Term substitutedOperator = operator.substitute(substitution);
        updateResources(substitutedOperator, resourceProfile, constraints);
        propagateUnusedResources(resourceProfile, step);
        return true;
    }

    return false;
}

private void updateResources(Term operator, Map<Term, LinkedList<NumericalTerm>> resourceProfile, Term constraints) {
    for (Term resourceUsage : operator.getOrDefault(Term.sym("resource"), Term.set()).asCollection()) {
        Term resource = resourceUsage.getKey();
        Term change = resourceUsage.getValue();

        validateResourceExists(resource, operator, resourceProfile);

        NumericalTerm current = resourceProfile.get(resource).getLast();
        current = applyChange(current, change);

        validateBounds(resource, current, constraints);

        resourceProfile.get(resource).addLast(current);
    }
}

private void validateResourceExists(Term resource, Term operator, Map<Term, LinkedList<NumericalTerm>> resourceProfile) {
    if (!resourceProfile.containsKey(resource)) {
        throw new IllegalArgumentException("Resource " + resource + " used in action:\n" + operator + "\nnot part of initial resource setting.");
    }
}

private void validateBounds(Term resource, NumericalTerm current, Term constraints) {
    NumericalTerm min = constraints.get(resource).get(Term.sym("min")).asNum();
    NumericalTerm max = constraints.get(resource).get(Term.sym("max")).asNum();

    if (current.greaterThan(max) || current.lessThan(min)) {
        throw new IllegalStateException("Resource " + resource + " out of bounds: " + current);
    }
}

private NumericalTerm applyChange(NumericalTerm current, Term change) {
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

private void propagateUnusedResources(Map<Term, LinkedList<NumericalTerm>> resourceProfile, int step) {
    for (Map.Entry<Term, LinkedList<NumericalTerm>> entry : resourceProfile.entrySet()) {
        LinkedList<NumericalTerm> profile = entry.getValue();
        if (profile.size() < step + 1) {
            profile.add(profile.getLast());
        }
    }
}

private void logResourceProfile(boolean consistent, CollectionTerm initialResources, Term constraints, Map<Term, LinkedList<NumericalTerm>> resourceProfile) {
    Logger.msg(name, "Profile consistent? " + consistent);
    Logger.incDepth();
    for (Term resourceEntry : initialResources) {
        Term resource = resourceEntry.getKey();
        Logger.msg(name, resource + " " + constraints.get(resource) + resourceProfile.get(resource));
    }
    Logger.decDepth();
}