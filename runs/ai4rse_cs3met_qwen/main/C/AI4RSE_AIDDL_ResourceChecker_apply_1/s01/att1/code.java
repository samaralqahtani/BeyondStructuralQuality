public Term apply( Term args ) {
		CollectionTerm r0 = args.get(0).asCollection();
		ListTerm plan = args.get(1).asList();
		Term constraints = args.get(2);
		SetTerm O = args.get(3).asSet();		
		
		ResourceState state = initializeResources(r0, constraints);
		
		boolean consistent = processPlan(plan, O, state);
		
		logResults(state, consistent);
	
		return Term.bool(consistent);
	}

	private ResourceState initializeResources(CollectionTerm r0, Term constraints) {
		Map<Term, LinkedList<NumericalTerm>> resource_profile = new HashMap<>();
		Map<Term, NumericalTerm> min_value = new HashMap<>();
		Map<Term, NumericalTerm> max_value = new HashMap<>();
		
		for ( Term r0_entry : r0.asCollection() ) {
			if ( verbose ) {
				Logger.msg(name, "Setting initial resource state: " + r0_entry);
			}
			Term resource = r0_entry.getKey();
			LinkedList<NumericalTerm> profile = new LinkedList<>();
			profile.add((NumericalTerm)r0_entry.getValue());
			resource_profile.put(resource, profile);
			
			NumericalTerm min = constraints.get(resource).get(Term.sym("min")).asNum();
			NumericalTerm max = constraints.get(resource).get(Term.sym("max")).asNum();
			
			min_value.put(resource, min);
			max_value.put(resource, max);
		}
		
		return new ResourceState(resource_profile, min_value, max_value);
	}

	private boolean processPlan(ListTerm plan, SetTerm operators, ResourceState state) {
		int step = 0;
		boolean consistent = true;
		
		for ( Term action : plan ) {
			step += 1;
			consistent = processAction(action, operators, state, step, consistent);
		}
		
		return consistent;
	}

	private boolean processAction(Term action, SetTerm operators, ResourceState state, int step, boolean consistent) {
		for ( Term o : operators ) {
			Term o_name = o.get(PlanningTerm.Name);
			Substitution s = o_name.match(action);
			if ( s != null ) {
				Term o_sub = o.substitute(s);
				consistent = updateResourceUsage(o_sub, state, consistent);
				advanceUnusedResources(state, step);
				break;
			}
		}
		return consistent;
	}

	private boolean updateResourceUsage(Term o_sub, ResourceState state, boolean consistent) {
		CollectionTerm resourceUsages = o_sub.getOrDefault(Term.sym("resource"), Term.set()).asCollection();
		
		for ( Term r_usage : resourceUsages ) {
			Term resource = r_usage.getKey();
			Term change = r_usage.getValue();
			
			if ( !state.resource_profile.containsKey(resource) ) {
				throw new IllegalArgumentException("Resource " + resource + " used in action:\n" + o_sub + "\nnot part of initial resource setting." );
			}
			
			NumericalTerm current = state.resource_profile.get(resource).getLast();
			current = calculateNewValue(current, change);
			
			if ( isOutOfBounds(current, resource, state) ) {
				consistent = false;
			}
			
			state.resource_profile.get(resource).addLast(current);
		}
		
		return consistent;
	}

	private NumericalTerm calculateNewValue(NumericalTerm current, Term change) {
		if ( change.get(0).equals(Term.sym("+")) ) {
			return current.add((NumericalTerm)change.get(1));
		} else if ( change.get(0).equals(Term.sym("-")) ) {
			return current.sub((NumericalTerm)change.get(1));
		} else if ( change.get(0).equals(Term.sym("=")) ) {
			return (NumericalTerm)change.get(1);
		} else {
			throw new IllegalArgumentException("Unsupported resource change " + change + ".\n"
					+ "\tUse (= n), (+ n), or (- n) to set, increase, or decrese current value to/by numerical n.");
		}
	}

	private boolean isOutOfBounds(NumericalTerm current, Term resource, ResourceState state) {
		return current.greaterThan(state.max_value.get(resource)) 
			|| current.lessThan(state.min_value.get(resource));
	}

	private void advanceUnusedResources(ResourceState state, int step) {
		for ( Term resource : state.resource_profile.keySet() ) {
			if ( state.resource_profile.get(resource).size() < step+1 ) {
				state.resource_profile.get(resource).add(state.resource_profile.get(resource).getLast());
			}
		}
	}

	private void logResults(ResourceState state, boolean consistent) {
		if ( verbose ) {
			Logger.msg(name, "Profile consistent? " + consistent);
			Logger.incDepth();
			for ( Map.Entry<Term, LinkedList<NumericalTerm>> entry : state.resource_profile.entrySet() ) {
				Logger.msg(name, entry.getKey() + " " + entry.getValue());
			}
			Logger.decDepth();
		}
	}

	private static class ResourceState {
		final Map<Term, LinkedList<NumericalTerm>> resource_profile;
		final Map<Term, NumericalTerm> min_value;
		final Map<Term, NumericalTerm> max_value;
		
		ResourceState(Map<Term, LinkedList<NumericalTerm>> resource_profile,
					  Map<Term, NumericalTerm> min_value,
					  Map<Term, NumericalTerm> max_value) {
			this.resource_profile = resource_profile;
			this.min_value = min_value;
			this.max_value = max_value;
		}
	}