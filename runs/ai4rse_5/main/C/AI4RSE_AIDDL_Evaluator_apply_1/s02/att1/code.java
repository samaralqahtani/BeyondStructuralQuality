public Term apply(Term arg) {
	if (!this.evaluatable(arg)) {
		return arg;
	}

	beginEvaluation(arg);

	Term result;
	String tail = "";

	if (!(arg instanceof TupleTerm) || arg.size() == 0) {
		result = evaluateNonFunctionTerm(arg);
	} else {
		Term operator = resolveOperator(arg.get(0));
		tail = logFunctionEvaluation(arg, operator);
		result = evaluateFunction(arg, operator);
	}

	endEvaluation(result, tail);
	return result;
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

private void endEvaluation(Term result, String tail) {
	if (verbosity > 0) {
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

	recursion_depth--;
}

private Term evaluateNonFunctionTerm(Term arg) {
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

	logNonFunctionTerm("Function Reference", arg, false);
	return arg;
}

private Term evaluateList(Term arg) {
	logNonFunctionTerm("List", arg, true);

	LockableList evaluatedTerms = new LockableList();
	for (Term term : arg.asList()) {
		evaluatedTerms.add(this.apply(term));
	}
	return Term.list(evaluatedTerms);
}

private Term evaluateSet(Term arg) {
	logNonFunctionTerm("Set", arg, true);

	LockableSet evaluatedTerms = new LockableSet();
	for (Term term : arg.asSet()) {
		evaluatedTerms.add(this.apply(term));
	}
	return Term.set(evaluatedTerms);
}

private Term evaluateKeyValue(Term arg) {
	logNonFunctionTerm("Key Value Term", arg, true);
	return Term.keyVal(
			this.apply(arg.getKey()),
			this.apply(arg.getValue()));
}

private Term evaluateReference(ReferenceTerm reference) {
	logNonFunctionTerm("Reference", reference, true);

	Term resolvedReference = db.resolveReference(reference);
	return follow_reference ? this.apply(resolvedReference) : resolvedReference;
}

private void logNonFunctionTerm(String type, Term arg, boolean logArgument) {
	if (verbosity < 2) {
		return;
	}

	String value = arg.toString();
	Logger.msg("EVAL", type + ": " + abbreviate(value));
	Logger.incDepth();

	if (logArgument) {
		Logger.msg("EVAL", "Argument", value);
		Logger.msg("EVAL", "Recursive Eval");
	}

	Logger.incDepth();
}

private String logFunctionEvaluation(Term arg, Term operator) {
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

private Term evaluateFunction(Term expression, Term operator) {
	LockableList resolvedArguments = new LockableList(
			LockableList.ListType.ArrayList,
			MapType.LinkedHashMap);

	Term processedOperator = this.apply(operator);
	Function function = fReg.getFunctionOrDefault(processedOperator, identity);

	if (!fReg.hasFunction(processedOperator)) {
		resolvedArguments.add(processedOperator);
	}

	boolean popSelf = resolveArguments(
			expression,
			processedOperator,
			function,
			resolvedArguments);

	Term processedArguments = createProcessedArguments(resolvedArguments);
	Term result = invokeFunction(
			operator,
			function,
			processedArguments);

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
		for (int i = 1; i < expression.size(); i++) {
			resolvedArguments.add(expression.get(i));
		}
		return false;
	}

	boolean popSelf = false;
	for (int i = 1; i < expression.size(); i++) {
		Term argument = resolveArgumentReference(expression.get(i));
		argument = substituteCurrentSelf(argument, processedOperator, i);

		if (isTypeSelfArgument(processedOperator, i)) {
			Substitution selfSubstitution = createSelfSubstitution(
					resolvedArguments.get(0));
			argument = argument.substitute(selfSubstitution);
			selfStack.push(selfSubstitution);
			popSelf = true;
		}

		resolvedArguments.add(this.apply(argument));
	}

	return popSelf;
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

private boolean isTypeSelfArgument(Term processedOperator, int argumentIndex) {
	return processedOperator.equals(Uri.TYPE) && argumentIndex == 2;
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
		Term operator,
		Function function,
		Term processedArguments) {

	Term result = null;
	try {
		if (verbosity >= 1) {
			Logger.msg(
					"EVAL",
					"Calling: " + operator + "  with " + processedArguments);
		}
		result = function.apply(processedArguments);
	} catch (Exception exception) {
		handleEvaluationFailure(operator, processedArguments, exception);
	} catch (Error error) {
		handleEvaluationFailure(operator, processedArguments, error);
	}
	return result;
}

private void handleEvaluationFailure(
		Term operator,
		Term processedArguments,
		Throwable failure) {

	System.err.println("Operator: " + Logger.prettyPrint(operator, 1));
	System.err.println(
			"Arguments: " + Logger.prettyPrint(processedArguments, 1));
	failure.printStackTrace();
	System.exit(0);
}