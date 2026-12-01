public Term apply( Term arg ) {		
		if ( !this.evaluatable(arg) ) {
			return arg;
		}
		
		return applyWithEvaluation(arg);
	}

	private Term applyWithEvaluation(Term arg) {
		updateRecursionTracking();
		
		if ( verbosity == 1 ) {
			logEvaluationStart(arg);
		}
		
		Term result = processTerm(arg);
		
		logEvaluationEnd(result, arg);
		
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

	private void logEvaluationStart(Term arg) {
		Logger.msg("EVAL", arg.toString());
		Logger.incDepth();
	}

	private void logEvaluationEnd(Term result, Term arg) {
		String tail = getOperatorString(arg);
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

	private String getOperatorString(Term arg) {
		if (arg instanceof TupleTerm && arg.size() > 0) {
			Term operator = arg.get(0);
			if (operator instanceof ReferenceTerm) {
				return resolveOperatorName((ReferenceTerm) operator);
			}
			return operator.toString();
		}
		return "";
	}

	private String resolveOperatorName(ReferenceTerm reference) {
		if (reference.getRefTarget() instanceof SymbolicTerm) {
			SymbolicTerm uri = reference.convert2uri();
			if (fReg.getFunction(uri) != null) {
				return uri.toString();
			}
		}
		return db.resolveReference(reference).toString();
	}

	private Term processTerm(Term arg) {
		if (!(arg instanceof TupleTerm) || arg.size() == 0) {
			return processNonTupleTerm(arg);
		} else {
			return processTupleTerm(arg);
		}
	}

	private Term processNonTupleTerm(Term arg) {
		if (arg instanceof ListTerm) {
			return processListTerm((ListTerm) arg);
		} else if (arg instanceof SetTerm) {
			return processSetTerm((SetTerm) arg);
		} else if (arg instanceof KeyValueTerm) {
			return processKeyValueTerm((KeyValueTerm) arg);
		} else if (arg instanceof ReferenceTerm) {
			return processReferenceTerm((ReferenceTerm) arg);
		} else {
			return processFunctionReference(arg);
		}
	}

	private Term processListTerm(ListTerm arg) {
		if (verbosity >= 2) {
			logCollectionProcessing("List", arg);
		}
		
		LockableList newCol = new LockableList();
		for (Term t : arg.asList()) {
			newCol.add(this.apply(t));
		}
		return Term.list(newCol);
	}

	private Term processSetTerm(SetTerm arg) {
		if (verbosity >= 2) {
			logCollectionProcessing("Set", arg);
		}
		
		LockableSet newCol = new LockableSet();
		for (Term t : arg.asSet()) {
			newCol.add(this.apply(t));
		}
		return Term.set(newCol);
	}

	private void logCollectionProcessing(String type, Term arg) {
		Logger.msg("EVAL", type + ": " + arg.toString().substring(0, Math.min(30, arg.toString().length())));
		Logger.incDepth();
		Logger.msg("EVAL", "Argument", arg.toString());	
		Logger.msg("EVAL", "Recursive Eval");
		Logger.incDepth();
	}

	private Term processKeyValueTerm(KeyValueTerm arg) {
		if (verbosity >= 2) {
			Logger.msg("EVAL", "Key Value Term: " + arg.toString().substring(0, Math.min(30, arg.toString().length())));
			Logger.incDepth();
			Logger.msg("EVAL", "Argument", arg.toString());
			Logger.msg("EVAL", "Recursive Eval");
			Logger.incDepth();
		}
		return Term.keyVal(this.apply(arg.getKey()), this.apply(arg.getValue()));
	}

	private Term processReferenceTerm(ReferenceTerm arg) {
		if (verbosity >= 2) {
			Logger.msg("EVAL", "Reference: " + arg.toString().substring(0, Math.min(30, arg.toString().length())));
			Logger.incDepth();
			Logger.msg("EVAL", "Argument", arg.toString());
			Logger.msg("EVAL", "Recursive Eval");
			Logger.incDepth();
		}
		if (this.follow_reference) {
			return this.apply(db.resolveReference(arg));
		} else {
			return db.resolveReference(arg);
		}
	}

	private Term processFunctionReference(Term arg) {
		if (verbosity >= 2) {
			Logger.msg("EVAL", "Function Reference: " + arg.toString());
			Logger.incDepth();
			Logger.incDepth();
		}
		return arg;
	}

	private Term processTupleTerm(Term arg) {
		Term operator = arg.get(0);
		operator = resolveOperator(operator);
		
		if (verbosity > 0) {
			logFunctionProcessing(arg, operator);
		}
		
		return evaluateFunctionCall(arg, operator);
	}

	private Term resolveOperator(Term operator) {
		if (operator instanceof ReferenceTerm) {
			if (operator.asRef().getRefTarget() instanceof SymbolicTerm) {
				SymbolicTerm uri = operator.asRef().convert2uri();
				if (fReg.getFunction(uri) != null) {
					return uri;
				}
			}
			return db.resolveReference((ReferenceTerm) operator);
		}
		return operator;
	}

	private void logFunctionProcessing(Term arg, Term operator) {
		Logger.msg("EVAL", "Function: " + arg.toString().substring(0, Math.min(30, arg.toString().length())));
		Logger.incDepth();
		Logger.msg("EVAL", "Argument", Logger.prettyPrint(arg, 0));
		Logger.msg("EVAL", "Recursive Eval");
		Logger.incDepth();
	}

	private Term evaluateFunctionCall(Term arg, Term operator) {
		LockableList resolvedArguments = new LockableList(LockableList.ListType.ArrayList, MapType.LinkedHashMap);
		
		Term processed_op = this.apply(operator);
		if (!fReg.hasFunction(processed_op)) {
			resolvedArguments.add(processed_op);	
		}
		
		boolean doPop = false;
		Function f = fReg.getFunctionOrDefault(processed_op, identity);
		
		for (int i = 1; i < arg.size(); i++) {
			if (!(f instanceof LazyFunction)) {
				doPop = processEagerArgument(arg, resolvedArguments, processed_op, i, doPop);
			} else {
				resolvedArguments.add(arg.get(i));
			}
		}
		
		Term processedArgs = createProcessedArguments(resolvedArguments);
		
		Term result = executeFunction(f, processedArgs, operator);
		
		if (doPop) selfStack.pop();
		return result;
	}

	private boolean processEagerArgument(Term arg, LockableList resolvedArguments, 
										Term processed_op, int i, boolean doPop) {
		Term res_arg = resolveArgumentIfNeeded(arg, i);
		
		if (!this.selfStack.isEmpty()) {
			if (!processed_op.equals(Uri.TYPE)) {
				res_arg = res_arg.substitute(this.selfStack.peek());
			} else if (i == 1) {
				res_arg = res_arg.substitute(this.selfStack.peek());
			}
		}

		if (processed_op.equals(Uri.TYPE) && i == 2) {
			doPop = setupTypeSubstitution(resolvedArguments, res_arg);
		}
		
		res_arg = this.apply(res_arg);
		resolvedArguments.add(res_arg);
		return doPop;
	}

	private Term resolveArgumentIfNeeded(Term arg, int index) {
		if (arg.get(index) instanceof ReferenceTerm) {
			return db.resolveReference((ReferenceTerm) arg.get(index));
		}
		return arg.get(index);
	}

	private boolean setupTypeSubstitution(LockableList resolvedArguments, Term res_arg) {
		Substitution s = new Substitution();
		s.add(SELF, resolvedArguments.get(0));
		s.add(SELF_ALT, resolvedArguments.get(0));

		res_arg = res_arg.substitute(s);
		selfStack.push(s);
		
		return true;
	}

	private Term createProcessedArguments(LockableList resolvedArguments) {
		if (resolvedArguments.size() == 1) {
			return resolvedArguments.get(0);
		} else {
			return Term.tuple(resolvedArguments);
		}
	}

	private Term executeFunction(Function f, Term processedArgs, Term operator) {
		try {
			if (verbosity >= 1) {
				Logger.msg("EVAL", "Calling: " + operator + " with " + processedArgs);
			}
			return f.apply(processedArgs);
		} catch (Exception e) {
			handleFunctionError(e, operator, processedArgs);
			return null; // Unreachable due to System.exit(0)
		} catch (Error e) {
			handleFunctionError(e, operator, processedArgs);
			return null; // Unreachable due to System.exit(0)
		}
	}

	private void handleFunctionError(Throwable e, Term operator, Term processedArgs) {
		System.err.println("Operator: " + Logger.prettyPrint(operator, 1));
		System.err.println("Arguments: " + Logger.prettyPrint(processedArgs, 1));
		e.printStackTrace();
		System.exit(0);
	}