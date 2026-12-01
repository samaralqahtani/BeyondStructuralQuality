private boolean evaluatable( Term arg ) {
		if (arg instanceof SymbolicTerm || arg instanceof NumericalTerm || 
		    arg instanceof VariableTerm || arg instanceof StringTerm) {
			return false;
		}
		
		if (arg instanceof ReferenceTerm) {
			return true;
		}
		
		if (arg instanceof FunctionReferenceTerm) {
			return false;
		}
		
		if (arg instanceof KeyValueTerm) {
			return evaluatable(arg.getKey()) || evaluatable(arg.getValue());
		}
		
		if (arg instanceof CollectionTerm) {
			return evaluatableCollection(arg.asCollection());
		}
		
		if (arg instanceof TupleTerm) {
			return evaluatableTuple((TupleTerm) arg);
		}
		
		return false;
	}
	
	private boolean evaluatableCollection(Collection<Term> collection) {
		for (Term term : collection) {
			if (evaluatable(term)) {
				return true;
			}
		}
		return false;
	}
	
	private boolean evaluatableTuple(TupleTerm tuple) {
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