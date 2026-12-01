public Term apply(Term arg) {
	if (!evaluatable(arg)) {
		return arg;
	}

	enterEvaluation(arg);

	Term result;
	String tail = "";

	if (isFunctionCall(arg)) {
		Term operator = resolveOperator(arg.get(0));
		tail = logFunctionEvaluation(arg, operator);
		result = evaluateFunctionCall(arg, operator);
	} else {
		result = evaluateNonFunctionTerm(arg);
	}

	logEvaluationResult(result, tail);
	recursion_depth--;

	return result;
}

private boolean isFunctionCall(Term arg) {
	return arg instanceof TupleTerm && arg.size() > 0;
}

private void enterEvaluation(Term arg) {
	recursion_depth++;

	call_counter.putIfAbsent(recursion_depth, 0);
	call_counter.put(recursion_depth, call_counter.get(recursion_depth) + 1);
	max_recursion_depth = Math.max(max_recursion_depth, recursion_depth);

	if (verbosity == 1) {
		Logger.msg("EVAL", arg.toString());
		Logger.incDepth();
	}
}

private Term evaluateNonFunctionTerm(Term arg) {
	if (arg instanceof ListTerm) {
		logRecursiveEvaluation("List", arg);
		return evaluateList(arg);
	}

	if (arg instanceof SetTerm) {
		logRecursiveEvaluation("Set", arg);
		return evaluateSet(arg);
	}

	if (arg instanceof KeyValueTerm) {
		logRecursiveEvaluation("Key Value Term", arg);
		return Term.keyVal(apply(arg.getKey()), apply(arg.getValue()));
	}

	if (arg instanceof ReferenceTerm) {
		logRecursiveEvaluation("Reference", arg);
		Term resolved = db.resolveReference((ReferenceTerm) arg);
		return follow_reference ? apply(resolved) : resolved;
	}

	logAtomicTerm(arg);
	return arg;
}

private Term evaluateList(Term arg) {
	LockableList evaluated = new LockableList();
	for (Term element : arg.asList()) {
		evaluated.add(apply(element));
	}
	return Term.list(evaluated);
}

private Term evaluateSet(Term arg) {
	LockableSet evaluated = new LockableSet();
	for (Term element : arg.asSet()) {
		evaluated.add(apply(element));
	}
	return Term.set(evaluated);
}

private Term resolveOperator(Term operator) {
	if (!(operator instanceof ReferenceTerm)) {
		return operator;
	}

	ReferenceTerm reference = (ReferenceTerm) operator;
	if (reference.asRef().getRefTarget() instanceof SymbolicTerm) {
		SymbolicTerm uri = reference.asRef().convert2uri();
		if (fReg.getFunction(uri) != null) {
			return uri;
		}
	}

	return db.resolveReference(reference);
}

private Term evaluateFunctionCall(Term arg, Term operator) {
	LockableList resolvedArguments = new LockableList(
			LockableList.ListType.ArrayList,
			MapType.LinkedHashMap);

	Term processedOperator = apply(operator);
	if (!fReg.hasFunction(processedOperator)) {
		resolvedArguments.add(processedOperator);
	}

	Function function = fReg.getFunctionOrDefault(processedOperator, identity);
	boolean pushedSelf = resolveArguments(
			arg,
			processedOperator,
			function,
			resolvedArguments);

	Term processedArguments = createProcessedArguments(resolvedArguments);
	Term result = invokeFunction(function, operator, processedArguments);

	if (pushedSelf) {
		selfStack.pop();
	}

	return result;
}

private boolean resolveArguments(
		Term arg,
		Term processedOperator,
		Function function,
		LockableList resolvedArguments) {
	if (function instanceof LazyFunction) {
		addLazyArguments(arg, resolvedArguments);
		return false;
	}

	boolean pushedSelf = false;
	for (int i = 1; i < arg.size(); i++) {
		Term resolvedArgument = resolveReferenceArgument(arg.get(i));
		resolvedArgument = substituteCurrentSelf(
				resolvedArgument,
				processedOperator,
				i);

		if (processedOperator.equals(Uri.TYPE) && i == 2) {
			Substitution selfSubstitution = createSelfSubstitution(
					resolvedArguments.get(0));
			resolvedArgument = resolvedArgument.substitute(selfSubstitution);
			selfStack.push(selfSubstitution);
			pushedSelf = true;
		}

		resolvedArguments.add(apply(resolvedArgument));
	}

	return pushedSelf;
}

