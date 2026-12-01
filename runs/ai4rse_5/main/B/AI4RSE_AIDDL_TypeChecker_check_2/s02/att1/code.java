private boolean check(Term type, Term value) {
	boolean result = checkType(type, value);

	if (result && type instanceof TupleTerm) {
		result = checkConstraint(type, value);
	}

	if (!result && eval.getVerbosity() >= 1) {
		Logger.msg("TypeCheck", value + " !! " + type);
	}

	return result;
}

private boolean checkType(Term type, Term value) {
	if (type instanceof TupleTerm) {
		return checkTupleType(type, value);
	}
	if (type instanceof SymbolicTerm) {
		return eval.apply(Term.tuple(type, value)).getBooleanValue();
	}
	if (type instanceof FunctionReferenceTerm) {
		return type.asFunRef().getFunctionOrPanic()
				.apply(value)
				.getBooleanValue();
	}

	throw new IllegalArgumentException(
			"#type definition must be tuple, symbolic, or function reference. Found "
			+ type.getClass().getSimpleName() + ": " + type);
}

private boolean checkTupleType(Term type, Term value) {
	Term typeClass = type.get(0);

	if (typeClass.equals(Term.sym("basic-type"))) {
		return checkBasicType(type, value);
	}
	if (typeClass.equals(Term.sym("org.aiddl.type.set-of"))) {
		return value instanceof SetTerm && checkElements(type.get(1), value.asSet());
	}
	if (typeClass.equals(Term.sym("org.aiddl.type.list-of"))) {
		return value instanceof ListTerm && checkElements(type.get(1), value.asSet());
	}
	if (typeClass.equals(Term.sym("org.aiddl.type.collection-of"))) {
		return value instanceof CollectionTerm && checkElements(type.get(1), value.asSet());
	}
	if (typeClass.equals(Term.sym("org.aiddl.type.tuple.signed"))) {
		return checkSignedTuple(type, value);
	}
	if (typeClass.equals(Term.sym("org.aiddl.type.dictionary"))) {
		return checkDictionary(type, value);
	}
	if (typeClass.equals(Term.sym("org.aiddl.type.matrix"))) {
		return checkMatrix(type, value);
	}
	if (typeClass.equals(Term.sym("org.aiddl.type.enum"))) {
		return type.get(1).asCollection().contains(value);
	}
	if (typeClass.equals(Term.sym("org.aiddl.type.range"))) {
		return checkRange(type, value);
	}
	if (typeClass.equals(Term.sym("org.aiddl.type.typed-key-value"))) {
		return checkTypedKeyValue(type, value);
	}
	if (typeClass.equals(Term.sym("org.aiddl.type.union"))) {
		return checkUnion(type.get(1).asCollection(), value);
	}
	if (typeClass.equals(Term.sym("org.aiddl.type.intersection"))) {
		return checkIntersection(type.get(1).asCollection(), value);
	}

	throw new IllegalArgumentException("#type expression not supported: " + type);
}

private boolean checkBasicType(Term type, Term value) {
	Term expression = Term.tuple(Term.tuple(type.get(1), value));
	return eval.apply(expression).getBooleanValue();
}

private boolean checkElements(Term elementType, CollectionTerm elements) {
	Logger.incDepth();
	try {
		for (Term element : elements) {
			if (!check(elementType, element)) {
				return false;
			}
		}
		return true;
	} finally {
		Logger.decDepth();
	}
}

private boolean checkSignedTuple(Term type, Term value) {
	if (!(value instanceof TupleTerm)) {
		return false;
	}

	Term signature = type.get(1);
	NumericalTerm min = type.getOrDefault(
			Term.sym("min"), Term.integer(signature.size())).asNum();
	NumericalTerm max = type.getOrDefault(
			Term.sym("max"), Term.integer(signature.size())).asNum();
	NumericalTerm repeat = type.getOrDefault(
			Term.sym("repeat"), Term.integer(1)).asNum();
	NumericalTerm valueSize = Term.integer(value.size());

	if (!valueSize.greaterThanEq(min) || !valueSize.lessThanEq(max)) {
		return false;
	}

	int repeatCount = repeat.getIntValue();
	int repeatStartIndex = signature.size() - repeatCount;

	Logger.incDepth();
	try {
		for (int i = 0; i < value.size(); i++) {
			int signatureIndex = getSignatureIndex(
					i, signature.size(), repeatStartIndex, repeatCount);

			if (!check(signature.get(signatureIndex), value.get(i))) {
				return false;
			}
		}
		return true;
	} finally {
		Logger.decDepth();
	}
}

