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
    
    var previousRepresentation = createPreviousRepresentation(experimentalVariableSnapshot);
    String originalVariableName = previousRepresentation.getVariableName();
    
    if (isVariableAdded(originalVariableName)) {
        return createVariableAddedChange();
    }
    
    return collectVariableChanges(previousRepresentation, originalVariableName);
}

private VariableRow createPreviousRepresentation(ExperimentalVariableSnapshot snapshot) {
    var previousRepresentation = new VariableRow();
    previousRepresentation.restore(snapshot);
    return previousRepresentation;
}

private boolean isVariableAdded(String originalVariableName) {
    return originalVariableName.isBlank() && !getVariableName().isBlank();
}

private List<VariableChange> createVariableAddedChange() {
    return Collections.singletonList(
        new VariableAdded(getVariableName(), getUnit().orElse(null), variableLevels.getLevels()));
}

private List<VariableChange> collectVariableChanges(VariableRow previousRepresentation, 
                                                   String originalVariableName) {
    var changes = new ArrayList<VariableChange>();
    
    addRenameChangeIfApplicable(changes, originalVariableName, previousRepresentation);
    addUnitChangeIfApplicable(changes, originalVariableName, previousRepresentation);
    addLevelChangeIfApplicable(changes, originalVariableName);
    
    return Collections.unmodifiableList(changes);
}

private void addRenameChangeIfApplicable(List<VariableChange> changes, 
                                        String originalVariableName, 
                                        VariableRow previousRepresentation) {
    if (!originalVariableName.equals(previousRepresentation.getVariableName())) {
        changes.add(new VariableRenamed(originalVariableName, getVariableName()));
    }
}

private void addUnitChangeIfApplicable(List<VariableChange> changes, 
                                      String originalVariableName, 
                                      VariableRow previousRepresentation) {
    if (!previousRepresentation.getUnit().equals(getUnit())) {
        changes.add(new VariableUnitChanged(originalVariableName,
            previousRepresentation.getUnit().orElse(null), getUnit().orElse(null)));
    }
}

private void addLevelChangeIfApplicable(List<VariableChange> changes, String originalVariableName) {
    if (variableLevels.hasChanges()) {
        changes.add(new VariableLevelsChanged(originalVariableName, variableLevels.getValue()));
    }
}