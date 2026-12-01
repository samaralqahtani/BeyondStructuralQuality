public Term apply( Term args ) {
		ResourceState state = initializeResourceState(args);
		processPlanActions(state, args);
		
		if ( verbose ) {
			logResourceProfiles(state);
		}
	
		return Term.bool(state.isConsistent());
	}
	
	private ResourceState initializeResourceState(Term args) {
		CollectionTerm r0 = args.get(0).asCollection();
		Term constraints = args.get(2);
		SetTerm O = args.get(3).asSet();
		
		ResourceState state = new ResourceState();
		
		for ( Term r0_entry : r0.asCollection() ) {
			if ( verbose ) {
				Logger.msg(name, "Setting initial resource state: " + r0_entry);
			}
			initializeResourceEntry(state, r0_entry, constraints);
		}
		
		return state;
	}
	
	private void initializeResourceEntry(ResourceState state, Term r0_entry, Term constraints) {
		Term resource = r0_entry.getKey();
		NumericalTerm initialValue = (NumericalTerm)r0_entry.getValue();
		
		state.addResourceProfile(resource, initialValue);
		
		NumericalTerm min = constraints.get(resource).get(Term.sym("min")).asNum();
		NumericalTerm max = constraints.get(resource).get(Term.sym("max")).asNum();
		
		state.setResourceBounds(resource, min, max);
	}
	
	private void processPlanActions(ResourceState state, Term args) {
		ListTerm plan = args.get(1).asList();
		SetTerm operators = args.get(3).asSet();
		
		int step = 0;
		for ( Term action : plan ) {
			step++;
			processAction(state, action, operators, step);
		}
	}
	
	private void processAction(ResourceState state, Term action, SetTerm operators, int step) {
		for ( Term operator : operators ) {
			Term operatorName = operator.get(PlanningTerm.Name);
			Substitution substitution = operatorName.match(action);
			
			if ( substitution != null ) {
				Term substitutedOperator = operator.substitute(substitution);
				updateResourceUsage(state, substitutedOperator);
				advanceUnusedResources(state, step);
				break;
			}
		}
	}
	
	private void updateResourceUsage(ResourceState state, Term operator) {
		Term resourceUsage = operator.getOrDefault(Term.sym("resource"), Term.set()).asCollection();
		
		for ( Term usageEntry : resourceUsage ) {
			Term resource = usageEntry.getKey();
			Term change = usageEntry.getValue();
			
			if ( !state.hasResource(resource) ) {
				throw new IllegalArgumentException("Resource " + resource + " used in action:\n" + operator + "\nnot part of initial resource setting." );
			}
			
			NumericalTerm newValue = calculateNewValue(state.getCurrentValue(resource), change);
			state.updateResourceValue(resource, newValue);
			
			if ( !state.isValueWithinBounds(resource, newValue) ) {
				state.setInconsistent();
			}
		}
	}
	
	private NumericalTerm calculateNewValue(NumericalTerm current, Term change) {
		Term operation = change.get(0);
		
		if ( operation.equals(Term.sym("+")) ) {
			return current.add((NumericalTerm)change.get(1));
		} else if ( operation.equals(Term.sym("-")) ) {
			return current.sub((NumericalTerm)change.get(1));
		} else if ( operation.equals(Term.sym("=")) ) {
			return (NumericalTerm)change.get(1);
		} else {
			throw new IllegalArgumentException("Unsupported resource change " + change + ".\n"
					+ "\tUse (= n), (+ n), or (- n) to set, increase, or decrese current value to/by numerical n.");
		}
	}
	
	private void advanceUnusedResources(ResourceState state, int step) {
		state.advanceUnusedResources(step);
	}
	
	private void logResourceProfiles(ResourceState state) {
		Logger.msg(name, "Profile consistent? " + state.isConsistent());
		Logger.incDepth();
		state.logProfiles(name);
		Logger.decDepth();
	}
	
	private static class ResourceState {
		private Map<Term, LinkedList<NumericalTerm>> resourceProfiles = new HashMap<>();
		private Map<Term, NumericalTerm> minValue = new HashMap<>();
		private Map<Term, NumericalTerm> maxValue = new HashMap<>();
		private boolean consistent = true;
		
		public void addResourceProfile(Term resource, NumericalTerm initialValue) {
			LinkedList<NumericalTerm> profile = new LinkedList<>();
			profile.add(initialValue);
			resourceProfiles.put(resource, profile);
		}
		
		public void setResourceBounds(Term resource, NumericalTerm min, NumericalTerm max) {
			minValue.put(resource, min);
			maxValue.put(resource, max);
		}
		
		public boolean hasResource(Term resource) {
			return resourceProfiles.containsKey(resource);
		}
		
		public NumericalTerm getCurrentValue(Term resource) {
			return resourceProfiles.get(resource).getLast();
		}
		
		public void updateResourceValue(Term resource, NumericalTerm newValue) {
			resourceProfiles.get(resource).addLast(newValue);
		}
		
		public boolean isValueWithinBounds(Term resource, NumericalTerm value) {
			return !value.greaterThan(maxValue.get(resource)) && 
				   !value.lessThan(minValue.get(resource));
		}
		
		public void setInconsistent() {
			consistent = false;
		}
		
		public boolean isConsistent() {
			return consistent;
		}
		
		public void advanceUnusedResources(int step) {
			for ( Term resource : resourceProfiles.keySet() ) {
				if ( resourceProfiles.get(resource).size() < step+1 ) {
					NumericalTerm lastValue = resourceProfiles.get(resource).getLast();
					resourceProfiles.get(resource).add(lastValue);
				}
			}
		}
		
		public void logProfiles(String name) {
			for (Map.Entry<Term, LinkedList<NumericalTerm>> entry : resourceProfiles.entrySet()) {
				Logger.msg(name, entry.getKey() + " " + entry.getValue());
			}
		}
	}