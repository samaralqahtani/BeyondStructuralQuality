public Term apply( Term args ) {
		Random r = new Random();
		int n = args.getIntValue();
		
		Set<Term> actions = new LinkedHashSet<>();
		List<Term> state_transitions = generateStateTransitions(n, r, actions);
		
		if ( verbose ) {
			Logger.msg(name, "Transitions: "  + state_transitions.size());
			Logger.msg(name, "Actions:"  + actions.size());
		}

		LockableList rList = new LockableList();
		rList.add(Term.keyVal(TransKey, Term.list(state_transitions)));
		rList.add(Term.keyVal(ActionsKey, Term.set(actions)));
		return Term.list(rList);
	}
	
	private List<Term> generateStateTransitions(int n, Random r, Set<Term> actions) {
		List<List<Term>> choices = createStateChoices(n);
		List<Term> state_transitions = new ArrayList<>();
		
		ComboIterator<Term> stateCombos = new ComboIterator<>(choices);
		for ( List<Term> combo : stateCombos ) {
			SetTerm s = createCurrentState(combo);
			
			if ( verbose ) {
				Logger.msg(name, "State: " + s);
				Logger.incDepth();
			}
			
			generateTransitionsForState(n, r, actions, state_transitions, s);
			Logger.decDepth();
		}
		
		return state_transitions;
	}
	
	private List<List<Term>> createStateChoices(int n) {
		List<List<Term>> choices = new ArrayList<>();
		for ( int i = 0 ; i < n ; i++ ) {
			List<Term> stateChoice = new ArrayList<>();
			stateChoice.add(Term.sym("true"));
			stateChoice.add(Term.sym("false"));
			choices.add(stateChoice);
		}
		return choices;
	}
	
	private SetTerm createCurrentState(List<Term> combo) {
		Set<Term> s_set = new HashSet<>();
		for ( int i = 1 ; i <= combo.size() ; i++ ) {
			s_set.add(
				Term.keyVal(Term.tuple(Term.sym("light"), Term.integer(i)),
						Term.bool(combo.get(i-1).equals(Term.sym("true")))));
		}
		return Term.set(s_set);
	}
	
	private void generateTransitionsForState(int n, Random r, Set<Term> actions, 
			List<Term> state_transitions, SetTerm currentState) {
		Set<Term> transitions_for_s = new LinkedHashSet<>();
		int transitionCount = r.nextInt(3) + 1;
		
		for ( int j = 0 ; j < transitionCount ; j++ ) {
			Set<Integer> used = selectRandomIndices(r, n);
			Set<Term> effects_set = new LinkedHashSet<>();
			Set<Term> next_state = new LinkedHashSet<>();
			
			createNextStateAndEffects(n, currentState, used, effects_set, next_state);
			 
			if ( effects_set.isEmpty() || transitions_for_s.contains(Term.set(effects_set)) ) {
				j--;
				continue;
			}
			
			Term actionName = Term.tuple(Term.sym("push"), Term.integer(r.nextInt(n) + 1));
			actions.add(actionName);
			state_transitions.add(Term.keyVal(Term.tuple(actionName, currentState), Term.set(next_state)));
			transitions_for_s.add(Term.set(effects_set));
			
			if ( verbose ) Logger.msg(name, "Action: " + actionName);
			if ( verbose ) Logger.msg(name, "Next state: " + next_state);
		}
	}
	
	private Set<Integer> selectRandomIndices(Random r, int n) {
		int numChanges = r.nextInt(2) + 1;
		Set<Integer> used = new HashSet<>();
		do {
			used.add(r.nextInt(n) + 1);
		} while ( used.size() < numChanges );
		return used;
	}
	
	private void createNextStateAndEffects(int n, SetTerm currentState, Set<Integer> used,
			Set<Term> effects_set, Set<Term> next_state) {
		for ( int i = 1 ; i <= n ; i++ ) {
			Term variable = Term.tuple(Term.sym("light"), Term.integer(i));
			
			if ( used.contains(i) ) {
				boolean currentValue = currentState.get(variable).getBooleanValue();
				Term newValue = Term.bool(!currentValue);
				effects_set.add(Term.keyVal(variable, newValue));
				next_state.add(Term.keyVal(variable, newValue));
			} else {
				next_state.add(Term.keyVal(variable, currentState.get(variable)));
			}
		}
	}