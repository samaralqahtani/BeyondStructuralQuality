public Term apply(Term args) {
    RandomGenerator randomGen = new RandomGenerator(new Random(), args.getIntValue());
    SimulationData simData = randomGen.generateSimulationData();
    
    logResults(simData);
    
    return createResult(simData);
}

private void logResults(SimulationData simData) {
    if (verbose) {
        Logger.msg(name, "Transitions: " + simData.stateTransitions.size());
        Logger.msg(name, "Actions: " + simData.actions.size());
    }
}

private Term createResult(SimulationData simData) {
    LockableList rList = new LockableList();
    rList.add(Term.keyVal(TransKey, Term.list(simData.stateTransitions)));
    rList.add(Term.keyVal(ActionsKey, Term.set(simData.actions)));
    return Term.list(rList);
}

private static class SimulationData {
    final Set<Term> actions = new LinkedHashSet<>();
    final List<Term> stateTransitions = new ArrayList<>();
}

private static class RandomGenerator {
    private final Random random;
    private final int n;
    
    RandomGenerator(Random random, int n) {
        this.random = random;
        this.n = n;
    }
    
    SimulationData generateSimulationData() {
        SimulationData data = new SimulationData();
        List<List<Term>> choices = createStateChoices();
        generateStatesAndTransitions(data, choices);
        return data;
    }
    
    private List<List<Term>> createStateChoices() {
        List<List<Term>> choices = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            choices.add(createBinaryChoice());
        }
        return choices;
    }
    
    private List<Term> createBinaryChoice() {
        List<Term> choice = new ArrayList<>();
        choice.add(Term.sym("true"));
        choice.add(Term.sym("false"));
        return choice;
    }
    
    private void generateStatesAndTransitions(SimulationData data, List<List<Term>> choices) {
        ComboIterator<Term> stateCombos = new ComboIterator<>(choices);
        for (List<Term> combo : stateCombos) {
            StateTransitionGenerator generator = new StateTransitionGenerator(random, n);
            SetTerm currentState = generator.createStateFromCombo(combo);
            
            if (verbose) {
                Logger.msg(name, "State: " + currentState);
                Logger.incDepth();
            }
            
            generator.generateTransitions(currentState, data.actions, data.stateTransitions);
            Logger.decDepth();
        }
    }
}

private static class StateTransitionGenerator {
    private final Random random;
    private final int n;
    
    StateTransitionGenerator(Random random, int n) {
        this.random = random;
        this.n = n;
    }
    
    SetTerm createStateFromCombo(List<Term> combo) {
        Set<Term> stateSet = new HashSet<>();
        for (int i = 1; i <= combo.size(); i++) {
            stateSet.add(createLightTerm(i, combo.get(i - 1)));
        }
        return Term.set(stateSet);
    }
    
    private Term createLightTerm(int index, Term value) {
        return Term.keyVal(
            Term.tuple(Term.sym("light"), Term.integer(index)),
            Term.bool(value.equals(Term.sym("true")))
        );
    }
    
    void generateTransitions(SetTerm currentState, Set<Term> actions, List<Term> stateTransitions) {
        Set<Term> transitionsForState = new LinkedHashSet<>();
        int transitionCount = random.nextInt(3) + 1;
        
        for (int j = 0; j < transitionCount; j++) {
            TransitionData transition = generateSingleTransition(currentState);
            
            if (transition.effectsSet.isEmpty() || transitionsForState.contains(transition.effects)) {
                j--;
                continue;
            }
            
            transitionsForState.add(transition.effects);
            Term actionName = createActionName();
            actions.add(actionName);
            stateTransitions.add(createTransitionEntry(actionName, currentState, transition.nextState));
            
            logTransition(actionName, transition.nextState);
        }
    }
    
    private static class TransitionData {
        final Set<Term> effectsSet;
        final Set<Term> nextState;
        final SetTerm effects;
        
        TransitionData(Set<Term> effectsSet, Set<Term> nextState) {
            this.effectsSet = effectsSet;
            this.nextState = nextState;
            this.effects = Term.set(effectsSet);
        }
    }
    
    private TransitionData generateSingleTransition(SetTerm currentState) {
        Set<Term> effectsSet = new LinkedHashSet<>();
        Set<Term> nextState = new LinkedHashSet<>();
        Set<Integer> changedLights = selectRandomLights();
        
        for (int i = 1; i <= n; i++) {
            Term variable = Term.tuple(Term.sym("light"), Term.integer(i));
            processLightVariable(currentState, effectsSet, nextState, changedLights, variable, i);
        }
        
        return new TransitionData(effectsSet, nextState);
    }
    
    private void processLightVariable(SetTerm currentState, Set<Term> effectsSet, Set<Term> nextState,
                                    Set<Integer> changedLights, Term variable, int index) {
        if (changedLights.contains(index)) {
            Term newValue = Term.bool(!currentState.get(variable).getBooleanValue());
            effectsSet.add(Term.keyVal(variable, newValue));
            nextState.add(Term.keyVal(variable, newValue));
        } else {
            nextState.add(Term.keyVal(variable, currentState.get(variable)));
        }
    }
    
    private Set<Integer> selectRandomLights() {
        int numChanges = random.nextInt(2) + 1;
        Set<Integer> used = new HashSet<>();
        do {
            used.add(random.nextInt(n) + 1);
        } while (used.size() < numChanges);
        return used;
    }
    
    private Term createActionName() {
        return Term.tuple(Term.sym("push"), Term.integer(random.nextInt(n) + 1));
    }
    
    private Term createTransitionEntry(Term actionName, SetTerm currentState, Set<Term> nextState) {
        return Term.keyVal(Term.tuple(actionName, currentState), Term.set(nextState));
    }
    
    private void logTransition(Term actionName, Set<Term> nextState) {
        if (verbose) {
            Logger.msg(name, "Action: " + actionName);
            Logger.msg(name, "Next state: " + nextState);
        }
    }
}