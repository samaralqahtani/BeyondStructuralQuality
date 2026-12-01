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
    if (isVariableAdded(originalVariableName)) {
        return createVariableAddedChange();
    }
    
    return collectExistingVariableChanges(previousRepresentation, originalVariableName);
}

private boolean isVariableAdded(String originalVariableName) {
    return originalVariableName.isBlank() && !getVariableName().isBlank();
}

private List<VariableChange> createVariableAddedChange() {
    return Collections.singletonList(
        new VariableAdded(getVariableName(), getUnit().orElse(null), variableLevels.getLevels()));
}

private List<VariableChange> collectExistingVariableChanges(VariableRow previousRepresentation, 
                                                           String originalVariableName) {
    var changes = new ArrayList<VariableChange>();
    
    if (!originalVariableName.equals(getVariableName())) {
        changes.add(new VariableRenamed(originalVariableName, getVariableName()));
    }
    
    if (!previousRepresentation.getUnit().equals(getUnit())) {
        changes.add(new VariableUnitChanged(originalVariableName,
            previousRepresentation.getUnit().orElse(null), getUnit().orElse(null)));
    }
    
    if (variableLevels.hasChanges()) {
        changes.add(new VariableLevelsChanged(originalVariableName, variableLevels.getValue()));
    }
    
    return Collections.unmodifiableList(changes);
}