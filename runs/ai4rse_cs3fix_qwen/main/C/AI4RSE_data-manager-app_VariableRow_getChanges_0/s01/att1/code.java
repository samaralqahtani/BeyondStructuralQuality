List<VariableChange> getChanges() throws InvalidChangesException {
  if (!hasChanges()) {
    return List.of();
  }
  if (!validate().hasPassed()) {
    throw new InvalidChangesException();
  }
  if (!(initialState instanceof ExperimentalVariableSnapshot experimentalVariableSnapshot)) {
    throw new IllegalStateException();
  }
  
  return computeChangesFromSnapshot(experimentalVariableSnapshot);
}

private List<VariableChange> computeChangesFromSnapshot(ExperimentalVariableSnapshot snapshot) {
  var previousRepresentation = createPreviousRepresentation(snapshot);
  String originalVariableName = previousRepresentation.getVariableName();
  
  if (isVariableAdded(originalVariableName)) {
    return Collections.singletonList(createVariableAddedChange());
  }
  
  var changes = new ArrayList<VariableChange>();
  addRenameChangeIfApplicable(changes, originalVariableName, previousRepresentation);
  addUnitChangeIfApplicable(changes, originalVariableName, previousRepresentation);
  addLevelChangesIfApplicable(changes, originalVariableName);
  
  return Collections.unmodifiableList(changes);
}

private VariableRow createPreviousRepresentation(ExperimentalVariableSnapshot snapshot) {
  var previousRepresentation = new VariableRow();
  previousRepresentation.restore(snapshot);
  return previousRepresentation;
}

private boolean isVariableAdded(String originalVariableName) {
  return originalVariableName.isBlank() && !getVariableName().isBlank();
}

private VariableAdded createVariableAddedChange() {
  return new VariableAdded(getVariableName(), getUnit().orElse(null), variableLevels.getLevels());
}

private void addRenameChangeIfApplicable(List<VariableChange> changes, String originalVariableName,
    VariableRow previousRepresentation) {
  if (!originalVariableName.equals(getVariableName())) {
    changes.add(new VariableRenamed(originalVariableName, getVariableName()));
  }
}

private void addUnitChangeIfApplicable(List<VariableChange> changes, String originalVariableName,
    VariableRow previousRepresentation) {
  if (!previousRepresentation.getUnit().equals(getUnit())) {
    changes.add(new VariableUnitChanged(originalVariableName,
        previousRepresentation.getUnit().orElse(null),
        getUnit().orElse(null)));
  }
}

private void addLevelChangesIfApplicable(List<VariableChange> changes, String originalVariableName) {
  if (variableLevels.hasChanges()) {
    changes.add(new VariableLevelsChanged(originalVariableName, variableLevels.getValue()));
  }
}