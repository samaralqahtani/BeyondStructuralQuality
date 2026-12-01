List<VariableChange> getChanges() throws InvalidChangesException {
  if (!hasChanges()) {
    return List.of();
  }

  if (!validate().hasPassed()) {
    throw new InvalidChangesException();
  }

  if (!(initialState instanceof ExperimentalVariableSnapshot snapshot)) {
    throw new IllegalStateException();
  }

  return createChanges(snapshot);
}

private List<VariableChange> createChanges(ExperimentalVariableSnapshot snapshot) {
  var previousRow = new VariableRow();
  previousRow.restore(snapshot);

  var originalName = previousRow.getVariableName();
  var currentName = getVariableName();

  if (originalName.isBlank() && !currentName.isBlank()) {
    return List.of(new VariableAdded(
        currentName,
        getUnit().orElse(null),
        variableLevels.getLevels()));
  }

  var changes = new ArrayList<VariableChange>();
  addRenameChange(changes, originalName, currentName);
  addUnitChange(changes, previousRow, originalName);
  addLevelChange(changes, originalName);

  return List.copyOf(changes);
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
    VariableRow previousRow,
    String originalName) {
  var previousUnit = previousRow.getUnit();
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