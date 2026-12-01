List<VariableChange> getChanges() throws InvalidChangesException {
  if (!hasChanges()) {
    return List.of();
  }

  ensureChangesAreValid();

  if (!(initialState instanceof ExperimentalVariableSnapshot snapshot)) {
    throw new IllegalStateException();
  }

  return createChanges(snapshot);
}

private void ensureChangesAreValid() throws InvalidChangesException {
  if (!validate().hasPassed()) {
    throw new InvalidChangesException();
  }
}

private List<VariableChange> createChanges(ExperimentalVariableSnapshot snapshot) {
  var previous = new VariableRow();
  previous.restore(snapshot);

  var originalName = previous.getVariableName();
  var currentName = getVariableName();

  if (originalName.isBlank() && !currentName.isBlank()) {
    return List.of(new VariableAdded(
        currentName,
        getUnit().orElse(null),
        variableLevels.getLevels()));
  }

  var changes = new ArrayList<VariableChange>();
  addRenameChange(changes, originalName, currentName);
  addUnitChange(changes, previous, originalName);
  addLevelChange(changes, originalName);

  return Collections.unmodifiableList(changes);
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