private int getSignatureIndex(
		int valueIndex,
		int signatureSize,
		int repeatStartIndex,
		int repeatCount) {
	if (valueIndex < signatureSize) {
		return valueIndex;
	}
	return repeatStartIndex + (valueIndex - signatureSize) % repeatCount;
}

private boolean checkDictionary(Term type, Term value) {
	CollectionTerm required = type.get(1).asCollection();
	CollectionTerm optional = type.getOrDefault(
			Term.sym("optional"), Term.set()).asCollection();

	Logger.incDepth();
	try {
		boolean result = checkRequiredEntries(required, value);
		return checkOptionalEntries(optional, value) && result;
	} finally {
		Logger.decDepth();
	}
}

private boolean checkRequiredEntries(CollectionTerm entries, Term value) {
	for (Term entry : entries) {
		Term actualValue = value.get(entry.getKey());
		if (actualValue == null || !check(entry.getValue(), actualValue)) {
			return false;
		}
	}
	return true;
}

private boolean checkOptionalEntries(CollectionTerm entries, Term value) {
	for (Term entry : entries) {
		Term actualValue = value.get(entry.getKey());
		if (actualValue != null && !check(entry.getValue(), actualValue)) {
			return false;
		}
	}
	return true;
}

private boolean checkMatrix(Term type, Term value) {
	if (!(value instanceof TupleTerm) && !(value instanceof ListTerm)) {
		return false;
	}

	Term columnTypes = type.get(Term.sym("col-types"));
	Term rowTypes = type.get(Term.sym("row-types"));
	Term cellType = type.get(Term.sym("cell-type"));

	int rowCount = type.getOrDefault(
			Term.sym("m"), Term.integer(value.size())).asInt().getIntValue();
	int columnCount = rowCount == 0
			? 0
			: type.getOrDefault(
					Term.sym("n"),
					Term.integer(value.get(0).size())).asInt().getIntValue();

	if (value.size() != rowCount) {
		return false;
	}

	for (int row = 0; row < rowCount; row++) {
		if (!checkMatrixRow(
				value, row, columnCount, rowTypes, columnTypes, cellType)) {
			return false;
		}
	}
	return true;
}

private boolean checkMatrixRow(
		Term matrix,
		int row,
		int columnCount,
		Term rowTypes,
		Term columnTypes,
		Term cellType) {
	Term rowValue = matrix.get(row);
	if (rowValue.size() != columnCount) {
		return false;
	}

	for (int column = 0; column < columnCount; column++) {
		if (!checkMatrixCell(
				rowValue.get(column),
				row,
				column,
				rowTypes,
				columnTypes,
				cellType)) {
			return false;
		}
	}
	return true;
}

private boolean checkMatrixCell(
		Term value,
		int row,
		int column,
		Term rowTypes,
		Term columnTypes,
		Term cellType) {
	return checkIfPresent(cellType, value)
			&& checkIfPresent(rowTypes == null ? null : rowTypes.get(row), value)
			&& checkIfPresent(columnTypes == null ? null : columnTypes.get(column), value);
}

private boolean checkIfPresent(Term type, Term value) {
	return type == null || check(type, value);
}

private boolean checkRange(Term type, Term value) {
	if (!(value instanceof NumericalTerm)) {
		return false;
	}

	NumericalTerm min = type.getOrDefault(
			Term.sym("min"), Term.infNeg()).asNum();
	NumericalTerm max = type.getOrDefault(
			Term.sym("max"), Term.infPos()).asNum();
	NumericalTerm number = value.asNum();

	return number.greaterThanEq(min) && number.lessThanEq(max);
}

private boolean checkTypedKeyValue(Term type, Term value) {
	if (!(value instanceof KeyValueTerm)) {
		return false;
	}

	Term keyValueType = type.get(1);
	return check(keyValueType.getKey(), value.getKey())
			&& check(keyValueType.getValue(), value.getValue());
}

private boolean checkUnion(CollectionTerm choices, Term value) {
	for (Term choice : choices) {
		if (check(choice, value)) {
			return true;
		}
	}
	return false;
}

private boolean checkIntersection(CollectionTerm choices, Term value) {
	for (Term choice : choices) {
		if (!check(choice, value)) {
			return false;
		}
	}
	return true;
}

private boolean checkConstraint(Term type, Term value) {
	Term constraint = type.get(Term.sym("constraint"));
	if (!(constraint instanceof FunctionReferenceTerm)) {
		return true;
	}

	boolean result = constraint.asFunRef()
			.getFunction()
			.apply(value)
			.getBooleanValue();

	if (!result && eval.getVerbosity() >= 1) {
		Logger.incDepth();
		try {
			Logger.msg("TypeCheck", value + " does not satisfy " + constraint);
		} finally {
			Logger.decDepth();
		}
	}

	return result;
}