private void addLazyArguments(Term arg, LockableList resolvedArguments) {
	for (int i = 1; i < arg.size(); i++) {
		resolvedArguments.add(arg.get(i));
	}
}

private Term resolveReferenceArgument(Term argument) {
	if (argument instanceof ReferenceTerm) {
		return db.resolveReference((ReferenceTerm) argument);
	}
	return argument;
}

private Term substituteCurrentSelf(
		Term argument,
		Term processedOperator,
		int argumentIndex) {
	if (selfStack.isEmpty()) {
		return argument;
	}

	if (!processedOperator.equals(Uri.TYPE) || argumentIndex == 1) {
		return argument.substitute(selfStack.peek());
	}

	return argument;
}

private Substitution createSelfSubstitution(Term self) {
	Substitution substitution = new Substitution();
	substitution.add(SELF, self);
	substitution.add(SELF_ALT, self);
	return substitution;
}

private Term createProcessedArguments(LockableList resolvedArguments) {
	if (resolvedArguments.size() == 1) {
		return resolvedArguments.get(0);
	}
	return Term.tuple(resolvedArguments);
}

private Term invokeFunction(
		Function function,
		Term operator,
		Term processedArguments) {
	try {
		if (verbosity >= 1) {
			Logger.msg(
					"EVAL",
					"Calling: " + operator + "  with " + processedArguments);
		}
		return function.apply(processedArguments);
	} catch (Exception e) {
		reportEvaluationFailure(operator, processedArguments, e);
	} catch (Error e) {
		reportEvaluationFailure(operator, processedArguments, e);
	}

	return null;
}

private void reportEvaluationFailure(
		Term operator,
		Term processedArguments,
		Throwable error) {
	System.err.println("Operator: " + Logger.prettyPrint(operator, 1));
	System.err.println(
			"Arguments: " + Logger.prettyPrint(processedArguments, 1));
	error.printStackTrace();
	System.exit(0);
}

private String logFunctionEvaluation(Term arg, Term operator) {
	if (verbosity <= 0) {
		return "";
	}

	if (verbosity >= 2) {
		Logger.msg("EVAL", "Function: " + abbreviate(arg));
		Logger.incDepth();
		Logger.msg("EVAL", "Argument", Logger.prettyPrint(arg, 0));
		Logger.msg("EVAL", "Recursive Eval");
		Logger.incDepth();
	}

	return operator.toString();
}

private void logRecursiveEvaluation(String type, Term arg) {
	if (verbosity < 2) {
		return;
	}

	Logger.msg("EVAL", type + ": " + abbreviate(arg));
	Logger.incDepth();
	Logger.msg("EVAL", "Argument", arg.toString());
	Logger.msg("EVAL", "Recursive Eval");
	Logger.incDepth();
}

private void logAtomicTerm(Term arg) {
	if (verbosity < 2) {
		return;
	}

	Logger.msg("EVAL", "Function Reference: " + arg);
	Logger.incDepth();
	Logger.incDepth();
}

private String abbreviate(Term term) {
	String value = term.toString();
	return value.substring(0, Math.min(30, value.length()));
}

private void logEvaluationResult(Term result, String tail) {
	if (verbosity <= 0) {
		return;
	}

	if (verbosity >= 2) {
		Logger.decDepth();
		Logger.msg(
				"EVAL",
				"Result " + result.toString() + " // " + tail,
				result.toString());
		Logger.decDepth();
	} else {
		Logger.decDepth();
		Logger.msg("EVAL", result.toString() + " // " + tail);
	}
}