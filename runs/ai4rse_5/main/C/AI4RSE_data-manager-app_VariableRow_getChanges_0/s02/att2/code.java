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
  addUnitChange(changes, originalName, previous);
  addLevelsChange(changes, originalName);
  return List.copyOf(changes);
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
    String originalName,
    VariableRow previous) {
  var previousUnit = previous.getUnit();
  var currentUnit = getUnit();

  if (!previousUnit.equals(currentUnit)) {
    changes.add(new VariableUnitChanged(
        originalName,
        previousUnit.orElse(null),
        currentUnit.orElse(null)));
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