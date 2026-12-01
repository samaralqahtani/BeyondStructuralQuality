public Term apply(Term args) {
    CollectionTerm r0 = args.get(0).asCollection();
    ListTerm plan = args.get(1).asList();
    Term constraints = args.get(2);
    SetTerm O = args.get(3).asSet();

    ResourceManager resourceManager = new ResourceManager(r0, constraints, verbose, name);
    
    boolean consistent = resourceManager.processPlan(plan, O);
    
    resourceManager.logResults(verbose, name);

    return Term.bool(consistent);
}

private static class ResourceManager {
    private final Map<Term, LinkedList<NumericalTerm>> resourceProfile = new HashMap<>();
    private final Map<Term, NumericalTerm> minValue = new HashMap<>();
    private final Map<Term, NumericalTerm> maxValue = new HashMap<>();
    private final CollectionTerm initialResources;
    private final Term constraints;
    private final boolean verbose;
    private final String name;

    public ResourceManager(CollectionTerm r0, Term constraints, boolean verbose, String name) {
        this.initialResources = r0;
        this.constraints = constraints;
        this.verbose = verbose;
        this.name = name;
        initializeResources();
    }

    private void initializeResources() {
        for (Term r0Entry : initialResources) {
            if (verbose) {
                Logger.msg(name, "Setting initial resource state: " + r0Entry);
            }
            Term resource = r0Entry.getKey();
            LinkedList<NumericalTerm> profile = new LinkedList<>();
            profile.add((NumericalTerm) r0Entry.getValue());
            resourceProfile.put(resource, profile);

            Term resourceConstraints = constraints.get(resource);
            NumericalTerm min = resourceConstraints.get(Term.sym("min")).asNum();
            NumericalTerm max = resourceConstraints.get(Term.sym("max")).asNum();
            minValue.put(resource, min);
            maxValue.put(resource, max);
        }
    }

    public boolean processPlan(ListTerm plan, SetTerm operators) {
        int step = 0;
        boolean consistent = true;

        for (Term action : plan) {
            step++;
            Term matchingOperator = findMatchingOperator(action, operators);
            
            if (matchingOperator != null) {
                consistent = processAction(matchingOperator, action, consistent);
                advanceUnusedResources(step);
            }
        }
        return consistent;
    }

    private Term findMatchingOperator(Term action, SetTerm operators) {
        for (Term operator : operators) {
            Term operatorName = operator.get(PlanningTerm.Name);
            Substitution substitution = operatorName.match(action);
            if (substitution != null) {
                return operator.substitute(substitution);
            }
        }
        return null;
    }

    private boolean processAction(Term operator, Term action, boolean currentState) {
        boolean consistent = currentState;
        Term resourceUsages = operator.getOrDefault(Term.sym("resource"), Term.set());
        
        for (Term usage : resourceUsages.asCollection()) {
            consistent = processResourceChange(usage, consistent);
        }
        return consistent;
    }

    private boolean processResourceChange(Term resourceUsage, boolean currentState) {
        Term resource = resourceUsage.getKey();
        Term change = resourceUsage.getValue();
        boolean consistent = currentState;

        if (!resourceProfile.containsKey(resource)) {
            throw new IllegalArgumentException("Resource " + resource + " not part of initial resource setting.");
        }

        NumericalTerm currentValue = resourceProfile.get(resource).getLast();
        NumericalTerm newValue = calculateNewValue(change, currentValue);

        if (newValue.greaterThan(maxValue.get(resource)) || 
            newValue.lessThan(minValue.get(resource))) {
            consistent = false;
        }

        resourceProfile.get(resource).addLast(newValue);
        return consistent;
    }

    private NumericalTerm calculateNewValue(Term change, NumericalTerm current) {
        Term operation = change.get(0);
        NumericalTerm value = (NumericalTerm) change.get(1);

        switch (operation.toString()) {
            case "+":
                return current.add(value);
            case "-":
                return current.sub(value);
            case "=":
                return value;
            default:
                throw new IllegalArgumentException("Unsupported resource change " + change + ".\n"
                        + "\tUse (= n), (+ n), or (- n) to set, increase, or decrease current value to/by numerical n.");
        }
    }

    private void advanceUnusedResources(int step) {
        for (Term resource : resourceProfile.keySet()) {
            LinkedList<NumericalTerm> profile = resourceProfile.get(resource);
            if (profile.size() < step + 1) {
                profile.addLast(profile.getLast());
            }
        }
    }

    public void logResults(boolean verbose, String loggerName) {
        if (verbose) {
            Logger.msg(loggerName, "Profile consistent? " + true);
            Logger.incDepth();
            for (Term r0Entry : initialResources) {
                Term resource = r0Entry.getKey();
                Logger.msg(loggerName, resource + " " + constraints.get(resource) + resourceProfile.get(resource));
            }
            Logger.decDepth();
        }
    }
}