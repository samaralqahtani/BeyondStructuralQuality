public Term apply( Term args ) {
		ResourceState state = initializeResourceState(args);
		
		boolean consistent = executePlan(args, state);
		
		logResults(state, consistent);
		
		return Term.bool(consistent);
	}

	private ResourceState initializeResourceState(Term args) {
		CollectionTerm r0 = args.get(0).asCollection();
		Term constraints = args.get(2);
		
		Map<Term, LinkedList<NumericalTerm>> resource_profile = new HashMap<>();
		Map<Term, NumericalTerm> min_value = new HashMap<>();
		Map<Term, NumericalTerm> max_value = new HashMap<>();
		
		for ( Term r0_entry : r0 ) {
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

	private boolean executePlan(Term args, ResourceState state) {
		ListTerm plan = args.get(1).asList();
		SetTerm O = args.get(3).asSet();
		
		int step = 0;
		boolean consistent = true;
		
		for ( Term action : plan ) {
			step += 1;
			consistent = processAction(action, O, state, step, consistent);
		}
		
		return consistent;
	}

	private boolean processAction(Term action, SetTerm operators, ResourceState state, int step, boolean consistent) {
		for ( Term operator : operators ) {
			Term operatorName = operator.get(PlanningTerm.Name);
			Substitution substitution = operatorName.match(action);
			
			if ( substitution != null ) {
				return applyOperator(operator, substitution, state, step, consistent);
			}
		}
		return consistent;
	}

	private boolean applyOperator(Term operator, Substitution substitution, ResourceState state, int step, boolean consistent) {
		Term substitutedOperator = operator.substitute(substitution);
		CollectionTerm resourceUsages = substitutedOperator.getOrDefault(Term.sym("resource"), Term.set()).asCollection();
		
		// Process resource changes
		for ( Term usage : resourceUsages ) {
			consistent = updateResource(usage, state, consistent);
		}
		
		// Advance unused resources
		advanceUnusedResources(state, step);
		
		return consistent;
	}

	private boolean updateResource(Term resourceUsage, ResourceState state, boolean consistent) {
		Term resource = resourceUsage.getKey();
		Term change = resourceUsage.getValue();
		
		if ( !state.resource_profile.containsKey(resource) ) {
			throw new IllegalArgumentException("Resource " + resource + " used in action not part of initial resource setting." );
		}
		
		NumericalTerm current = state.resource_profile.get(resource).getLast();
		current = calculateNewValue(change, current);
		
		if ( isOutOfBounds(current, resource, state) ) {
			consistent = false;
		}
		
		state.resource_profile.get(resource).addLast(current);
		return consistent;
	}

	private NumericalTerm calculateNewValue(Term change, NumericalTerm current) {
		Term operation = change.get(0);
		NumericalTerm value = (NumericalTerm)change.get(1);
		
		if ( operation.equals(Term.sym("+")) ) {
			return current.add(value);
		} else if ( operation.equals(Term.sym("-")) ) {
			return current.sub(value);
		} else if ( operation.equals(Term.sym("=")) ) {
			return value;
		} else {
			throw new IllegalArgumentException("Unsupported resource change " + change + ".\n"
					+ "\tUse (= n), (+ n), or (- n) to set, increase, or decrease current value to/by numerical n.");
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