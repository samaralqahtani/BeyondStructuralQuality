public Term apply( Term args ) {
		ResourceState state = initializeResourceState(args);
		processPlanSteps(args, state);
		
		if ( verbose ) {
			logResourceProfiles(state);
		}
	
		return Term.bool(state.consistent);
	}

	private ResourceState initializeResourceState(Term args) {
		CollectionTerm r0 = args.get(0).asCollection();
		Term constraints = args.get(2);
		SetTerm O = args.get(3).asSet();
		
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
		
		return new ResourceState(resource_profile, min_value, max_value, O);
	}

	private void processPlanSteps(Term args, ResourceState state) {
		ListTerm plan = args.get(1).asList();
		int step = 0;
		
		for ( Term action : plan ) {
			step += 1;
			processAction(action, state, step);
		}
	}

	private void processAction(Term action, ResourceState state, int step) {
		for ( Term o : state.O ) {
			Term o_name = o.get(PlanningTerm.Name);
			Substitution s = o_name.match(action);
			if ( s != null ) {
				Term o_sub = o.substitute(s);
				updateResourceUsage(o_sub, state);
				advanceUnusedResources(state, step);
				break;
			}
		}
	}

	private void updateResourceUsage(Term o_sub, ResourceState state) {
		for ( Term r_usage : o_sub.getOrDefault(Term.sym("resource"), Term.set()).asCollection() ) {
			Term resource = r_usage.getKey();
			Term change = r_usage.getValue();
			
			if ( !state.resource_profile.containsKey(resource) ) {
				throw new IllegalArgumentException("Resource " + resource + " used in action:\n" + o_sub + "\nnot part of initial resource setting." );
			}
			
			NumericalTerm current = state.resource_profile.get(resource).getLast();
			current = calculateNewValue(current, change);
			
			if ( isOutOfBounds(current, resource, state) ) {
				state.consistent = false;
			}
			
			state.resource_profile.get(resource).addLast(current);
		}
	}

	private NumericalTerm calculateNewValue(NumericalTerm current, Term change) {
		Term operation = change.get(0);
		NumericalTerm operand = (NumericalTerm)change.get(1);
		
		if ( operation.equals(Term.sym("+")) ) {
			return current.add(operand);
		} else if ( operation.equals(Term.sym("-")) ) {
			return current.sub(operand);
		} else if ( operation.equals(Term.sym("=")) ) {
			return operand;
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

	private void logResourceProfiles(ResourceState state) {
		Logger.msg(name, "Profile consistent? " + state.consistent);
		Logger.incDepth();
		for ( Map.Entry<Term, LinkedList<NumericalTerm>> entry : state.resource_profile.entrySet() ) {
			Logger.msg(name, entry.getKey() + " " + entry.getValue());
		}
		Logger.decDepth();
	}

	private static class ResourceState {
		final Map<Term, LinkedList<NumericalTerm>> resource_profile;
		final Map<Term, NumericalTerm> min_value;
		final Map<Term, NumericalTerm> max_value;
		final SetTerm O;
		boolean consistent = true;
		
		ResourceState(Map<Term, LinkedList<NumericalTerm>> resource_profile,
					  Map<Term, NumericalTerm> min_value,
					  Map<Term, NumericalTerm> max_value,
					  SetTerm O) {
			this.resource_profile = resource_profile;
			this.min_value = min_value;
			this.max_value = max_value;
			this.O = O;
		}
	}