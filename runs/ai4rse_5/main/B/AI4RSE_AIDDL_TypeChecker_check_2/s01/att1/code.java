private static final Term BASIC_TYPE = Term.sym("basic-type");
private static final Term SET_OF = Term.sym("org.aiddl.type.set-of");
private static final Term LIST_OF = Term.sym("org.aiddl.type.list-of");
private static final Term COLLECTION_OF = Term.sym("org.aiddl.type.collection-of");
private static final Term SIGNED_TUPLE = Term.sym("org.aiddl.type.tuple.signed");
private static final Term DICTIONARY = Term.sym("org.aiddl.type.dictionary");
private static final Term MATRIX = Term.sym("org.aiddl.type.matrix");
private static final Term ENUM = Term.sym("org.aiddl.type.enum");
private static final Term RANGE = Term.sym("org.aiddl.type.range");
private static final Term TYPED_KEY_VALUE = Term.sym("org.aiddl.type.typed-key-value");
private static final Term UNION = Term.sym("org.aiddl.type.union");
private static final Term INTERSECTION = Term.sym("org.aiddl.type.intersection");

private static final Term MIN = Term.sym("min");
private static final Term MAX = Term.sym("max");
private static final Term REPEAT = Term.sym("repeat");
private static final Term OPTIONAL = Term.sym("optional");
private static final Term CONSTRAINT = Term.sym("constraint");
private static final Term COLUMN_TYPES = Term.sym("col-types");
private static final Term ROW_TYPES = Term.sym("row-types");
private static final Term CELL_TYPE = Term.sym("cell-type");
private static final Term ROW_COUNT = Term.sym("m");
private static final Term COLUMN_COUNT = Term.sym("n");

private boolean check(Term type, Term value) {
	boolean result = checkTypeDefinition(type, value);

	if (result && type instanceof TupleTerm) {
		result = checkConstraint(type, value);
	}

	if (!result && eval.getVerbosity() >= 1) {
		Logger.msg("TypeCheck", value + " !! " + type);
	}

	return result;
}

private boolean checkTypeDefinition(Term type, Term value) {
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

	if (typeClass.equals(BASIC_TYPE)) {
		return checkBasicType(type, value);
	}
	if (typeClass.equals(SET_OF)) {
		return value instanceof SetTerm
				&& checkElements(type.get(1), value.asSet());
	}
	if (typeClass.equals(LIST_OF)) {
		return value instanceof ListTerm
				&& checkElements(type.get(1), value.asSet());
	}
	if (typeClass.equals(COLLECTION_OF)) {
		return value instanceof CollectionTerm
				&& checkElements(type.get(1), value.asSet());
	}
	if (typeClass.equals(SIGNED_TUPLE)) {
		return checkSignedTuple(type, value);
	}
	if (typeClass.equals(DICTIONARY)) {
		return checkDictionary(type, value);
	}
	if (typeClass.equals(MATRIX)) {
		return checkMatrix(type, value);
	}
	if (typeClass.equals(ENUM)) {
		return type.get(1).asCollection().contains(value);
	}
	if (typeClass.equals(RANGE)) {
		return checkRange(type, value);
	}
	if (typeClass.equals(TYPED_KEY_VALUE)) {
		return checkTypedKeyValue(type, value);
	}
	if (typeClass.equals(UNION)) {
		return checkUnion(type, value);
	}
	if (typeClass.equals(INTERSECTION)) {
		return checkIntersection(type, value);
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
			MIN, Term.integer(signature.size())).asNum();
	NumericalTerm max = type.getOrDefault(
			MAX, Term.integer(signature.size())).asNum();
	NumericalTerm repeat = type.getOrDefault(
			REPEAT, Term.integer(1)).asNum();
	NumericalTerm valueSize = Term.integer(value.size());

	if (!valueSize.greaterThanEq(min) || !valueSize.lessThanEq(max)) {
		return false;
	}

	return checkTupleElements(signature, repeat.getIntValue(), value);
}

