public Term apply(Term args) {
    CollectionTerm initialResources = args.get(0).asCollection();
    ListTerm plan = args.get(1).asList();
    Term constraints = args.get(2);
    SetTerm operators = args.get(3).asSet();

    ResourceState resourceState = initializeResourceState(initialResources, constraints);
    boolean isConsistent = executePlan(plan, operators, resourceState);

    if (verbose) {
        logResourceState(initialResources, constraints, resourceState, isConsistent);
    }

    return Term.bool(isConsistent);
}

private ResourceState initializeResourceState(CollectionTerm initialResources, Term constraints) {
    ResourceState resourceState = new ResourceState();
    for (Term resourceEntry : initialResources.asCollection()) {
        if (verbose) {
            Logger.msg(name, "Setting initial resource state: " + resourceEntry);
        }
        Term resource = resourceEntry.getKey();
        NumericalTerm initialValue = resourceEntry.getValue().asNum();
        NumericalTerm min = constraints.get(resource).get(Term.sym("min")).asNum();
        NumericalTerm max = constraints.get(resource).get(Term.sym("max")).asNum();

        resourceState.addResource(resource, initialValue, min, max);
    }
    return resourceState;
}

private boolean executePlan(ListTerm plan, SetTerm operators, ResourceState resourceState) {
    int step = 0;

    for (Term action : plan) {
        step++;
        if (!applyOperators(action, operators, resourceState, step)) {
            throw new IllegalArgumentException("No matching operator found for action: " + action);
        }
    }
    return resourceState.isConsistent();
}

private boolean applyOperators(Term action, SetTerm operators, ResourceState resourceState, int step) {
    for (Term operator : operators) {
        if (applyOperator(action, operator, resourceState, step)) {
            return true;
        }
    }
    return false;
}

private boolean applyOperator(Term action, Term operator, ResourceState resourceState, int step) {
    Term operatorName = operator.get(PlanningTerm.Name);
    Substitution substitution = operatorName.match(action);

    if (substitution != null) {
        Term substitutedOperator = operator.substitute(substitution);
        resourceState.updateResources(substitutedOperator);
        resourceState.advanceUnusedResources(step);
        return true;
    }
    return false;
}

private void logResourceState(CollectionTerm initialResources, Term constraints, ResourceState resourceState, boolean isConsistent) {
    Logger.msg(name, "Profile consistent? " + isConsistent);
    Logger.incDepth();
    for (Term resourceEntry : initialResources) {
        Term resource = resourceEntry.getKey();
        Logger.msg(name, resource + " " + constraints.get(resource) + resourceState.getResourceProfile(resource));
    }
    Logger.decDepth();
}

private static class ResourceState {
    private final Map<Term, LinkedList<NumericalTerm>> resourceProfile = new HashMap<>();
    private final Map<Term, NumericalTerm> minValues = new HashMap<>();
    private final Map<Term, NumericalTerm> maxValues = new HashMap<>();
    private boolean consistent = true;

    void addResource(Term resource, NumericalTerm initialValue, NumericalTerm min, NumericalTerm max) {
        LinkedList<NumericalTerm> profile = new LinkedList<>();
        profile.add(initialValue);
        resourceProfile.put(resource, profile);
        minValues.put(resource, min);
        maxValues.put(resource, max);
    }

    void updateResources(Term operator) {
        for (Term resourceUsage : operator.getOrDefault(Term.sym("resource"), Term.set()).asCollection()) {
            Term resource = resourceUsage.getKey();
            Term change = resourceUsage.getValue();

            validateResource(resource, operator);

            NumericalTerm current = resourceProfile.get(resource).getLast();
            current = applyResourceChange(current, change);

            if (current.greaterThan(maxValues.get(resource)) || current.lessThan(minValues.get(resource))) {
                consistent = false;
            }

            resourceProfile.get(resource).addLast(current);
        }
    }

    void advanceUnusedResources(int step) {
        for (Term resource : resourceProfile.keySet()) {
            LinkedList<NumericalTerm> profile = resourceProfile.get(resource);
            if (profile.size() < step + 1) {
                profile.add(profile.getLast());
            }
        }
    }

    LinkedList<NumericalTerm> getResourceProfile(Term resource) {
        return resourceProfile.get(resource);
    }

    boolean isConsistent() {
        return consistent;
    }

    private void validateResource(Term resource, Term operator) {
        if (!resourceProfile.containsKey(resource)) {
            throw new IllegalArgumentException("Resource " + resource + " used in action:\n" + operator + "\nnot part of initial resource setting.");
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
                throw new IllegalArgumentException("Unsupported resource change " + change + ". Use (= n), (+ n), or (- n).");
        }
    }
}