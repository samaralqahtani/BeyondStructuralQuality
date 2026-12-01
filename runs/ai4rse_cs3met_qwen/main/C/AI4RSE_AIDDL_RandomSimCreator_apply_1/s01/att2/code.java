public Term apply(Term args) {
    Random random = new Random();
    int lightCount = args.getIntValue();
    
    Set<Term> actions = new LinkedHashSet<>();
    List<Term> stateTransitions = new ArrayList<>();
    
    StateProcessor processor = new StateProcessor(random, lightCount, actions, stateTransitions, verbose, name);
    processor.processAllStates();
    
    if (verbose) {
        Logger.msg(name, "Transitions: " + stateTransitions.size());
        Logger.msg(name, "Actions:" + actions.size());
    }

    LockableList result = new LockableList();
    result.add(Term.keyVal(TransKey, Term.list(stateTransitions)));
    result.add(Term.keyVal(ActionsKey, Term.set(actions)));
    return Term.list(result);
}

private static class StateProcessor {
    private final Random random;
    private final int lightCount;
    private final Set<Term> actions;
    private final List<Term> stateTransitions;
    private final boolean verbose;
    private final String name;
    
    StateProcessor(Random random, int lightCount, Set<Term> actions, List<Term> stateTransitions, 
                   boolean verbose, String name) {
        this.random = random;
        this.lightCount = lightCount;
        this.actions = actions;
        this.stateTransitions = stateTransitions;
        this.verbose = verbose;
        this.name = name;
    }
    
    void processAllStates() {
        ComboIterator<Term> stateCombinations = new ComboIterator<>(createStateChoices());
        for (List<Term> combination : stateCombinations) {
            processState(combination);
        }
    }
    
    private List<List<Term>> createStateChoices() {
        List<List<Term>> choices = new ArrayList<>();
        List<Term> booleanOptions = Arrays.asList(Term.sym("true"), Term.sym("false"));
        
        for (int i = 0; i < lightCount; i++) {
            choices.add(booleanOptions);
        }
        return choices;
    }
    
    private void processState(List<Term> combination) {
        SetTerm currentState = buildStateFromCombination(combination);
        
        if (verbose) {
            Logger.msg(name, "State: " + currentState);
            Logger.incDepth();
        }
        
        generateStateTransitions(currentState);
        Logger.decDepth();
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
    
    private void generateStateTransitions(SetTerm currentState) {
        Set<Term> generatedTransitions = new LinkedHashSet<>();
        int transitionCount = random.nextInt(3) + 1;
        
        for (int i = 0; i < transitionCount; i++) {
            TransitionResult result = createTransition(currentState, generatedTransitions);
            if (!result.success) {
                i--; // Retry this iteration
            }
        }
    }
    
    private TransitionResult createTransition(SetTerm currentState, Set<Term> existingTransitions) {
        Set<Integer> changedLights = selectRandomLights();
        Set<Term> effects = new LinkedHashSet<>();
        Set<Term> nextState = new LinkedHashSet<>();
        
        buildEffectsAndNextState(currentState, changedLights, effects, nextState);
        
        if (effects.isEmpty() || existingTransitions.contains(Term.set(effects))) {
            return new TransitionResult(false, null, null);
        }
        
        Term actionName = Term.tuple(Term.sym("push"), Term.integer(random.nextInt(lightCount) + 1));
        actions.add(actionName);
        stateTransitions.add(Term.keyVal(Term.tuple(actionName, currentState), Term.set(nextState)));
        
        if (verbose) {
            Logger.msg(name, "Action: " + actionName);
            Logger.msg(name, "Next state: " + nextState);
        }
        
        return new TransitionResult(true, effects, nextState);
    }
    
    private Set<Integer> selectRandomLights() {
        int changeCount = random.nextInt(2) + 1;
        Set<Integer> selected = new HashSet<>();
        do {
            selected.add(random.nextInt(lightCount) + 1);
        } while (selected.size() < changeCount);
        return selected;
    }
    
    private void buildEffectsAndNextState(SetTerm currentState, Set<Integer> changedLights, 
                                         Set<Term> effects, Set<Term> nextState) {
        for (int lightIndex = 1; lightIndex <= lightCount; lightIndex++) {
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
    
    private static class TransitionResult {
        final boolean success;
        final Set<Term> effects;
        final Set<Term> nextState;
        
        TransitionResult(boolean success, Set<Term> effects, Set<Term> nextState) {
            this.success = success;
            this.effects = effects;
            this.nextState = nextState;
        }
    }
}