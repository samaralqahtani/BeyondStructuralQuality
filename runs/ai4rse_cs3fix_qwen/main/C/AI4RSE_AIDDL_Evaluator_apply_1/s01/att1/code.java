public Term apply( Term arg ) {		
		Term result = null;

		if ( !this.evaluatable(arg) ) {
			return arg;
		}
		
		updateRecursionTracking();
		
		if ( verbosity == 1 ) {
			Logger.msg("EVAL", arg.toString());
			Logger.incDepth();
		}
		
		String tail = "";
		
		if ( !(arg instanceof TupleTerm) || arg.size() == 0 ) {
			result = handleNonTupleTerm(arg, tail);
		} else {
			result = handleTupleTerm(arg, tail);
		}
		
		logResult(result, tail);
		
		recursion_depth--;
		return result;
	}

	private void updateRecursionTracking() {
		recursion_depth++;
		
		call_counter.putIfAbsent(recursion_depth, 0);
		Integer current = call_counter.get(recursion_depth);
		call_counter.put(recursion_depth, current+1);
		if ( recursion_depth > max_recursion_depth ) {
			max_recursion_depth = recursion_depth;
		}
	}

	private Term handleNonTupleTerm(Term arg, String tail) {
		if ( arg instanceof ListTerm ) {
			return processListTerm(arg);
		} else if ( arg instanceof SetTerm ) {
			return processSetTerm(arg);
		} else if ( arg instanceof KeyValueTerm ) {
			return processKeyValueTerm(arg);
		} else if ( arg instanceof ReferenceTerm ) {
			return processReferenceTerm(arg);
		} else {
			if ( verbosity >= 2 ) {
				Logger.msg("EVAL", "Function Reference: " + arg.toString());
				Logger.incDepth();
				Logger.incDepth();
			}
			return arg;
		}
	}

	private Term processListTerm(Term arg) {
		if ( verbosity >= 2 ) {
			Logger.msg("EVAL", "List: " + arg.toString().substring(0, Math.min(30, arg.toString().length())));
			Logger.incDepth();
			Logger.msg("EVAL", "Argument", arg.toString());	
			Logger.msg("EVAL", "Recursive Eval");
			Logger.incDepth();
		} 
		
		LockableList newCol = new LockableList();
		for ( Term t : arg.asList() ) {
			newCol.add(this.apply(t));
		}
		return Term.list(newCol);
	}

	private Term processSetTerm(Term arg) {
		if ( verbosity >= 2 ) {
			Logger.msg("EVAL", "Set: " + arg.toString().substring(0, Math.min(30, arg.toString().length())));
			Logger.incDepth();
			Logger.msg("EVAL", "Argument", arg.toString());	
			Logger.msg("EVAL", "Recursive Eval");
			Logger.incDepth();
		} 
		
		LockableSet newCol = new LockableSet();
		for ( Term t : arg.asSet() ) {
			newCol.add(this.apply(t));
		}
		return Term.set(newCol);
	}

	private Term processKeyValueTerm(Term arg) {
		if ( verbosity >= 2 ) {
			Logger.msg("EVAL", "Key Value Term: " + arg.toString().substring(0, Math.min(30, arg.toString().length())));
			Logger.incDepth();
			Logger.msg("EVAL", "Argument", arg.toString());
			Logger.msg("EVAL", "Recursive Eval");
			Logger.incDepth();
		}
		return Term.keyVal(this.apply(arg.getKey()), this.apply(arg.getValue()));
	}

	private Term processReferenceTerm(Term arg) {
		if ( verbosity >= 2 ) {
			Logger.msg("EVAL", "Reference: " + arg.toString().substring(0,  Math.min(30, arg.toString().length())));
			Logger.incDepth();
			Logger.msg("EVAL", "Argument", arg.toString());
			Logger.msg("EVAL", "Recursive Eval");
			Logger.incDepth();
		}
		if ( this.follow_reference ) {
			return this.apply(db.resolveReference((ReferenceTerm)arg));
		} else {
			return db.resolveReference((ReferenceTerm)arg);
		}
	}

	private Term handleTupleTerm(Term arg, String tail) {
		boolean doPop = false;
		Term operator = arg.get(0);	
		
		operator = resolveOperator(operator);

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
		
		return evaluateFunctionCall(arg, operator, doPop);
	}

	private Term resolveOperator(Term operator) {
		if ( operator instanceof ReferenceTerm ) {
			if ( operator.asRef().getRefTarget() instanceof SymbolicTerm ) {
				SymbolicTerm uri = operator.asRef().convert2uri();
				if ( fReg.getFunction(uri) != null ) {
					return uri;
				} else {
					return db.resolveReference((ReferenceTerm) operator);
				}
			} else {
				return db.resolveReference((ReferenceTerm) operator);
			}
		}
		return operator;
	}

	private Term evaluateFunctionCall(Term arg, Term operator, boolean doPop) {
		LockableList resolvedArguments = new LockableList(LockableList.ListType.ArrayList, MapType.LinkedHashMap);
		
		Term processed_op = this.apply(operator);
		if ( !fReg.hasFunction(processed_op) ) {
			resolvedArguments.add(processed_op);	
		}
		Function f = fReg.getFunctionOrDefault(processed_op, identity);
		
		for ( int i = 1 ; i < arg.size() ; i++ ) {
			if ( !(f instanceof LazyFunction) ) {
				Term res_arg = resolveAndProcessArgument(arg, i, processed_op);
				
				res_arg = applySelfSubstitution(res_arg, processed_op, i);
				
				doPop = handleTypeFunctionSpecialCase(res_arg, resolvedArguments, processed_op, i, doPop);
				
				res_arg = this.apply(res_arg);
				resolvedArguments.add(res_arg);
			} else {
				resolvedArguments.add(arg.get(i));
			}
		}
		
		return executeFunction(f, processed_op, resolvedArguments, doPop);
	}

	private Term resolveAndProcessArgument(Term arg, int index, Term processed_op) {
		Term res_arg;
		if ( arg.get(index) instanceof ReferenceTerm )
			res_arg = db.resolveReference((ReferenceTerm) arg.get(index));
		else
			res_arg = arg.get(index);
		
		return res_arg;
	}

	private Term applySelfSubstitution(Term res_arg, Term processed_op, int i) {
		if ( !this.selfStack.isEmpty() ) {
			if ( !processed_op.equals(Uri.TYPE) ) {
				res_arg = res_arg.substitute(this.selfStack.peek());
			} else if ( i == 1 ) {
				res_arg = res_arg.substitute(this.selfStack.peek());
			}
		}
		return res_arg;
	}

	private boolean handleTypeFunctionSpecialCase(Term res_arg, LockableList resolvedArguments, 
												  Term processed_op, int i, boolean doPop) {
		if ( processed_op.equals(Uri.TYPE) && i == 2 ) {
			Substitution s = new Substitution();
			s.add(SELF, resolvedArguments.get(0));
			s.add(SELF_ALT, resolvedArguments.get(0));

			res_arg = res_arg.substitute(s);
			selfStack.push(s);
			
			return true;
		}
		return doPop;
	}

	private Term executeFunction(Function f, Term processed_op, LockableList resolvedArguments, boolean doPop) {
		Term processedArgs = prepareProcessedArguments(resolvedArguments);
		
		try {
			if ( verbosity >= 1 ) {
				Logger.msg("EVAL", "Calling: " + processed_op +"  with " + processedArgs);
			}
			Term result = f.apply(processedArgs);
			
			if ( doPop ) selfStack.pop();
			return result;
		} catch ( Exception e ) {
			handleFunctionException(e, processed_op, processedArgs);
		} catch ( Error e ) {
			handleFunctionException(e, processed_op, processedArgs);
		}
		
		if ( doPop ) selfStack.pop();
		return null;
	}

	private Term prepareProcessedArguments(LockableList resolvedArguments) {
		Term processedArgs;
		if ( resolvedArguments.size() == 1 ) {
			processedArgs = resolvedArguments.get(0);
		} else {
			processedArgs = Term.tuple(resolvedArguments);
		}
		return processedArgs;
	}

	private void handleFunctionException(Throwable e, Term operator, Term processedArgs) {
		System.err.println("Operator: " + Logger.prettyPrint(operator,1));
		System.err.println("Arguments: " + Logger.prettyPrint(processedArgs, 1));
		e.printStackTrace();
		
		System.exit(0);
	}

	private void logResult(Term result, String tail) {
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