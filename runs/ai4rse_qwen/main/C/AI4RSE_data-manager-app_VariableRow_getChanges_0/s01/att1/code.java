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
  
  return computeChanges(experimentalVariableSnapshot);
}

private List<VariableChange> computeChanges(ExperimentalVariableSnapshot experimentalVariableSnapshot) {
  var previousRepresentation = new VariableRow();
  previousRepresentation.restore(experimentalVariableSnapshot);
  
  String originalVariableName = previousRepresentation.getVariableName();
  if (isVariableAdded(originalVariableName)) {
    return Collections.singletonList(createVariableAddedChange());
  }
  
  var changes = new ArrayList<VariableChange>();
  addRenameChangeIfPresent(changes, originalVariableName);
  addUnitChangeIfPresent(changes, originalVariableName, previousRepresentation);
  addLevelChangeIfPresent(changes, originalVariableName);
  
  return Collections.unmodifiableList(changes);
}

private boolean isVariableAdded(String originalVariableName) {
  return originalVariableName.isBlank() && !getVariableName().isBlank();
}

private VariableAdded createVariableAddedChange() {
  return new VariableAdded(getVariableName(), getUnit().orElse(null), variableLevels.getLevels());
}

private void addRenameChangeIfPresent(List<VariableChange> changes, String originalVariableName) {
  if (!originalVariableName.equals(getVariableName())) {
    changes.add(new VariableRenamed(originalVariableName, getVariableName()));
  }
}

private void addUnitChangeIfPresent(List<VariableChange> changes, String variableName, 
                                   VariableRow previousRepresentation) {
  if (!previousRepresentation.getUnit().equals(getUnit())) {
    changes.add(new VariableUnitChanged(variableName, 
        previousRepresentation.getUnit().orElse(null), 
        getUnit().orElse(null)));
  }
}

private void addLevelChangeIfPresent(List<VariableChange> changes, String variableName) {
  if (variableLevels.hasChanges()) {
    changes.add(new VariableLevelsChanged(variableName, variableLevels.getValue()));
  }
}