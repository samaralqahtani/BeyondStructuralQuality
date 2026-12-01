public Term apply(Term args) {
    CollectionTerm initialResources = args.get(0).asCollection();
    ListTerm plan = args.get(1).asList();
    Term constraints = args.get(2);
    SetTerm operators = args.get(3).asSet();

    ResourceManager resourceManager = initializeResourceManager(initialResources, constraints);

    boolean consistent = processPlan(plan, operators, resourceManager);

    logResourceProfile(initialResources, constraints, resourceManager, consistent);

    return Term.bool(consistent);
}

private ResourceManager initializeResourceManager(CollectionTerm initialResources, Term constraints) {
    ResourceManager resourceManager = new ResourceManager();

    for (Term resourceEntry : initialResources.asCollection()) {
        if (verbose) {
            Logger.msg(name, "Setting initial resource state: " + resourceEntry);
        }

        Term resource = resourceEntry.getKey();
        NumericalTerm initialValue = (NumericalTerm) resourceEntry.getValue();
        NumericalTerm min = constraints.get(resource).get(Term.sym("min")).asNum();
        NumericalTerm max = constraints.get(resource).get(Term.sym("max")).asNum();

        resourceManager.addResource(resource, initialValue, min, max);
    }

    return resourceManager;
}

private boolean processPlan(ListTerm plan, SetTerm operators, ResourceManager resourceManager) {
    int step = 0;
    boolean consistent = true;

    for (Term action : plan) {
        step++;
        boolean actionProcessed = processAction(action, operators, resourceManager, step);

        if (!actionProcessed) {
            throw new IllegalArgumentException("Action " + action + " does not match any operator.");
        }

        consistent = consistent && resourceManager.isConsistent();
    }

    return consistent;
}

private boolean processAction(Term action, SetTerm operators, ResourceManager resourceManager, int step) {
    for (Term operator : operators) {
        Term operatorName = operator.get(PlanningTerm.Name);
        Substitution substitution = operatorName.match(action);

        if (substitution != null) {
            Term substitutedOperator = operator.substitute(substitution);
            resourceManager.updateResources(substitutedOperator, step);
            return true;
        }
    }
    return false;
}

private void logResourceProfile(CollectionTerm initialResources, Term constraints, ResourceManager resourceManager, boolean consistent) {
    if (verbose) {
        Logger.msg(name, "Profile consistent? " + consistent);
        Logger.incDepth();

        for (Term resourceEntry : initialResources) {
            Term resource = resourceEntry.getKey();
            Logger.msg(name, resource + " " + constraints.get(resource) + resourceManager.getResourceProfile(resource));
        }

        Logger.decDepth();
    }
}

// Helper class to manage resources and their profiles
private static class ResourceManager {
    private final Map<Term, LinkedList<NumericalTerm>> resourceProfiles = new HashMap<>();
    private final Map<Term, NumericalTerm> minValues = new HashMap<>();
    private final Map<Term, NumericalTerm> maxValues = new HashMap<>();

    void addResource(Term resource, NumericalTerm initialValue, NumericalTerm min, NumericalTerm max) {
        LinkedList<NumericalTerm> profile = new LinkedList<>();
        profile.add(initialValue);
        resourceProfiles.put(resource, profile);
        minValues.put(resource, min);
        maxValues.put(resource, max);
    }

    void updateResources(Term operator, int step) {
        for (Term resourceUsage : operator.getOrDefault(Term.sym("resource"), Term.set()).asCollection()) {
            Term resource = resourceUsage.getKey();
            Term change = resourceUsage.getValue();

            if (!resourceProfiles.containsKey(resource)) {
                throw new IllegalArgumentException("Resource " + resource + " used in operator:\n" + operator + "\nnot part of initial resource setting.");
            }

            NumericalTerm current = resourceProfiles.get(resource).getLast();
            current = applyChange(current, change);

            if (current.greaterThan(maxValues.get(resource)) || current.lessThan(minValues.get(resource))) {
                resourceProfiles.get(resource).addLast(current);
            }

            resourceProfiles.get(resource).addLast(current);
        }

        advanceUnusedResources(step);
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
                throw new IllegalArgumentException("Unsupported resource change " + change + ". Use (= n), (+ n), or (- n) to set, increase, or decrease current value to/by numerical n.");
        }
    }

    private void advanceUnusedResources(int step) {
        for (Term resource : resourceProfiles.keySet()) {
            LinkedList<NumericalTerm> profile = resourceProfiles.get(resource);
            if (profile.size() < step + 1) {
                profile.add(profile.getLast());
            }
        }
    }

    boolean isConsistent() {
        for (Term resource : resourceProfiles.keySet()) {
            NumericalTerm current = resourceProfiles.get(resource).getLast();
            if (current.greaterThan(maxValues.get(resource)) || current.lessThan(minValues.get(resource))) {
                return false;
            }
        }
        return true;
    }

    LinkedList<NumericalTerm> getResourceProfile(Term resource) {
        return resourceProfiles.get(resource);
    }
}