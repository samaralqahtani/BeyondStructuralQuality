public Term apply(Term args) {
    RandomSimulationContext context = new RandomSimulationContext(new Random(), args.getIntValue());
    StateProcessor processor = new StateProcessor(context);
    SimulationResult result = processor.generateSimulation();
    
    if (context.verbose) {
        Logger.msg(context.name, "Transitions: " + result.stateTransitions.size());
        Logger.msg(context.name, "Actions:" + result.actions.size());
    }

    LockableList resultList = new LockableList();
    resultList.add(Term.keyVal(TransKey, Term.list(result.stateTransitions)));
    resultList.add(Term.keyVal(ActionsKey, Term.set(result.actions)));
    return Term.list(resultList);
}

private static class RandomSimulationContext {
    final Random random;
    final int lightCount;
    final boolean verbose = false;
    final String name = "RandomSim";
    
    RandomSimulationContext(Random random, int lightCount) {
        this.random = random;
        this.lightCount = lightCount;
    }
}

private static class SimulationResult {
    final Set<Term> actions = new LinkedHashSet<>();
    final List<Term> stateTransitions = new ArrayList<>();
}

private static class StateProcessor {
    private final RandomSimulationContext context;
    
    StateProcessor(RandomSimulationContext context) {
        this.context = context;
    }
    
    SimulationResult generateSimulation() {
        SimulationResult result = new SimulationResult();
        ComboIterator<Term> stateCombinations = new ComboIterator<>(createStateChoices());
        
        for (List<Term> combination : stateCombinations) {
            processState(combination, result);
        }
        return result;
    }
    
    private List<List<Term>> createStateChoices() {
        List<List<Term>> choices = new ArrayList<>();
        List<Term> booleanOptions = Arrays.asList(Term.sym("true"), Term.sym("false"));
        
        for (int i = 0; i < context.lightCount; i++) {
            choices.add(booleanOptions);
        }
        return choices;
    }
    
    private void processState(List<Term> combination, SimulationResult result) {
        SetTerm currentState = buildStateFromCombination(combination);
        
        if (context.verbose) {
            Logger.msg(context.name, "State: " + currentState);
            Logger.incDepth();
        }
        
        generateStateTransitions(currentState, result);
        if (context.verbose) Logger.decDepth();
    }
    
    private SetTerm buildStateFromCombination(List<Term> combination) {
        Set<Term> stateElements = new HashSet<>();
        for (int i = 0; i < combination.size(); i++) {
            stateElements.add(Term.keyVal(
                Term.tuple(Term.sym("light"), Term.integer(i + 1)),
                Term.bool(combination.get(i).equals(Term.sym("true")))
            ));
        }
        return Term.set(stateElements);
    }
    
    private void generateStateTransitions(SetTerm currentState, SimulationResult result) {
        int transitionCount = context.random.nextInt(3) + 1;
        
        for (int i = 0; i < transitionCount; i++) {
            boolean success = createTransition(currentState, result);
            if (!success) {
                i--; // Retry this iteration
            }
        }
    }
    
    private boolean createTransition(SetTerm currentState, SimulationResult result) {
        Set<Integer> changedLights = selectRandomLights();
        Set<Term> effects = new LinkedHashSet<>();
        Set<Term> nextState = new LinkedHashSet<>();
        
        buildEffectsAndNextState(currentState, changedLights, effects, nextState);
        
        SetTerm effectsSet = Term.set(effects);
        if (effects.isEmpty() || result.stateTransitions.contains(effectsSet)) {
            return false;
        }
        
        Term actionName = Term.tuple(Term.sym("push"), Term.integer(context.random.nextInt(context.lightCount) + 1));
        result.actions.add(actionName);
        result.stateTransitions.add(Term.keyVal(Term.tuple(actionName, currentState), Term.set(nextState)));
        
        if (context.verbose) {
            Logger.msg(context.name, "Action: " + actionName);
            Logger.msg(context.name, "Next state: " + nextState);
        }
        
        return true;
    }
    
    private Set<Integer> selectRandomLights() {
        int changeCount = context.random.nextInt(2) + 1;
        Set<Integer> selected = new HashSet<>();
        do {
            selected.add(context.random.nextInt(context.lightCount) + 1);
        } while (selected.size() < changeCount);
        return selected;
    }
    
    private void buildEffectsAndNextState(SetTerm currentState, Set<Integer> changedLights, 
                                         Set<Term> effects, Set<Term> nextState) {
        for (int lightIndex = 1; lightIndex <= context.lightCount; lightIndex++) {
            Term lightVariable = Term.tuple(Term.sym("light"), Term.integer(lightIndex));
            Term currentValue = currentState.get(lightVariable);
            
            if (currentValue == null) continue;
            
            if (changedLights.contains(lightIndex)) {
                Term newValue = Term.bool(!currentValue.getBooleanValue());
                effects.add(Term.keyVal(lightVariable, newValue));
                nextState.add(Term.keyVal(lightVariable, newValue));
            } else {
                nextState.add(Term.keyVal(lightVariable, currentValue));
            }
        }
    }
}