private boolean checkTupleElements(Term signature, int repeatCount, Term value) {
	int repeatStartIndex = signature.size() - repeatCount;

	Logger.incDepth();
	try {
		for (int i = 0; i < value.size(); i++) {
			int signatureIndex = i;
			if (i >= signature.size()) {
				signatureIndex = repeatStartIndex
						+ (i - signature.size()) % repeatCount;
			}

			if (!check(signature.get(signatureIndex), value.get(i))) {
				return false;
			}
		}
		return true;
	} finally {
		Logger.decDepth();
	}
}

private boolean checkDictionary(Term type, Term value) {
	CollectionTerm requiredEntries = type.get(1).asCollection();
	CollectionTerm optionalEntries = type.getOrDefault(
			OPTIONAL, Term.set()).asCollection();

	Logger.incDepth();
	try {
		return checkRequiredEntries(requiredEntries, value)
				&& checkOptionalEntries(optionalEntries, value);
	} finally {
		Logger.decDepth();
	}
}

private boolean checkRequiredEntries(CollectionTerm entries, Term value) {
	for (Term entry : entries) {
		Term actualValue = value.get(entry.getKey());
		if (actualValue == null
				|| !check(entry.getValue(), actualValue)) {
			return false;
		}
	}
	return true;
}

private boolean checkOptionalEntries(CollectionTerm entries, Term value) {
	for (Term entry : entries) {
		Term actualValue = value.get(entry.getKey());
		if (actualValue != null
				&& !check(entry.getValue(), actualValue)) {
			return false;
		}
	}
	return true;
}

private boolean checkMatrix(Term type, Term value) {
	if (!(value instanceof TupleTerm) && !(value instanceof ListTerm)) {
		return false;
	}

	Term columnTypes = type.get(COLUMN_TYPES);
	Term rowTypes = type.get(ROW_TYPES);
	Term cellType = type.get(CELL_TYPE);

	int rows = type.getOrDefault(
			ROW_COUNT, Term.integer(value.size())).asInt().getIntValue();
	int columns = rows == 0
			? 0
			: type.getOrDefault(
					COLUMN_COUNT,
					Term.integer(value.get(0).size()))
				.asInt()
				.getIntValue();

	if (value.size() != rows) {
		return false;
	}

	for (int row = 0; row < rows; row++) {
		if (!checkMatrixRow(
				value, row, columns, rowTypes, columnTypes, cellType)) {
			return false;
		}
	}
	return true;
}

private boolean checkMatrixRow(
		Term matrix,
		int row,
		int columns,
		Term rowTypes,
		Term columnTypes,
		Term cellType) {

	Term matrixRow = matrix.get(row);
	if (matrixRow.size() != columns) {
		return false;
	}

	for (int column = 0; column < columns; column++) {
		Term cell = matrixRow.get(column);
		if (!checkMatrixCell(
				cell, row, column, rowTypes, columnTypes, cellType)) {
			return false;
		}
	}
	return true;
}

private boolean checkMatrixCell(
		Term cell,
		int row,
		int column,
		Term rowTypes,
		Term columnTypes,
		Term cellType) {

	return (cellType == null || check(cellType, cell))
			&& (rowTypes == null || check(rowTypes.get(row), cell))
			&& (columnTypes == null || check(columnTypes.get(column), cell));
}

private boolean checkRange(Term type, Term value) {
	if (!(value instanceof NumericalTerm)) {
		return false;
	}

	NumericalTerm min = type.getOrDefault(MIN, Term.infNeg()).asNum();
	NumericalTerm max = type.getOrDefault(MAX, Term.infPos()).asNum();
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
	Term constraint = type.get(CONSTRAINT);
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
			Logger.msg(
					"TypeCheck",
					value + " does not satisfy " + constraint);
		} finally {
			Logger.decDepth();
		}
	}

	return result;
}