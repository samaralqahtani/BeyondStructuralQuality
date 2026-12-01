public Term apply( Term args ) {
		SetTerm g = args.get(PlanningTerm.Goal).asSet();
		SetTerm Q = args.get(Term.sym("query")).asSet();
		TupleTerm O = args.get(Term.sym("ontology")).asTuple();
		
		QueryProcessor processor = new QueryProcessor(g, Q, O, verbose, name);
		return processor.processQueries();
	}
	
	private static class QueryProcessor {
		private final SetTerm initialGoals;
		private final SetTerm queries;
		private final TupleTerm ontology;
		private final int verbose;
		private final String name;
		private SetTerm currentGoals;
		private boolean satisfiable = true;
		private final Set<Term> inferredGoals = new HashSet<>();
		
		public QueryProcessor(SetTerm initialGoals, SetTerm queries, TupleTerm ontology, int verbose, String name) {
			this.initialGoals = initialGoals;
			this.queries = queries;
			this.ontology = ontology;
			this.verbose = verbose;
			this.name = name;
			this.currentGoals = initialGoals;
		}
		
		public Term processQueries() {
			for (Term query : queries) {
				processQuery(query);
			}
			
			logFinalGoals();
			return buildResult();
		}
		
		private void processQuery(Term query) {
			if (verbose >= 1) {
				Logger.msg(name, "Query: " + query);
				Logger.incDepth();
			}
			
			Term goal = query.get(0);
			Term sig = query.get(1);
			
			Term result = inferGoal(goal, sig);
			
			if (verbose >= 1) {
				Logger.decDepth();
				Logger.msg(name, "Usable goal: " + result);
			}
			
			if (result != null) {
				inferredGoals.add(result);
				currentGoals = (SetTerm) currentGoals.remove(goal).add(result);
			}
		}
		
		private Term inferGoal(Term goal, Term sig) {
			boolean isKeyValuePair = (goal instanceof KeyValueTerm);
			TupleTerm goalTuple = getGoalTuple(goal, isKeyValuePair);
			TupleTerm sigTuple = getSigTuple(sig, isKeyValuePair);
			
			List<Term> tupleResult = new ArrayList<>();
			if (!inferTupleElements(goalTuple, sigTuple, tupleResult)) {
				return handleUnreachableGoal(goal);
			}
			
			return buildResultTerm(tupleResult, goal, sig, isKeyValuePair);
		}
		
		private TupleTerm getGoalTuple(Term goal, boolean isKeyValuePair) {
			return isKeyValuePair ? goal.getKey().asTuple() : goal.asTuple();
		}
		
		private TupleTerm getSigTuple(Term sig, boolean isKeyValuePair) {
			return isKeyValuePair ? sig.getKey().asTuple() : sig.asTuple();
		}
		
		private boolean inferTupleElements(TupleTerm goalTuple, TupleTerm sigTuple, List<Term> tupleResult) {
			for (int i = 0; i < goalTuple.size(); i++) {
				Term result = infer(goalTuple.get(i), sigTuple.get(i), ontology);
				if (result != null) {
					tupleResult.add(result);
				} else {
					satisfiable = false;
					return false;
				}
			}
			return true;
		}
		
		private Term buildResultTerm(List<Term> tupleResult, Term goal, Term sig, boolean isKeyValuePair) {
			if (!isKeyValuePair) {
				return Term.tuple(tupleResult);
			}
			
			Term valueResult = infer(goal.getValue(), sig.getValue(), ontology);
			if (valueResult != null) {
				tupleResult.add(valueResult);
				return Term.keyVal(Term.tuple(tupleResult.subList(0, tupleResult.size() - 1)), valueResult);
			} else {
				satisfiable = false;
				return handleUnreachableGoal(goal);
			}
		}
		
		private Term handleUnreachableGoal(Term goal) {
			if (verbose >= 1) {
				Logger.msg(name, "Goal unreachable: " + goal);
			}
			return null;
		}
		
		private void logFinalGoals() {
			if (verbose >= 1) {
				Logger.msg(name, "New set of goals: " + currentGoals);
			}
		}
		
		private Term buildResult() {
			LockableList rList = new LockableList();
			rList.add(Term.keyVal(LogicTerm.SAT, Term.bool(satisfiable)));
			rList.add(Term.keyVal(PlanningTerm.Goal, currentGoals));
			return Term.list(rList);
		}
		
		private Term infer(Term goalElement, Term sigElement, TupleTerm ontology) {
			// This method would need to be implemented based on the original logic
			// It's referenced in the original code but not provided in the snippet
			return null;
		}
	}