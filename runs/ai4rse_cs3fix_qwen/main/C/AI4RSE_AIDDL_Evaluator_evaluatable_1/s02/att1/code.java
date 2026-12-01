private boolean evaluatable( Term arg ) {
		Boolean answer = null;
		
		if (isNonEvaluatableTerminal(arg)) {
			answer = false;
		} else if (arg instanceof ReferenceTerm) {
			answer = true;
		} else if (arg instanceof FunctionReferenceTerm) {
			answer = false;
		} else if (arg instanceof KeyValueTerm) {
			answer = evaluatable(arg.getKey()) || evaluatable(arg.getValue());
		} else if (arg instanceof CollectionTerm) {
			answer = isCollectionEvaluatable(arg.asCollection());
		} else if (arg instanceof TupleTerm) {
			answer = isTupleEvaluatable((TupleTerm) arg);
		}
		
		if (answer == null) {
			answer = false;
		}
		
		return answer;
	}
	
	private boolean isNonEvaluatableTerminal(Term arg) {
		return arg instanceof SymbolicTerm 
			|| arg instanceof NumericalTerm 
			|| arg instanceof VariableTerm 
			|| arg instanceof StringTerm;
	}
	
	private boolean isCollectionEvaluatable(CollectionTerm collection) {
		for (Term c : collection) {
			if (evaluatable(c)) {
				return true;
			}
		}
		return false;
	}
	
	private boolean isTupleEvaluatable(TupleTerm tuple) {
		if (tuple.size() == 0) {
			return false;
		}
		
		if (fReg.hasFunction(tuple.get(0))) {
			return true;
		}
		
		for (int i = 0; i < tuple.size(); i++) {
			if (evaluatable(tuple.get(i))) {
				return true;
			}
		}
		
		return false;
	}