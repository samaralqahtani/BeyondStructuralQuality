public Term apply(Term arg) {
	if (!evaluatable(arg)) {
		return arg;
	}

	enterEvaluation(arg);

	Term result;
	String tail = "";

	if (isFunctionCall(arg)) {
		Term operator = resolveOperator(arg.get(0));
		tail = operator.toString();
		logFunctionCall(arg);
		result = evaluateFunctionCall(arg, operator);
	} else {
		result = evaluateTerm(arg);
	}

	logResult(result, tail);
	recursion_depth--;
	return result;
}

private void enterEvaluation(Term arg) {
	recursion_depth++;

	Integer count = call_counter.get(recursion_depth);
	call_counter.put(recursion_depth, count == null ? 1 : count + 1);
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

private Term evaluateFunctionCall(Term arg, Term operator) {
	Term processedOperator = apply(operator);
	Function function = fReg.getFunctionOrDefault(processedOperator, identity);
	InvocationArguments arguments =
			prepareArguments(arg, processedOperator, function);

	Term result = invoke(function, operator, arguments.term);
	if (arguments.popSelfStack) {
		selfStack.pop();
	}
	return result;
}

private InvocationArguments prepareArguments(
		Term arg,
		Term processedOperator,
		Function function) {

	LockableList resolved = new LockableList(
		LockableList.ListType.ArrayList,
		MapType.LinkedHashMap);

	if (!fReg.hasFunction(processedOperator)) {
		resolved.add(processedOperator);
	}

	boolean popSelfStack = false;
	for (int i = 1; i < arg.size(); i++) {
		if (function instanceof LazyFunction) {
			resolved.add(arg.get(i));
			continue;
		}

		Term argument = resolveArgumentReference(arg.get(i));
		argument = substituteCurrentSelf(argument, processedOperator, i);

		if (isTypeSelfArgument(processedOperator, i)) {
			Substitution self = createSelfSubstitution(resolved.get(0));
			argument = argument.substitute(self);
			selfStack.push(self);
			popSelfStack = true;
		}

		resolved.add(apply(argument));
	}

	return new InvocationArguments(toArgumentTerm(resolved), popSelfStack);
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

private Term toArgumentTerm(LockableList arguments) {
	return arguments.size() == 1
		? arguments.get(0)
		: Term.tuple(arguments);
}

private Term invoke(Function function, Term operator, Term arguments) {
	try {
		if (verbosity >= 1) {
			Logger.msg("EVAL", "Calling: " + operator + "  with " + arguments);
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

	System.err.println("Operator: " + Logger.prettyPrint(operator, 1));
	System.err.println("Arguments: " + Logger.prettyPrint(arguments, 1));
	failure.printStackTrace();
	System.exit(0);
}

private void logFunctionCall(Term arg) {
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

	Logger.msg("EVAL", "Function Reference: " + arg);
	Logger.incDepth();
	Logger.incDepth();
}

private String abbreviate(Term term) {
	String value = term.toString();
	return value.substring(0, Math.min(30, value.length()));
}

private void logResult(Term result, String tail) {
	if (verbosity <= 0) {
		return;
	}

	if (verbosity >= 2) {
		Logger.decDepth();
		Logger.msg(
			"EVAL",
			"Result " + result + " // " + tail,
			result.toString());
		Logger.decDepth();
	} else {
		Logger.decDepth();
		Logger.msg("EVAL", result + " // " + tail);
	}
}

private static final class InvocationArguments {
	private final Term term;
	private final boolean popSelfStack;

	private InvocationArguments(Term term, boolean popSelfStack) {
		this.term = term;
		this.popSelfStack = popSelfStack;
	}
}