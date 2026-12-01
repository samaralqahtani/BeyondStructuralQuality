List<VariableChange> getChanges() throws InvalidChangesException {
  if (!hasChanges()) {
    return List.of();
  }

  validateChanges();

  VariableRow previous = restoreInitialState();
  String originalName = previous.getVariableName();
  String currentName = getVariableName();

  if (isNewVariable(originalName, currentName)) {
    return List.of(new VariableAdded(
        currentName,
        getUnit().orElse(null),
        variableLevels.getLevels()));
  }

  List<VariableChange> changes = new ArrayList<>();
  addRenameChange(changes, originalName, currentName);
  addUnitChange(changes, previous, originalName);
  addLevelChange(changes, originalName);

  return Collections.unmodifiableList(changes);
}

private void validateChanges() throws InvalidChangesException {
  if (!validate().hasPassed()) {
    throw new InvalidChangesException();
  }
}

private VariableRow restoreInitialState() {
  if (!(initialState instanceof ExperimentalVariableSnapshot snapshot)) {
    throw new IllegalStateException();
  }

  VariableRow previous = new VariableRow();
  previous.restore(snapshot);
  return previous;
}

private boolean isNewVariable(String originalName, String currentName) {
  return originalName.isBlank() && !currentName.isBlank();
}

private void addRenameChange(
    List<VariableChange> changes,
    String originalName,
    String currentName) {
  if (!originalName.equals(currentName)) {
    changes.add(new VariableRenamed(originalName, currentName));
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