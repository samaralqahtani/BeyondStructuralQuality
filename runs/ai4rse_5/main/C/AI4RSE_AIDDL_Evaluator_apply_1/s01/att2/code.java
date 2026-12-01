public Term apply(Term arg) {
	if (!evaluatable(arg)) {
		return arg;
	}

	beginEvaluation(arg);

	Term result;
	String tail = "";

	if (isFunctionCall(arg)) {
		Term operator = resolveOperator(arg.get(0));
		if (verbosity > 0) {
			tail = operator.toString();
		}
		logFunctionEvaluation(arg);
		result = evaluateFunctionCall(arg, operator);
	} else {
		result = evaluateNonFunctionTerm(arg);
	}

	logEvaluationResult(result, tail);
	recursion_depth--;
	return result;
}

private void beginEvaluation(Term arg) {
	recursion_depth++;

	Integer count = call_counter.get(recursion_depth);
	call_counter.put(recursion_depth, count == null ? 1 : count + 1);

	if (recursion_depth > max_recursion_depth) {
		max_recursion_depth = recursion_depth;
	}

	if (verbosity == 1) {
		Logger.msg("EVAL", arg.toString());
		Logger.incDepth();
	}
}

private boolean isFunctionCall(Term arg) {
	return arg instanceof TupleTerm && arg.size() > 0;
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
		return evaluateReference((ReferenceTerm) arg);
	}

	logAtomicTerm(arg);
	return arg;
}

private Term evaluateList(Term arg) {
	LockableList evaluatedTerms = new LockableList();
	for (Term term : arg.asList()) {
		evaluatedTerms.add(apply(term));
	}
	return Term.list(evaluatedTerms);
}

private Term evaluateSet(Term arg) {
	LockableSet evaluatedTerms = new LockableSet();
	for (Term term : arg.asSet()) {
		evaluatedTerms.add(apply(term));
	}
	return Term.set(evaluatedTerms);
}

private Term evaluateReference(ReferenceTerm reference) {
	Term resolved = db.resolveReference(reference);
	return follow_reference ? apply(resolved) : resolved;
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

private Term evaluateFunctionCall(Term expression, Term operator) {
	Term processedOperator = apply(operator);
	Function function =
			fReg.getFunctionOrDefault(processedOperator, identity);

	boolean popSelfStack =
			!(function instanceof LazyFunction)
			&& processedOperator.equals(Uri.TYPE)
			&& expression.size() > 2;

	Term arguments =
			prepareFunctionArguments(expression, processedOperator, function);
	Term result = invokeFunction(function, operator, arguments);

	if (popSelfStack) {
		selfStack.pop();
	}

	return result;
}

private Term prepareFunctionArguments(
		Term expression,
		Term processedOperator,
		Function function) {

	LockableList arguments = new LockableList(
			LockableList.ListType.ArrayList,
			MapType.LinkedHashMap);

	if (!fReg.hasFunction(processedOperator)) {
		arguments.add(processedOperator);
	}

	for (int index = 1; index < expression.size(); index++) {
		arguments.add(prepareArgument(
				expression.get(index),
				index,
				processedOperator,
				function,
				arguments));
	}

	if (arguments.size() == 1) {
		return arguments.get(0);
	}
	return Term.tuple(arguments);
}

private Term prepareArgument(
		Term argument,
		int index,
		Term processedOperator,
		Function function,
		LockableList resolvedArguments) {

	if (function instanceof LazyFunction) {
		return argument;
	}

	Term resolvedArgument = resolveArgumentReference(argument);
	resolvedArgument = substituteCurrentSelf(
			resolvedArgument,
			processedOperator,
			index);

	if (processedOperator.equals(Uri.TYPE) && index == 2) {
		Substitution self = createSelfSubstitution(resolvedArguments.get(0));
		resolvedArgument = resolvedArgument.substitute(self);
		selfStack.push(self);
	}

	return apply(resolvedArgument);
}

private Term resolveArgumentReference(Term argument) {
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

private Term invokeFunction(
		Function function,
		Term operator,
		Term arguments) {

	try {
		if (verbosity >= 1) {
			Logger.msg(
					"EVAL",
					"Calling: " + operator + "  with " + arguments);
		}
		return function.apply(arguments);
	} catch (Exception exception) {
		handleInvocationFailure(operator, arguments, exception);
	} catch (Error error) {
		handleInvocationFailure(operator, arguments, error);
	}

	return null;
}

private void handleInvocationFailure(
		Term operator,
		Term arguments,
		Throwable failure) {

	System.err.println(
			"Operator: " + Logger.prettyPrint(operator, 1));
	System.err.println(
			"Arguments: " + Logger.prettyPrint(arguments, 1));
	failure.printStackTrace();
	System.exit(0);
}

private void logFunctionEvaluation(Term arg) {
	if (verbosity < 2) {
		return;
	}

	Logger.msg("EVAL", "Function: " + abbreviate(arg));
	Logger.incDepth();
	Logger.msg("EVAL", "Argument", Logger.prettyPrint(arg, 0));
	Logger.msg("EVAL", "Recursive Eval");
	Logger.incDepth();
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

	Logger.msg("EVAL", "Function Reference: " + arg.toString());
	Logger.incDepth();
	Logger.incDepth();
}

private String abbreviate(Term term) {
	String text = term.toString();
	return text.substring(0, Math.min(30, text.length()));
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
		Logger.msg(
				"EVAL",
				result.toString() + " // " + tail);
	}
}