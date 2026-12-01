public Term apply(Term arg) {
	if (!evaluatable(arg)) {
		return arg;
	}

	enterEvaluation(arg);

	Term result;
	String tail = "";

	try {
		if (isFunctionCall(arg)) {
			Term operator = resolveOperator(arg.get(0));
			tail = logFunctionEvaluation(arg, operator);
			result = evaluateFunction(arg, operator);
		} else {
			result = evaluateTerm(arg);
		}

		logEvaluationResult(result, tail);
		return result;
	} finally {
		recursion_depth--;
	}
}

private void enterEvaluation(Term arg) {
	recursion_depth++;

	call_counter.putIfAbsent(recursion_depth, 0);
	call_counter.put(
		recursion_depth,
		call_counter.get(recursion_depth) + 1
	);

	max_recursion_depth = Math.max(max_recursion_depth, recursion_depth);

	if (verbosity == 1) {
		Logger.msg("EVAL", arg.toString());
		Logger.incDepth();
	}
}

private boolean isFunctionCall(Term arg) {
	return arg instanceof TupleTerm && arg.size() > 0;
}

private Term evaluateTerm(Term arg) {
	if (arg instanceof ListTerm) {
		return evaluateList(arg);
	}
	if (arg instanceof SetTerm) {
		return evaluateSet(arg);
	}
	if (arg instanceof KeyValueTerm) {
		return evaluateKeyValue(arg);
	}
	if (arg instanceof ReferenceTerm) {
		return evaluateReference((ReferenceTerm) arg);
	}

	logRecursiveEvaluation("Function Reference", arg, false);
	return arg;
}

private Term evaluateList(Term arg) {
	logRecursiveEvaluation("List", arg, true);

	LockableList evaluated = new LockableList();
	for (Term element : arg.asList()) {
		evaluated.add(apply(element));
	}
	return Term.list(evaluated);
}

private Term evaluateSet(Term arg) {
	logRecursiveEvaluation("Set", arg, true);

	LockableSet evaluated = new LockableSet();
	for (Term element : arg.asSet()) {
		evaluated.add(apply(element));
	}
	return Term.set(evaluated);
}

private Term evaluateKeyValue(Term arg) {
	logRecursiveEvaluation("Key Value Term", arg, true);
	return Term.keyVal(apply(arg.getKey()), apply(arg.getValue()));
}

private Term evaluateReference(ReferenceTerm reference) {
	logRecursiveEvaluation("Reference", reference, true);

	Term resolved = db.resolveReference(reference);
	return follow_reference ? apply(resolved) : resolved;
}

private void logRecursiveEvaluation(String type, Term arg, boolean logArgument) {
	if (verbosity < 2) {
		return;
	}

	String value = arg.toString();
	String summary = logArgument
		? value.substring(0, Math.min(30, value.length()))
		: value;

	Logger.msg("EVAL", type + ": " + summary);
	Logger.incDepth();

	if (logArgument) {
		Logger.msg("EVAL", "Argument", value);
		Logger.msg("EVAL", "Recursive Eval");
	}

	Logger.incDepth();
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
		String summary = value.substring(0, Math.min(30, value.length()));

		Logger.msg("EVAL", "Function: " + summary);
		Logger.incDepth();
		Logger.msg("EVAL", "Argument", Logger.prettyPrint(arg, 0));
		Logger.msg("EVAL", "Recursive Eval");
		Logger.incDepth();
	}

	return operator.toString();
}

private Term evaluateFunction(Term expression, Term operator) {
	LockableList resolvedArguments = new LockableList(
		LockableList.ListType.ArrayList,
		MapType.LinkedHashMap
	);

	Term processedOperator = apply(operator);
	if (!fReg.hasFunction(processedOperator)) {
		resolvedArguments.add(processedOperator);
	}

	Function function = fReg.getFunctionOrDefault(processedOperator, identity);
	boolean popSelf = false;

	try {
		for (int i = 1; i < expression.size(); i++) {
			if (function instanceof LazyFunction) {
				resolvedArguments.add(expression.get(i));
				continue;
			}

			Term argument = resolveArgumentReference(expression.get(i));
			argument = substituteCurrentSelf(argument, processedOperator, i);

			if (processedOperator.equals(Uri.TYPE) && i == 2) {
				Substitution self = createSelfSubstitution(resolvedArguments.get(0));
				argument = argument.substitute(self);
				selfStack.push(self);
				popSelf = true;
			}

			resolvedArguments.add(apply(argument));
		}

		Term processedArguments = toProcessedArguments(resolvedArguments);
		return invokeFunction(function, operator, processedArguments);
	} finally {
		if (popSelf) {
			selfStack.pop();
		}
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
				"Calling: " + operator + "  with " + processedArguments
			);
		}
		return function.apply(processedArguments);
	} catch (Exception | Error failure) {
		System.err.println(
			"Operator: " + Logger.prettyPrint(operator, 1)
		);
		System.err.println(
			"Arguments: " + Logger.prettyPrint(processedArguments, 1)
		);
		failure.printStackTrace();
		System.exit(0);
		return null;
	}
}

private void logEvaluationResult(Term result, String tail) {
	if (verbosity <= 0) {
		return;
	}

	if (verbosity >= 2) {
		Logger.decDepth();
		Logger.msg(
			"EVAL",
			"Result " + result + " // " + tail,
			result.toString()
		);
		Logger.decDepth();
		return;
	}

	Logger.decDepth();
	Logger.msg("EVAL", result + " // " + tail);
}