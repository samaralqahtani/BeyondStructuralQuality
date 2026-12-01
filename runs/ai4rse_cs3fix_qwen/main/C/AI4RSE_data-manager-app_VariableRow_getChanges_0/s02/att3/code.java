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
    if (originalVariableName.isBlank() && !this.getVariableName().isBlank()) {
        return Collections.singletonList(
            new VariableAdded(getVariableName(), getUnit().orElse(null),
                variableLevels.getLevels()));
    }
    
    var changes = new ArrayList<VariableChange>();
    addVariableChanges(changes, previousRepresentation, originalVariableName);
    return Collections.unmodifiableList(changes);
}

private void addVariableChanges(ArrayList<VariableChange> changes, 
                               VariableRow previousRepresentation, 
                               String originalVariableName) {
    String currentVariableName = this.getVariableName();
    if (!originalVariableName.equals(currentVariableName)) {
        changes.add(new VariableRenamed(originalVariableName, currentVariableName));
    }
    
    if (!previousRepresentation.getUnit().equals(this.getUnit())) {
        changes.add(new VariableUnitChanged(originalVariableName,
            previousRepresentation.getUnit().orElse(null),
            this.getUnit().orElse(null)));
    }
    
    if (this.variableLevels.hasChanges()) {
        changes.add(new VariableLevelsChanged(originalVariableName, this.variableLevels.getValue()));
    }
}