public Term apply(Term arg) {
	if (!evaluatable(arg)) {
		return arg;
	}

	beginEvaluation(arg);

	EvaluationResult evaluation = isFunctionCall(arg)
			? evaluateFunctionCall(arg)
			: evaluateTerm(arg);

	logResult(evaluation.result, evaluation.tail);
	recursion_depth--;

	return evaluation.result;
}

private boolean isFunctionCall(Term arg) {
	return arg instanceof TupleTerm && arg.size() > 0;
}

private void beginEvaluation(Term arg) {
	recursion_depth++;

	call_counter.putIfAbsent(recursion_depth, 0);
	call_counter.put(recursion_depth, call_counter.get(recursion_depth) + 1);
	max_recursion_depth = Math.max(max_recursion_depth, recursion_depth);

	if (verbosity == 1) {
		Logger.msg("EVAL", arg.toString());
		Logger.incDepth();
	}
}

private EvaluationResult evaluateTerm(Term arg) {
	if (arg instanceof ListTerm) {
		return new EvaluationResult(evaluateList(arg), "");
	}
	if (arg instanceof SetTerm) {
		return new EvaluationResult(evaluateSet(arg), "");
	}
	if (arg instanceof KeyValueTerm) {
		return new EvaluationResult(evaluateKeyValue(arg), "");
	}
	if (arg instanceof ReferenceTerm) {
		return new EvaluationResult(evaluateReference((ReferenceTerm) arg), "");
	}

	logFunctionReference(arg);
	return new EvaluationResult(arg, "");
}

private Term evaluateList(Term arg) {
	logRecursiveEvaluation("List", arg);

	LockableList evaluated = new LockableList();
	for (Term element : arg.asList()) {
		evaluated.add(apply(element));
	}
	return Term.list(evaluated);
}

private Term evaluateSet(Term arg) {
	logRecursiveEvaluation("Set", arg);

	LockableSet evaluated = new LockableSet();
	for (Term element : arg.asSet()) {
		evaluated.add(apply(element));
	}
	return Term.set(evaluated);
}

private Term evaluateKeyValue(Term arg) {
	logRecursiveEvaluation("Key Value Term", arg);
	return Term.keyVal(apply(arg.getKey()), apply(arg.getValue()));
}

private Term evaluateReference(ReferenceTerm reference) {
	logRecursiveEvaluation("Reference", reference);

	Term resolved = db.resolveReference(reference);
	return follow_reference ? apply(resolved) : resolved;
}

private void logRecursiveEvaluation(String type, Term arg) {
	if (verbosity < 2) {
		return;
	}

	String value = arg.toString();
	Logger.msg("EVAL", type + ": " + abbreviate(value));
	Logger.incDepth();
	Logger.msg("EVAL", "Argument", value);
	Logger.msg("EVAL", "Recursive Eval");
	Logger.incDepth();
}

private void logFunctionReference(Term arg) {
	if (verbosity < 2) {
		return;
	}

	Logger.msg("EVAL", "Function Reference: " + arg);
	Logger.incDepth();
	Logger.incDepth();
}

private String abbreviate(String value) {
	return value.substring(0, Math.min(30, value.length()));
}

private EvaluationResult evaluateFunctionCall(Term arg) {
	Term operator = resolveOperator(arg.get(0));
	String tail = logFunctionEvaluation(arg, operator);

	Term processedOperator = apply(operator);
	Function function = fReg.getFunctionOrDefault(processedOperator, identity);
	LockableList resolvedArguments = createArgumentList(processedOperator);

	boolean popSelf = resolveArguments(
			arg,
			processedOperator,
			function,
			resolvedArguments);

	Term processedArguments = toProcessedArguments(resolvedArguments);
	Term result = invokeFunction(function, operator, processedArguments);

	if (popSelf) {
		selfStack.pop();
	}

	return new EvaluationResult(result, tail);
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

private String logFunctionEvaluation(Term arg, Term operator) {
	if (verbosity <= 0) {
		return "";
	}

	if (verbosity >= 2) {
		String value = arg.toString();
		Logger.msg("EVAL", "Function: " + abbreviate(value));
		Logger.incDepth();
		Logger.msg("EVAL", "Argument", Logger.prettyPrint(arg, 0));
		Logger.msg("EVAL", "Recursive Eval");
		Logger.incDepth();
	}

	return operator.toString();
}

private LockableList createArgumentList(Term processedOperator) {
	LockableList arguments = new LockableList(
			LockableList.ListType.ArrayList,
			MapType.LinkedHashMap);

	if (!fReg.hasFunction(processedOperator)) {
		arguments.add(processedOperator);
	}

	return arguments;
}

private boolean resolveArguments(
		Term expression,
		Term processedOperator,
		Function function,
		LockableList resolvedArguments) {

	if (function instanceof LazyFunction) {
		addLazyArguments(expression, resolvedArguments);
		return false;
	}

	boolean popSelf = false;
	for (int i = 1; i < expression.size(); i++) {
		Term argument = resolveArgumentReference(expression.get(i));
		argument = substituteCurrentSelf(argument, processedOperator, i);

		if (isTypeBody(processedOperator, i)) {
			Substitution substitution = createSelfSubstitution(
					resolvedArguments.get(0));
			argument = argument.substitute(substitution);
			selfStack.push(substitution);
			popSelf = true;
		}

		resolvedArguments.add(apply(argument));
	}

	return popSelf;
}

private void addLazyArguments(Term expression, LockableList arguments) {
	for (int i = 1; i < expression.size(); i++) {
		arguments.add(expression.get(i));
	}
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

private boolean isTypeBody(Term processedOperator, int argumentIndex) {
	return processedOperator.equals(Uri.TYPE) && argumentIndex == 2;
}

private Substitution createSelfSubstitution(Term self) {
	Substitution substitution = new Substitution();
	substitution.add(SELF, self);
	substitution.add(SELF_ALT, self);
	return substitution;
}

private Term toProcessedArguments(LockableList arguments) {
	return arguments.size() == 1
			? arguments.get(0)
			: Term.tuple(arguments);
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
	} catch (Exception | Error error) {
		System.err.println(
				"Operator: " + Logger.prettyPrint(operator, 1));
		System.err.println(
				"Arguments: " + Logger.prettyPrint(processedArguments, 1));
		error.printStackTrace();
		System.exit(0);
		return null;
	}
}

private void logResult(Term result, String tail) {
	if (verbosity <= 0) {
		return;
	}

	Logger.decDepth();

	if (verbosity >= 2) {
		Logger.msg(
				"EVAL",
				"Result " + result + " // " + tail,
				result.toString());
		Logger.decDepth();
	} else {
		Logger.msg("EVAL", result + " // " + tail);
	}
}

private static final class EvaluationResult {
	private final Term result;
	private final String tail;

	private EvaluationResult(Term result, String tail) {
		this.result = result;
		this.tail = tail;
	}
}