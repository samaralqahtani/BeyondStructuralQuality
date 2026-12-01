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
    
    var previousRepresentation = new VariableRow();
    previousRepresentation.restore(experimentalVariableSnapshot);
    
    String originalVariableName = previousRepresentation.getVariableName();
    String currentVariableName = this.getVariableName();
    
    if (isVariableAdded(originalVariableName, currentVariableName)) {
        return Collections.singletonList(
            new VariableAdded(currentVariableName, getUnit().orElse(null),
                variableLevels.getLevels()));
    }
    
    var changes = new ArrayList<VariableChange>();
    
    addRenameChange(changes, originalVariableName, currentVariableName);
    addUnitChange(changes, originalVariableName, previousRepresentation);
    addLevelChange(changes, originalVariableName);
    
    return Collections.unmodifiableList(changes);
}

private boolean isVariableAdded(String originalName, String currentName) {
    return originalName.isBlank() && !currentName.isBlank();
}

private void addRenameChange(ArrayList<VariableChange> changes, String originalName, String currentName) {
    if (!originalName.equals(currentName)) {
        changes.add(new VariableRenamed(originalName, currentName));
    }
}

private void addUnitChange(ArrayList<VariableChange> changes, String variableName, 
                          VariableRow previousRepresentation) {
    var previousUnit = previousRepresentation.getUnit();
    var currentUnit = this.getUnit();
    if (!previousUnit.equals(currentUnit)) {
        changes.add(new VariableUnitChanged(variableName,
            previousUnit.orElse(null),
            currentUnit.orElse(null)));
    }
}

private void addLevelChange(ArrayList<VariableChange> changes, String variableName) {
    if (this.variableLevels.hasChanges()) {
        changes.add(new VariableLevelsChanged(variableName, variableLevels.getValue()));
    }
}