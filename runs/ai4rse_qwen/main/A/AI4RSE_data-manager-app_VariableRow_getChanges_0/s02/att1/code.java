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
  
  return calculateChanges(experimentalVariableSnapshot);
}

private List<VariableChange> calculateChanges(ExperimentalVariableSnapshot snapshot) {
  var previousRepresentation = new VariableRow();
  previousRepresentation.restore(snapshot);
  
  String originalVariableName = previousRepresentation.getVariableName();
  
  if (isVariableAdded(originalVariableName)) {
    return Collections.singletonList(createVariableAdded());
  }
  
  var changes = new ArrayList<VariableChange>();
  
  addRenameChange(changes, originalVariableName);
  addUnitChange(changes, originalVariableName, previousRepresentation);
  addLevelChange(changes, originalVariableName);
  
  return Collections.unmodifiableList(changes);
}

private boolean isVariableAdded(String originalVariableName) {
  return originalVariableName.isBlank() && !getVariableName().isBlank();
}

private VariableAdded createVariableAdded() {
  return new VariableAdded(getVariableName(), getUnit().orElse(null), variableLevels.getLevels());
}

private void addRenameChange(ArrayList<VariableChange> changes, String originalVariableName) {
  if (!originalVariableName.equals(getVariableName())) {
    changes.add(new VariableRenamed(originalVariableName, getVariableName()));
  }
}

private void addUnitChange(ArrayList<VariableChange> changes, String originalVariableName, 
                          VariableRow previousRepresentation) {
  if (!previousRepresentation.getUnit().equals(getUnit())) {
    changes.add(new VariableUnitChanged(originalVariableName,
        previousRepresentation.getUnit().orElse(null),
        getUnit().orElse(null)));
  }
}

private void addLevelChange(ArrayList<VariableChange> changes, String originalVariableName) {
  if (variableLevels.hasChanges()) {
    changes.add(new VariableLevelsChanged(originalVariableName, variableLevels.getValue()));
  }
}