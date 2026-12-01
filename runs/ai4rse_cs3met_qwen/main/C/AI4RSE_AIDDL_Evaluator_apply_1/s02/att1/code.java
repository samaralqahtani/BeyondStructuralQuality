public Term apply( Term arg ) {		
		if ( !this.evaluatable(arg) ) {
			return arg;
		}
		
		recursion_depth++;
		updateCallCounter();
		
		if ( verbosity == 1 ) {
			Logger.msg("EVAL", arg.toString());
			Logger.incDepth();
		}
		
		Term result = evaluateTerm(arg);
		
		logResult(arg, result);
		recursion_depth--;
		return result;
	}
	
	private void updateCallCounter() {
		call_counter.putIfAbsent(recursion_depth, 0);
		Integer current = call_counter.get(recursion_depth);
		call_counter.put(recursion_depth, current+1);
		if ( recursion_depth > max_recursion_depth ) {
			max_recursion_depth = recursion_depth;
		}
	}
	
	private Term evaluateTerm(Term arg) {
		if ( !(arg instanceof TupleTerm) || arg.size() == 0 ) {
			return evaluateNonTupleTerm(arg);
		} else {
			return evaluateTupleTerm(arg);
		}
	}
	
	private Term evaluateNonTupleTerm(Term arg) {
		if ( arg instanceof ListTerm ) {
			return evaluateListTerm(arg);
		} else if ( arg instanceof SetTerm ) {
			return evaluateSetTerm(arg);
		} else if ( arg instanceof KeyValueTerm ) {
			return evaluateKeyValueTerm(arg);
		} else if ( arg instanceof ReferenceTerm ) {
			return evaluateReferenceTerm(arg);
		} else {
			logFunctionReference(arg);
			return arg;
		}
	}
	
	private Term evaluateListTerm(Term arg) {
		logCollectionEvaluation("List", arg);
		LockableList newCol = new LockableList();
		for ( Term t : arg.asList() ) {
			newCol.add(this.apply(t));
		}
		return Term.list(newCol);
	}
	
	private Term evaluateSetTerm(Term arg) {
		logCollectionEvaluation("Set", arg);
		LockableSet newCol = new LockableSet();
		for ( Term t : arg.asSet() ) {
			newCol.add(this.apply(t));
		}
		return Term.set(newCol);
	}
	
	private Term evaluateKeyValueTerm(Term arg) {
		logKeyValueEvaluation(arg);
		return Term.keyVal(this.apply(arg.getKey()), this.apply(arg.getValue()));
	}
	
	private Term evaluateReferenceTerm(Term arg) {
		logReferenceEvaluation(arg);
		if ( this.follow_reference ) {
			return this.apply(db.resolveReference((ReferenceTerm)arg));
		} else {
			return db.resolveReference((ReferenceTerm)arg);
		}
	}
	
	private Term evaluateTupleTerm(Term arg) {
		Term operator = arg.get(0);
		operator = resolveOperator(operator);
		
		String tail = logFunctionEvaluation(operator, arg);
		
		LockableList resolvedArguments = new LockableList(LockableList.ListType.ArrayList, MapType.LinkedHashMap);
		
		Term processed_op = this.apply(operator);
		if ( !fReg.hasFunction(processed_op) ) {
			resolvedArguments.add(processed_op);	
		}
		
		Function f = fReg.getFunctionOrDefault(processed_op, identity);
		boolean doPop = processArguments(arg, resolvedArguments, f, processed_op);
		
		Term processedArgs = createProcessedArgs(resolvedArguments);
		Term result = callFunction(f, processedArgs, operator);
		
		if ( doPop ) selfStack.pop();
		return result;
	}
	
	private Term resolveOperator(Term operator) {
		if ( operator instanceof ReferenceTerm ) {
			if ( operator.asRef().getRefTarget() instanceof SymbolicTerm ) {
				SymbolicTerm uri = operator.asRef().convert2uri();
				if ( fReg.getFunction(uri) != null ) {
					operator = uri;
				} else {
					operator = db.resolveReference((ReferenceTerm) operator);
				}
			} else {
				operator = db.resolveReference((ReferenceTerm) operator);
			}
		}
		return operator;
	}
	
	private boolean processArguments(Term arg, LockableList resolvedArguments, Function f, Term processed_op) {
		boolean doPop = false;
		for ( int i = 1 ; i < arg.size() ; i++ ) {
			if ( !(f instanceof LazyFunction) ) {
				Term res_arg = processArgument(arg, i);
				res_arg = applySubstitutions(res_arg, processed_op, i);
				
				if ( processed_op.equals(Uri.TYPE) && i == 2 ) {
					doPop = handleTypeFunction(res_arg, resolvedArguments);
				}
				
				res_arg = this.apply(res_arg);
				resolvedArguments.add(res_arg);
			} else {
				resolvedArguments.add(arg.get(i));
			}
		}
		return doPop;
	}
	
	private Term processArgument(Term arg, int index) {
		if ( arg.get(index) instanceof ReferenceTerm )
			return db.resolveReference((ReferenceTerm) arg.get(index));
		else
			return arg.get(index);
	}
	
	private Term applySubstitutions(Term res_arg, Term processed_op, int i) {
		if ( !this.selfStack.isEmpty() ) {
			if ( !processed_op.equals(Uri.TYPE) ) {
				res_arg = res_arg.substitute(this.selfStack.peek());
			} else if ( i == 1 ) {
				res_arg = res_arg.substitute(this.selfStack.peek());
			}
		}
		return res_arg;
	}
	
	private boolean handleTypeFunction(Term res_arg, LockableList resolvedArguments) {
		Substitution s = new Substitution();
		s.add(SELF, resolvedArguments.get(0));
		s.add(SELF_ALT, resolvedArguments.get(0));
		res_arg = res_arg.substitute(s);
		selfStack.push(s);
		return true;
	}
	
	private Term createProcessedArgs(LockableList resolvedArguments) {
		if ( resolvedArguments.size() == 1 ) {
			return resolvedArguments.get(0);
		} else {
			return Term.tuple(resolvedArguments);
		}
	}
	
	private Term callFunction(Function f, Term processedArgs, Term operator) {
		try {
			if ( verbosity >= 1 ) {
				Logger.msg("EVAL", "Calling: " + operator +"  with " + processedArgs);
			}
			return f.apply(processedArgs);
		} catch ( Exception e ) {
			handleFunctionError(e, operator, processedArgs);
			return null;
		} catch ( Error e ) {
			handleFunctionError(e, operator, processedArgs);
			return null;
		}
	}
	
	private void handleFunctionError(Throwable e, Term operator, Term processedArgs) {
		System.err.println("Operator: " + Logger.prettyPrint(operator,1));
		System.err.println("Arguments: " + Logger.prettyPrint(processedArgs, 1));
		e.printStackTrace();
		System.exit(0);
	}
	
	private void logCollectionEvaluation(String type, Term arg) {
		if ( verbosity >= 2 ) {
			Logger.msg("EVAL", type + ": " + arg.toString().substring(0, Math.min(30, arg.toString().length())));
			Logger.incDepth();
			Logger.msg("EVAL", "Argument", arg.toString());	
			Logger.msg("EVAL", "Recursive Eval");
			Logger.incDepth();
		}
	}
	
	private void logKeyValueEvaluation(Term arg) {
		if ( verbosity >= 2 ) {
			Logger.msg("EVAL", "Key Value Term: " + arg.toString().substring(0, Math.min(30, arg.toString().length())));
			Logger.incDepth();
			Logger.msg("EVAL", "Argument", arg.toString());
			Logger.msg("EVAL", "Recursive Eval");
			Logger.incDepth();
		}
	}
	
	private void logReferenceEvaluation(Term arg) {
		if ( verbosity >= 2 ) {
			Logger.msg("EVAL", "Reference: " + arg.toString().substring(0,  Math.min(30, arg.toString().length())));
			Logger.incDepth();
			Logger.msg("EVAL", "Argument", arg.toString());
			Logger.msg("EVAL", "Recursive Eval");
			Logger.incDepth();
		}
	}
	
	private String logFunctionEvaluation(Term operator, Term arg) {
		String tail = "";
		if ( verbosity > 0 ) {
			tail = operator.toString();
			if ( verbosity >= 2 ) {
				Logger.msg("EVAL", "Function: " + arg.toString().substring(0, Math.min(30, arg.toString().length())));
				Logger.incDepth();
				Logger.msg("EVAL", "Argument", Logger.prettyPrint(arg, 0));
				Logger.msg("EVAL", "Recursive Eval");
				Logger.incDepth();
			}
		}
		return tail;
	}
	
	private void logFunctionReference(Term arg) {
		if ( verbosity >= 2 ) {
			Logger.msg("EVAL", "Function Reference: " + arg.toString());
			Logger.incDepth();
			Logger.incDepth();
		}
	}
	
	private void logResult(Term arg, Term result) {
		String tail = "";
		if ( arg instanceof TupleTerm && arg.size() > 0 ) {
			Term operator = arg.get(0);
			if ( operator instanceof ReferenceTerm ) {
				if ( operator.asRef().getRefTarget() instanceof SymbolicTerm ) {
					SymbolicTerm uri = operator.asRef().convert2uri();
					if ( fReg.getFunction(uri) != null ) {
						operator = uri;
					} else {
						operator = db.resolveReference((ReferenceTerm) operator);
					}
				} else {
					operator = db.resolveReference((ReferenceTerm) operator);
				}
			}
			tail = operator.toString();
		}
		
		if ( verbosity > 0 ) {
			if ( verbosity >= 2 ) {
				Logger.decDepth();
				Logger.msg("EVAL", "Result " + result.toString() + " // " + tail, result.toString());
				Logger.decDepth();
			} else {
				Logger.decDepth();
				Logger.msg("EVAL", result.toString() + " // " + tail);
			}
		}
	}