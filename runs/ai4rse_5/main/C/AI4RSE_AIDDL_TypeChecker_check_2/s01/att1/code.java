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
		return type.asFunRef().getFunctionOrPanic().apply(value).getBooleanValue();
	}

	throw new IllegalArgumentException(
			"#type definition must be tuple, symbolic, or function reference. Found "
					+ type.getClass().getSimpleName() + ": " + type);
}

private boolean checkTupleType(Term type, Term value) {
	Term typeClass = type.get(0);

	if (isTypeClass(typeClass, "basic-type")) {
		return checkBasicType(type, value);
	}
	if (isTypeClass(typeClass, "org.aiddl.type.set-of")) {
		return value instanceof SetTerm
				&& checkCollectionElements(type.get(1), value);
	}
	if (isTypeClass(typeClass, "org.aiddl.type.list-of")) {
		return value instanceof ListTerm
				&& checkCollectionElements(type.get(1), value);
	}
	if (isTypeClass(typeClass, "org.aiddl.type.collection-of")) {
		return value instanceof CollectionTerm
				&& checkCollectionElements(type.get(1), value);
	}
	if (isTypeClass(typeClass, "org.aiddl.type.tuple.signed")) {
		return checkSignedTuple(type, value);
	}
	if (isTypeClass(typeClass, "org.aiddl.type.dictionary")) {
		return checkDictionary(type, value);
	}
	if (isTypeClass(typeClass, "org.aiddl.type.matrix")) {
		return checkMatrix(type, value);
	}
	if (isTypeClass(typeClass, "org.aiddl.type.enum")) {
		return type.get(1).asCollection().contains(value);
	}
	if (isTypeClass(typeClass, "org.aiddl.type.range")) {
		return checkRange(type, value);
	}
	if (isTypeClass(typeClass, "org.aiddl.type.typed-key-value")) {
		return checkTypedKeyValue(type, value);
	}
	if (isTypeClass(typeClass, "org.aiddl.type.union")) {
		return checkUnion(type, value);
	}
	if (isTypeClass(typeClass, "org.aiddl.type.intersection")) {
		return checkIntersection(type, value);
	}

	throw new IllegalArgumentException("#type expression not supported: " + type);
}

private boolean isTypeClass(Term typeClass, String name) {
	return typeClass.equals(Term.sym(name));
}

private boolean checkBasicType(Term type, Term value) {
	Term expression = Term.tuple(Term.tuple(type.get(1), value));
	return eval.apply(expression).getBooleanValue();
}

private boolean checkCollectionElements(Term elementType, Term value) {
	Logger.incDepth();
	try {
		for (Term element : value.asSet()) {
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
	boolean result;

	Logger.incDepth();
	try {
		result = checkRequiredEntries(type.get(1).asCollection(), value);

		CollectionTerm optionalEntries = type.getOrDefault(
				Term.sym("optional"), Term.set()).asCollection();

		if (!checkOptionalEntries(optionalEntries, value)) {
			result = false;
		}
	} finally {
		Logger.decDepth();
	}

	return result;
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

	Term columnTypes = type.get(Term.sym("col-types"));
	Term rowTypes = type.get(Term.sym("row-types"));
	Term cellType = type.get(Term.sym("cell-type"));

	for (int row = 0; row < rowCount; row++) {
		if (!checkMatrixRow(
				value.get(row),
				row,
				columnCount,
				cellType,
				rowTypes,
				columnTypes)) {
			return false;
		}
	}
	return true;
}

private boolean checkMatrixRow(
		Term rowValue,
		int rowIndex,
		int columnCount,
		Term cellType,
		Term rowTypes,
		Term columnTypes) {
	if (rowValue.size() != columnCount) {
		return false;
	}

	for (int column = 0; column < columnCount; column++) {
		Term cell = rowValue.get(column);

		boolean cellOkay = cellType == null || check(cellType, cell);
		boolean rowOkay = rowTypes == null
				|| check(rowTypes.get(rowIndex), cell);
		boolean columnOkay = columnTypes == null
				|| check(columnTypes.get(column), cell);

		if (!(cellOkay && rowOkay && columnOkay)) {
			return false;
		}
	}
	return true;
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

private boolean checkUnion(Term type, Term value) {
	for (Term choice : type.get(1).asCollection()) {
		if (check(choice, value)) {
			return true;
		}
	}
	return false;
}

private boolean checkIntersection(Term type, Term value) {
	for (Term choice : type.get(1).asCollection()) {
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