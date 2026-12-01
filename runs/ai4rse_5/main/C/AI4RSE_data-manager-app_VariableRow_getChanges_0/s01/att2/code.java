List<VariableChange> getChanges() throws InvalidChangesException {
  if (!hasChanges()) {
    return List.of();
  }

  validateChanges();

  if (!(initialState instanceof ExperimentalVariableSnapshot)) {
    throw new IllegalStateException();
  }

  ExperimentalVariableSnapshot snapshot =
      (ExperimentalVariableSnapshot) initialState;
  return buildChanges(snapshot);
}

private void validateChanges() throws InvalidChangesException {
  if (!validate().hasPassed()) {
    throw new InvalidChangesException();
  }
}

private List<VariableChange> buildChanges(
    ExperimentalVariableSnapshot snapshot) {
  VariableRow previousState = new VariableRow();
  previousState.restore(snapshot);

  String originalName = previousState.getVariableName();
  String currentName = getVariableName();

  if (originalName.isBlank() && !currentName.isBlank()) {
    return Collections.singletonList(new VariableAdded(
        currentName,
        getUnit().orElse(null),
        variableLevels.getLevels()));
  }

  List<VariableChange> changes = new ArrayList<>();
  addNameChange(changes, originalName, currentName);
  addUnitChange(changes, previousState, originalName);
  addLevelsChange(changes, originalName);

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
    VariableRow previousState,
    String originalName) {
  if (!previousState.getUnit().equals(getUnit())) {
    changes.add(new VariableUnitChanged(
        originalName,
        previousState.getUnit().orElse(null),
        getUnit().orElse(null)));
  }
}

private void addLevelsChange(
    List<VariableChange> changes,
    String originalName) {
  if (variableLevels.hasChanges()) {
    changes.add(new VariableLevelsChanged(
        originalName,
        variableLevels.getValue()));
  }
}