public Term apply( Term args ) {
		Random r = new Random();
		int n = args.getIntValue();
		
		Set<Term> actions = new LinkedHashSet<>();
		List<List<Term>> choices = createChoices(n);
		List<Term> state_transitions = new ArrayList<Term>();
		
		ComboIterator<Term> stateCombos = new ComboIterator<>(choices);
		for ( List<Term> combo : stateCombos ) {
			processStateCombination(r, n, combo, actions, state_transitions);
		}
		
		if ( verbose ) {
			Logger.msg(name, "Transitions: "  + state_transitions.size());
			Logger.msg(name, "Actions:"  + actions.size());
		}

		LockableList rList = new LockableList();
		rList.add(Term.keyVal(TransKey, Term.list(state_transitions)));
		rList.add(Term.keyVal(ActionsKey, Term.set(actions)));
		return Term.list(rList);
	}
	
	private List<List<Term>> createChoices(int n) {
		List<List<Term>> choices = new ArrayList<List<Term>>();
		for ( int i = 0 ; i < n ; i++ ) {
			List<Term> stateChoice = new ArrayList<Term>();
			stateChoice.add(Term.sym("true"));
			stateChoice.add(Term.sym("false"));
			choices.add(stateChoice);
		}
		return choices;
	}
	
	private void processStateCombination(Random r, int n, List<Term> combo, Set<Term> actions, List<Term> state_transitions) {
		SetTerm s = createStateFromCombo(combo);
		
		if ( verbose ) {
			Logger.msg(name, "State: " + s);
			Logger.incDepth();
		}
		
		generateTransitionsForState(r, n, s, actions, state_transitions);
		Logger.decDepth();
	}
	
	private SetTerm createStateFromCombo(List<Term> combo) {
		Set<Term> s_set = new HashSet<>();
		for ( int i = 1 ; i <= combo.size() ; i++ ) {
			s_set.add(
					Term.keyVal(Term.tuple(Term.sym("light"), Term.integer(i)),
							Term.bool(combo.get(i-1).equals(Term.sym("true")))));
		}
		return Term.set(s_set);
	}
	
	private void generateTransitionsForState(Random r, int n, SetTerm s, Set<Term> actions, List<Term> state_transitions) {
		Set<Term> transitions_for_s = new LinkedHashSet<>();
		for ( int j = 0 ; j < r.nextInt(3)+1 ; j++ ) {
			generateTransition(r, n, s, actions, state_transitions, transitions_for_s, j);
		}
	}
	
	private void generateTransition(Random r, int n, SetTerm s, Set<Term> actions, List<Term> state_transitions, 
			Set<Term> transitions_for_s, int j) {
		Set<Term> effects_set = new LinkedHashSet<Term>();
		Set<Term> s_next = new LinkedHashSet<>();
		
		Set<Integer> used = selectRandomLights(r, n);
		
		for ( int i = 1 ; i <= n ; i++ ) {
			Term variable = Term.tuple(Term.sym("light"), Term.integer(i));
			
			if ( used.contains(i) ) {
				effects_set.add(Term.keyVal(variable, Term.bool(! s.get(variable).getBooleanValue() )));
				s_next.add(Term.keyVal(variable, Term.bool(! s.get(variable).getBooleanValue() )));								
			} else {
				s_next.add(Term.keyVal(variable, s.get(variable)));
			}
		}
		 
		SetTerm effects = Term.set(effects_set);
		
		if ( effects_set.isEmpty() || transitions_for_s.contains(effects) ) {
			return;
		}
		
		Term actionName = Term.tuple(Term.sym("push"), Term.integer(r.nextInt(n) +1));
		actions.add(actionName);
		state_transitions.add(Term.keyVal(Term.tuple(actionName, s), Term.set(s_next)));
		
		if ( verbose ) {
			Logger.msg(name, "Action: " + actionName);
			Logger.msg(name, "Next state: " + s_next);
		}
	}
	
	private Set<Integer> selectRandomLights(Random r, int n) {
		int numChanges = r.nextInt(2)+1;
		Set<Integer> used = new HashSet<>();
		do {
			used.add(r.nextInt(n)+1);
		} while ( used.size() < numChanges );
		return used;
	}