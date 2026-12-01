public Term apply( Term args ) {
		Random r = new Random();
		int n = args.getIntValue();
		
		Set<Term> actions = new LinkedHashSet<>();
		List<List<Term>> choices = createStateChoices(n);
		List<Term> state_transitions = new ArrayList<Term>();
		
		ComboIterator<Term> stateCombos = new ComboIterator<>(choices);
		for ( List<Term> combo : stateCombos ) {
			SetTerm s = createCurrentState(combo);
			
			if ( verbose ) {
				Logger.msg(name, "State: " + s);
				Logger.incDepth();
			}
			
			generateTransitionsForState(r, n, s, actions, state_transitions);
			Logger.decDepth();
		}
		
		logResults(state_transitions, actions);
		return createResultTerm(state_transitions, actions);
	}

	private List<List<Term>> createStateChoices(int n) {
		List<List<Term>> choices = new ArrayList<List<Term>>();
		for ( int i = 0 ; i < n ; i++ ) {
			List<Term> stateChoice = new ArrayList<Term>();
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

	private void generateTransitionsForState(Random r, int n, SetTerm s, Set<Term> actions, List<Term> state_transitions) {
		Set<Term> transitions_for_s = new LinkedHashSet<>();
		for ( int j = 0 ; j < r.nextInt(3)+1 ; j++ ) {
			Set<Term> effects_set = generateEffects(r, n, s);
			
			if ( effects_set.isEmpty() || transitions_for_s.contains(effects_set) ) {
				j--;
				continue;
			}
			
			Term actionName = Term.tuple(Term.sym("push"), Term.integer(r.nextInt(n) +1));
			actions.add(actionName);
			
			Set<Term> s_next = generateNextState(r, n, s);
			state_transitions.add(Term.keyVal(Term.tuple(actionName, s), Term.set(s_next)));
			
			if ( verbose ) {
				Logger.msg(name, "Action: " + actionName);
				Logger.msg(name, "Next state: " + s_next);
			}
		}
	}

	private Set<Term> generateEffects(Random r, int n, SetTerm s) {
		Set<Term> effects_set = new LinkedHashSet<Term>();
		int numChanges = r.nextInt(2)+1;
		Set<Integer> used = selectRandomLights(r, n, numChanges);
		
		for ( int i = 1 ; i <= n ; i++ ) {
			Term variable = Term.tuple(Term.sym("light"), Term.integer(i));
			if ( used.contains(i) ) {
				effects_set.add(Term.keyVal(variable, Term.bool(! s.get(variable).getBooleanValue() )));
			}
		}
		return effects_set;
	}

	private Set<Term> generateNextState(Random r, int n, SetTerm s) {
		Set<Term> s_next = new LinkedHashSet<>();
		int numChanges = r.nextInt(2)+1;
		Set<Integer> used = selectRandomLights(r, n, numChanges);
		
		for ( int i = 1 ; i <= n ; i++ ) {
			Term variable = Term.tuple(Term.sym("light"), Term.integer(i));
			if ( used.contains(i) ) {
				s_next.add(Term.keyVal(variable, Term.bool(! s.get(variable).getBooleanValue() )));
			} else {
				s_next.add(Term.keyVal(variable, s.get(variable)));
			}
		}
		return s_next;
	}

	private Set<Integer> selectRandomLights(Random r, int n, int numChanges) {
		Set<Integer> used = new HashSet<>();
		do {
			used.add(r.nextInt(n)+1);
		} while ( used.size() < numChanges ); 
		return used;
	}

	private void logResults(List<Term> state_transitions, Set<Term> actions) {
		if ( verbose ) {
			Logger.msg(name, "Transitions: "  + state_transitions.size());
			Logger.msg(name, "Actions:"  + actions.size());
		}
	}

	private Term createResultTerm(List<Term> state_transitions, Set<Term> actions) {
		LockableList rList = new LockableList();
		rList.add(Term.keyVal(TransKey, Term.list(state_transitions)));
		rList.add(Term.keyVal(ActionsKey, Term.set(actions)));
		return Term.list(rList);
	}