public Term apply(Term args) {
    CollectionTerm initialResources = args.get(0).asCollection();
    ListTerm plan = args.get(1).asList();
    Term constraints = args.get(2);
    SetTerm operators = args.get(3).asSet();

    ResourceManager resourceManager = new ResourceManager(initialResources, constraints);

    boolean consistent = processPlan(plan, operators, resourceManager);

    logResourceProfile(initialResources, constraints, resourceManager, consistent);

    return Term.bool(consistent);
}

private boolean processPlan(ListTerm plan, SetTerm operators, ResourceManager resourceManager) {
    int step = 0;
    boolean consistent = true;

    for (Term action : plan) {
        step++;
        for (Term operator : operators) {
            if (applyOperator(action, operator, resourceManager, step)) {
                consistent = resourceManager.isConsistent();
                break;
            }
        }
    }
    return consistent;
}

private boolean applyOperator(Term action, Term operator, ResourceManager resourceManager, int step) {
    Term operatorName = operator.get(PlanningTerm.Name);
    Substitution substitution = operatorName.match(action);

    if (substitution != null) {
        Term substitutedOperator = operator.substitute(substitution);
        resourceManager.updateResources(substitutedOperator, step);
        return true;
    }
    return false;
}

private void logResourceProfile(CollectionTerm initialResources, Term constraints,
                                ResourceManager resourceManager, boolean consistent) {
    if (verbose) {
        Logger.msg(name, "Profile consistent? " + consistent);
        Logger.incDepth();
        for (Term resourceEntry : initialResources) {
            Logger.msg(name, resourceEntry.getKey() + " " + constraints.get(resourceEntry.getKey()) +
                    resourceManager.getResourceProfile(resourceEntry.getKey()));
        }
        Logger.decDepth();
    }
}

class ResourceManager {
    private final Map<Term, LinkedList<NumericalTerm>> resourceProfile = new HashMap<>();
    private final Map<Term, NumericalTerm> minValues = new HashMap<>();
    private final Map<Term, NumericalTerm> maxValues = new HashMap<>();
    private boolean consistent = true;

    public ResourceManager(CollectionTerm initialResources, Term constraints) {
        initializeResourceProfile(initialResources, constraints);
    }

    private void initializeResourceProfile(CollectionTerm initialResources, Term constraints) {
        for (Term resourceEntry : initialResources.asCollection()) {
            if (verbose) {
                Logger.msg(name, "Setting initial resource state: " + resourceEntry);
            }
            Term resource = resourceEntry.getKey();
            LinkedList<NumericalTerm> profile = new LinkedList<>();
            profile.add((NumericalTerm) resourceEntry.getValue());
            resourceProfile.put(resource, profile);

            NumericalTerm min = constraints.get(resource).get(Term.sym("min")).asNum();
            NumericalTerm max = constraints.get(resource).get(Term.sym("max")).asNum();

            minValues.put(resource, min);
            maxValues.put(resource, max);
        }
    }

    public void updateResources(Term operator, int step) {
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
                consistent = false;
            }

            resourceProfile.get(resource).addLast(current);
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
                throw new IllegalArgumentException("Unsupported resource change " + change + ".\n"
                        + "\tUse (= n), (+ n), or (- n) to set, increase, or decrease current value to/by numerical n.");
        }
    }

    private void advanceUnusedResources(int step) {
        for (Term resource : resourceProfile.keySet()) {
            if (resourceProfile.get(resource).size() < step + 1) {
                resourceProfile.get(resource).add(resourceProfile.get(resource).getLast());
            }
        }
    }

    public boolean isConsistent() {
        return consistent;
    }

    public LinkedList<NumericalTerm> getResourceProfile(Term resource) {
        return resourceProfile.get(resource);
    }
}