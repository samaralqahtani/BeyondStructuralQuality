public Term apply(Term arg) {
	if (!evaluatable(arg)) {
		return arg;
	}

	enterEvaluation(arg);

	String tail = "";
	Term result;

	if (isFunctionCall(arg)) {
		Term operator = resolveOperator(arg.get(0));
		tail = logFunctionCall(arg, operator);
		result = evaluateFunctionCall(arg, operator);
	} else {
		result = evaluateTerm(arg);
	}

	logResult(result, tail);
	recursion_depth--;
	return result;
}

private boolean isFunctionCall(Term arg) {
	return arg instanceof TupleTerm && arg.size() > 0;
}

private void enterEvaluation(Term arg) {
	recursion_depth++;

	Integer current = call_counter.get(recursion_depth);
	call_counter.put(recursion_depth, current == null ? 1 : current + 1);
	max_recursion_depth = Math.max(max_recursion_depth, recursion_depth);

	if (verbosity == 1) {
		Logger.msg("EVAL", arg.toString());
		Logger.incDepth();
	}
}

private Term evaluateTerm(Term arg) {
	if (arg instanceof ListTerm) {
		logRecursiveEvaluation("List", arg);

		LockableList values = new LockableList();
		for (Term element : arg.asList()) {
			values.add(apply(element));
		}
		return Term.list(values);
	}

	if (arg instanceof SetTerm) {
		logRecursiveEvaluation("Set", arg);

		LockableSet values = new LockableSet();
		for (Term element : arg.asSet()) {
			values.add(apply(element));
		}
		return Term.set(values);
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

private void logAtomicTerm(Term arg) {
	if (verbosity >= 2) {
		Logger.msg("EVAL", "Function Reference: " + arg);
		Logger.incDepth();
		Logger.incDepth();
	}
}

private String abbreviate(String value) {
	return value.substring(0, Math.min(30, value.length()));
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

private String logFunctionCall(Term arg, Term operator) {
	if (verbosity <= 0) {
		return "";
	}

	if (verbosity >= 2) {
		Logger.msg("EVAL", "Function: " + abbreviate(arg.toString()));
		Logger.incDepth();
		Logger.msg("EVAL", "Argument", Logger.prettyPrint(arg, 0));
		Logger.msg("EVAL", "Recursive Eval");
		Logger.incDepth();
	}

	return operator.toString();
}

private Term evaluateFunctionCall(Term expression, Term operator) {
	Term processedOperator = apply(operator);
	Function function = fReg.getFunctionOrDefault(processedOperator, identity);
	LockableList arguments =
			new LockableList(LockableList.ListType.ArrayList, MapType.LinkedHashMap);

	if (!fReg.hasFunction(processedOperator)) {
		arguments.add(processedOperator);
	}

	boolean popSelf = resolveArguments(
			expression, processedOperator, function, arguments);

	Term processedArguments = toArgumentTerm(arguments);
	Term result = invokeFunction(operator, function, processedArguments);

	if (popSelf) {
		selfStack.pop();
	}

	return result;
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

		if (isTypeConstraint(processedOperator, i)) {
			Substitution self = createSelfSubstitution(resolvedArguments.get(0));
			argument = argument.substitute(self);
			selfStack.push(self);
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
		Term argument, Term processedOperator, int argumentIndex) {

	if (selfStack.isEmpty()) {
		return argument;
	}

	if (!processedOperator.equals(Uri.TYPE) || argumentIndex == 1) {
		return argument.substitute(selfStack.peek());
	}

	return argument;
}

private boolean isTypeConstraint(Term processedOperator, int argumentIndex) {
	return processedOperator.equals(Uri.TYPE) && argumentIndex == 2;
}

private Substitution createSelfSubstitution(Term self) {
	Substitution substitution = new Substitution();
	substitution.add(SELF, self);
	substitution.add(SELF_ALT, self);
	return substitution;
}

private Term toArgumentTerm(LockableList arguments) {
	return arguments.size() == 1
			? arguments.get(0)
			: Term.tuple(arguments);
}

private Term invokeFunction(Term operator, Function function, Term arguments) {
	try {
		if (verbosity >= 1) {
			Logger.msg("EVAL", "Calling: " + operator + "  with " + arguments);
		}
		return function.apply(arguments);
	} catch (Throwable error) {
		System.err.println("Operator: " + Logger.prettyPrint(operator, 1));
		System.err.println("Arguments: " + Logger.prettyPrint(arguments, 1));
		error.printStackTrace();
		System.exit(0);
		return null;
	}
}

private void logResult(Term result, String tail) {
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