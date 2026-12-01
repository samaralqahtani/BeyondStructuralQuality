public Term apply(Term args) {
    CollectionTerm initialResources = args.get(0).asCollection();
    ListTerm plan = args.get(1).asList();
    Term constraints = args.get(2);
    SetTerm operators = args.get(3).asSet();

    ResourceState resourceState = initializeResourceState(initialResources, constraints);
    boolean isConsistent = processPlan(plan, operators, resourceState);

    if (verbose) {
        logResourceState(initialResources, constraints, resourceState, isConsistent);
    }

    return Term.bool(isConsistent);
}

private ResourceState initializeResourceState(CollectionTerm initialResources, Term constraints) {
    ResourceState resourceState = new ResourceState();
    for (Term resourceEntry : initialResources.asCollection()) {
        logVerbose("Setting initial resource state: " + resourceEntry);
        Term resource = resourceEntry.getKey();
        NumericalTerm initialValue = resourceEntry.getValue().asNum();
        NumericalTerm min = constraints.get(resource).get(Term.sym("min")).asNum();
        NumericalTerm max = constraints.get(resource).get(Term.sym("max")).asNum();

        resourceState.addResource(resource, initialValue, min, max);
    }
    return resourceState;
}

private boolean processPlan(ListTerm plan, SetTerm operators, ResourceState resourceState) {
    int step = 0;
    boolean consistent = true;

    for (Term action : plan) {
        step++;
        consistent &= processAction(action, operators, resourceState, step);
    }
    return consistent;
}

private boolean processAction(Term action, SetTerm operators, ResourceState resourceState, int step) {
    for (Term operator : operators) {
        Term operatorName = operator.get(PlanningTerm.Name);
        Substitution substitution = operatorName.match(action);

        if (substitution != null) {
            Term substitutedOperator = operator.substitute(substitution);
            return processOperator(substitutedOperator, resourceState, step);
        }
    }
    return true;
}

private boolean processOperator(Term operator, ResourceState resourceState, int step) {
    boolean consistent = true;

    for (Term resourceUsage : operator.getOrDefault(Term.sym("resource"), Term.set()).asCollection()) {
        Term resource = resourceUsage.getKey();
        Term change = resourceUsage.getValue();

        if (!resourceState.hasResource(resource)) {
            throw new IllegalArgumentException("Resource " + resource + " used in action:\n" + operator + "\nnot part of initial resource setting.");
        }

        NumericalTerm updatedValue = applyResourceChange(resourceState.getCurrentValue(resource), change);

        if (!resourceState.isWithinBounds(resource, updatedValue)) {
            consistent = false;
        }

        resourceState.updateResource(resource, updatedValue);
    }

    resourceState.advanceUnusedResources(step);
    return consistent;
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

private void logResourceState(CollectionTerm initialResources, Term constraints, ResourceState resourceState, boolean isConsistent) {
    Logger.msg(name, "Profile consistent? " + isConsistent);
    Logger.incDepth();
    for (Term resourceEntry : initialResources) {
        Term resource = resourceEntry.getKey();
        Logger.msg(name, resource + " " + constraints.get(resource) + resourceState.getProfile(resource));
    }
    Logger.decDepth();
}

private void logVerbose(String message) {
    if (verbose) {
        Logger.msg(name, message);
    }
}

// Helper class to encapsulate resource state management
private static class ResourceState {
    private final Map<Term, LinkedList<NumericalTerm>> resourceProfile = new HashMap<>();
    private final Map<Term, NumericalTerm> minValues = new HashMap<>();
    private final Map<Term, NumericalTerm> maxValues = new HashMap<>();

    void addResource(Term resource, NumericalTerm initialValue, NumericalTerm min, NumericalTerm max) {
        LinkedList<NumericalTerm> profile = new LinkedList<>();
        profile.add(initialValue);
        resourceProfile.put(resource, profile);
        minValues.put(resource, min);
        maxValues.put(resource, max);
    }

    boolean hasResource(Term resource) {
        return resourceProfile.containsKey(resource);
    }

    NumericalTerm getCurrentValue(Term resource) {
        return resourceProfile.get(resource).getLast();
    }

    boolean isWithinBounds(Term resource, NumericalTerm value) {
        return !value.greaterThan(maxValues.get(resource)) && !value.lessThan(minValues.get(resource));
    }

    void updateResource(Term resource, NumericalTerm value) {
        resourceProfile.get(resource).addLast(value);
    }

    void advanceUnusedResources(int step) {
        for (Term resource : resourceProfile.keySet()) {
            LinkedList<NumericalTerm> profile = resourceProfile.get(resource);
            if (profile.size() < step + 1) {
                profile.add(profile.getLast());
            }
        }
    }

    LinkedList<NumericalTerm> getProfile(Term resource) {
        return resourceProfile.get(resource);
    }
}