List<VariableChange> getChanges() throws InvalidChangesException {
  if (!hasChanges()) {
    return List.of();
  }

  ensureChangesAreValid();

  var previousRepresentation = restoreInitialRepresentation();
  return createChanges(previousRepresentation);
}

private void ensureChangesAreValid() throws InvalidChangesException {
  if (!validate().hasPassed()) {
    throw new InvalidChangesException();
  }
}

private VariableRow restoreInitialRepresentation() {
  if (!(initialState instanceof ExperimentalVariableSnapshot snapshot)) {
    throw new IllegalStateException();
  }

  var previousRepresentation = new VariableRow();
  previousRepresentation.restore(snapshot);
  return previousRepresentation;
}

private List<VariableChange> createChanges(VariableRow previousRepresentation) {
  var originalName = previousRepresentation.getVariableName();
  var currentName = getVariableName();

  if (originalName.isBlank() && !currentName.isBlank()) {
    return List.of(new VariableAdded(
        currentName,
        getUnit().orElse(null),
        variableLevels.getLevels()));
  }

  var changes = new ArrayList<VariableChange>();
  addNameChange(changes, originalName, currentName);
  addUnitChange(changes, previousRepresentation, originalName);
  addLevelChange(changes, originalName);
  return Collections.unmodifiableList(changes);
}

private void addNameChange(
    List<VariableChange> changes,
    String originalName,
    String currentName) {
  if (!originalName.equals(currentName)) {
    changes.add(new VariableRenamed(originalName, currentName));
  }
}

private void addUnitChange(
    List<VariableChange> changes,
    VariableRow previousRepresentation,
    String originalName) {
  var previousUnit = previousRepresentation.getUnit();
  var currentUnit = getUnit();

  if (!previousUnit.equals(currentUnit)) {
    changes.add(new VariableUnitChanged(
        originalName,
        previousUnit.orElse(null),
        currentUnit.orElse(null)));
  }
}

private void addLevelChange(
    List<VariableChange> changes,
    String originalName) {
  if (variableLevels.hasChanges()) {
    changes.add(new VariableLevelsChanged(
        originalName,
        variableLevels.getValue()));
  }
}