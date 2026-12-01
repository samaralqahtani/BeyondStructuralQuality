List<VariableChange> getChanges() throws InvalidChangesException {
  if (!hasChanges()) {
    return List.of();
  }
  
  if (!validate().hasPassed()) {
    throw new InvalidChangesException();
  }
  
  if (!(initialState instanceof ExperimentalVariableSnapshot)) {
    throw new IllegalStateException();
  }
  
  return buildChangesFromSnapshot((ExperimentalVariableSnapshot) initialState);
}

private List<VariableChange> buildChangesFromSnapshot(ExperimentalVariableSnapshot snapshot) {
  VariableRow previousRepresentation = new VariableRow();
  previousRepresentation.restore(snapshot);
  
  String originalVariableName = previousRepresentation.getVariableName();
  String currentVariableName = getVariableName();
  
  if (isVariableAdded(originalVariableName, currentVariableName)) {
    return createVariableAddedChange(currentVariableName);
  }
  
  List<VariableChange> changes = new ArrayList<>();
  
  addRenameChangeIfApplicable(changes, originalVariableName, currentVariableName);
  addUnitChangeIfApplicable(changes, previousRepresentation, originalVariableName);
  addLevelChangesIfApplicable(changes, originalVariableName);
  
  return Collections.unmodifiableList(changes);
}

private boolean isVariableAdded(String originalName, String currentName) {
  return originalName.isBlank() && !currentName.isBlank();
}

private List<VariableChange> createVariableAddedChange(String variableName) {
  return Collections.singletonList(
      new VariableAdded(variableName, getUnit().orElse(null), variableLevels.getLevels()));
}

private void addRenameChangeIfApplicable(List<VariableChange> changes, String originalName, String newName) {
  if (!originalName.equals(newName)) {
    changes.add(new VariableRenamed(originalName, newName));
  }
}

private void addUnitChangeIfApplicable(List<VariableChange> changes, VariableRow previous, String variableName) {
  if (!previous.getUnit().equals(getUnit())) {
    changes.add(new VariableUnitChanged(variableName, 
        previous.getUnit().orElse(null), 
        getUnit().orElse(null)));
  }
}

private void addLevelChangesIfApplicable(List<VariableChange> changes, String variableName) {
  if (variableLevels.hasChanges()) {
    changes.add(new VariableLevelsChanged(variableName, variableLevels.getValue()));
  }
}