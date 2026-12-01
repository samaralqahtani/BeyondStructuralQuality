List<VariableChange> getChanges() throws InvalidChangesException {
  if (!hasChanges()) {
    return List.of();
  }

  ensureChangesAreValid();

  VariableRow previous = restoreInitialState();
  if (isNewVariable(previous)) {
    return createVariableAddedChange();
  }

  return buildChanges(previous);
}

private void ensureChangesAreValid() throws InvalidChangesException {
  if (!validate().hasPassed()) {
    throw new InvalidChangesException();
  }
}

private VariableRow restoreInitialState() {
  if (!(initialState instanceof ExperimentalVariableSnapshot snapshot)) {
    throw new IllegalStateException();
  }

  var previous = new VariableRow();
  previous.restore(snapshot);
  return previous;
}

private boolean isNewVariable(VariableRow previous) {
  return previous.getVariableName().isBlank() && !getVariableName().isBlank();
}

private List<VariableChange> createVariableAddedChange() {
  return List.of(new VariableAdded(
      getVariableName(),
      getUnit().orElse(null),
      variableLevels.getLevels()));
}

private List<VariableChange> buildChanges(VariableRow previous) {
  var changes = new ArrayList<VariableChange>();
  String originalName = previous.getVariableName();

  addRenameChange(changes, originalName);
  addUnitChange(changes, previous, originalName);
  addLevelChange(changes, originalName);

  return Collections.unmodifiableList(changes);
}

private void addRenameChange(
    List<VariableChange> changes,
    String originalName) {
  if (!originalName.equals(getVariableName())) {
    changes.add(new VariableRenamed(originalName, getVariableName()));
  }
}

private void addUnitChange(
    List<VariableChange> changes,
    VariableRow previous,
    String originalName) {
  if (!previous.getUnit().equals(getUnit())) {
    changes.add(new VariableUnitChanged(
        originalName,
        previous.getUnit().orElse(null),
        getUnit().orElse(null)));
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