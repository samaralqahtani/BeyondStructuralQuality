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
private static final Term COL_TYPES = Term.sym("col-types");
private static final Term ROW_TYPES = Term.sym("row-types");
private static final Term CELL_TYPE = Term.sym("cell-type");
private static final Term ROW_COUNT = Term.sym("m");
private static final Term COLUMN_COUNT = Term.sym("n");

private boolean check(Term type, Term value) {
	boolean valid = checkType(type, value);

	if (valid && type instanceof TupleTerm) {
		valid = checkConstraint(type, value);
	}

	if (!valid && eval.getVerbosity() >= 1) {
		Logger.msg("TypeCheck", value + " !! " + type);
	}

	return valid;
}

private boolean checkType(Term type, Term value) {
	if (type instanceof TupleTerm) {
		return checkTupleType(type, value);
	}
	if (type instanceof SymbolicTerm) {
		return eval.apply(Term.tuple(type, value)).getBooleanValue();
	}
	if (type instanceof FunctionReferenceTerm) {
		return type.asFunRef()
				.getFunctionOrPanic()
				.apply(value)
				.getBooleanValue();
	}

	throw new IllegalArgumentException(
			"#type definition must be tuple, symbolic, or function reference. Found "
					+ type.getClass().getSimpleName() + ": " + type);
}

private boolean checkTupleType(Term type, Term value) {
	Term typeClass = type.get(0);

	if (BASIC_TYPE.equals(typeClass)) {
		return checkBasicType(type, value);
	}
	if (SET_OF.equals(typeClass)) {
		return checkSet(type, value);
	}
	if (LIST_OF.equals(typeClass)) {
		return checkList(type, value);
	}
	if (COLLECTION_OF.equals(typeClass)) {
		return checkCollection(type, value);
	}
	if (SIGNED_TUPLE.equals(typeClass)) {
		return checkSignedTuple(type, value);
	}
	if (DICTIONARY.equals(typeClass)) {
		return checkDictionary(type, value);
	}
	if (MATRIX.equals(typeClass)) {
		return checkMatrix(type, value);
	}
	if (ENUM.equals(typeClass)) {
		return type.get(1).asCollection().contains(value);
	}
	if (RANGE.equals(typeClass)) {
		return checkRange(type, value);
	}
	if (TYPED_KEY_VALUE.equals(typeClass)) {
		return checkTypedKeyValue(type, value);
	}
	if (UNION.equals(typeClass)) {
		return checkUnion(type, value);
	}
	if (INTERSECTION.equals(typeClass)) {
		return checkIntersection(type, value);
	}

	throw new IllegalArgumentException("#type expression not supported: " + type);
}

private boolean checkBasicType(Term type, Term value) {
	Term expression = Term.tuple(Term.tuple(type.get(1), value));
	return eval.apply(expression).getBooleanValue();
}

private boolean checkSet(Term type, Term value) {
	return value instanceof SetTerm
			&& checkElements(type.get(1), value.asSet());
}

private boolean checkList(Term type, Term value) {
	return value instanceof ListTerm
			&& checkElements(type.get(1), value.asSet());
}

private boolean checkCollection(Term type, Term value) {
	return value instanceof CollectionTerm
			&& checkElements(type.get(1), value.asSet());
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
	int repeat = type.getOrDefault(REPEAT, Term.integer(1))
			.asNum()
			.getIntValue();

	NumericalTerm tupleSize = Term.integer(value.size());
	if (!tupleSize.greaterThanEq(min) || !tupleSize.lessThanEq(max)) {
		return false;
	}

	int repeatStartIndex = signature.size() - repeat;

	Logger.incDepth();
	try {
		for (int i = 0; i < value.size(); i++) {
			int signatureIndex = getSignatureIndex(
					i, signature.size(), repeatStartIndex, repeat);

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
		int tupleIndex,
		int signatureSize,
		int repeatStartIndex,
		int repeat) {
	if (tupleIndex < signatureSize) {
		return tupleIndex;
	}
	return repeatStartIndex + (tupleIndex - signatureSize) % repeat;
}

private boolean checkDictionary(Term type, Term value) {
	Logger.incDepth();
	try {
		boolean requiredValid = checkDictionaryEntries(
				type.get(1).asCollection(), value, true);
		boolean optionalValid = checkDictionaryEntries(
				type.getOrDefault(OPTIONAL, Term.set()).asCollection(),
				value,
				false);

		return requiredValid && optionalValid;
	} finally {
		Logger.decDepth();
	}
}

private boolean checkDictionaryEntries(
		CollectionTerm entries,
		Term value,
		boolean required) {
	for (Term entry : entries) {
		Term actualValue = value.get(entry.getKey());

		if (actualValue == null) {
			if (required) {
				return false;
			}
			continue;
		}

		if (!check(entry.getValue(), actualValue)) {
			return false;
		}
	}
	return true;
}

private boolean checkMatrix(Term type, Term value) {
	if (!(value instanceof TupleTerm) && !(value instanceof ListTerm)) {
		return false;
	}

	int rows = type.getOrDefault(
			ROW_COUNT, Term.integer(value.size()))
			.asInt()
			.getIntValue();
	int columns = getMatrixColumnCount(type, value, rows);

	if (value.size() != rows) {
		return false;
	}

	Term columnTypes = type.get(COL_TYPES);
	Term rowTypes = type.get(ROW_TYPES);
	Term cellType = type.get(CELL_TYPE);

	for (int row = 0; row < rows; row++) {
		if (!checkMatrixRow(
				value.get(row),
				row,
				columns,
				rowTypes,
				columnTypes,
				cellType)) {
			return false;
		}
	}

	return true;
}

private int getMatrixColumnCount(Term type, Term value, int rows) {
	if (rows == 0) {
		return 0;
	}

	return type.getOrDefault(
			COLUMN_COUNT, Term.integer(value.get(0).size()))
			.asInt()
			.getIntValue();
}

private boolean checkMatrixRow(
		Term rowValue,
		int rowIndex,
		int columns,
		Term rowTypes,
		Term columnTypes,
		Term cellType) {
	if (rowValue.size() != columns) {
		return false;
	}

	for (int column = 0; column < columns; column++) {
		Term cell = rowValue.get(column);

		boolean cellValid = cellType == null
				|| check(cellType, cell);
		boolean rowValid = rowTypes == null
				|| check(rowTypes.get(rowIndex), cell);
		boolean columnValid = columnTypes == null
				|| check(columnTypes.get(column), cell);

		if (!cellValid || !rowValid || !columnValid) {
			return false;
		}
	}

	return true;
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

	boolean valid = constraint.asFunRef()
			.getFunction()
			.apply(value)
			.getBooleanValue();

	if (!valid && eval.getVerbosity() >= 1) {
		Logger.incDepth();
		try {
			Logger.msg(
					"TypeCheck",
					value + " does not satisfy " + constraint);
		} finally {
			Logger.decDepth();
		}
	}

	return valid;
}