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
    
    return collectExistingVariableChanges(previousRepresentation, originalVariableName);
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
        new VariableAdded(getVariableName(), getUnit().orElse(null), variableLevels.getLevels())
    );
}

private List<VariableChange> collectExistingVariableChanges(VariableRow previousRepresentation, 
                                                           String originalVariableName) {
    var changes = new ArrayList<VariableChange>();
    
    addVariableRenamedChange(changes, previousRepresentation, originalVariableName);
    addVariableUnitChangedChange(changes, previousRepresentation, originalVariableName);
    addVariableLevelsChangedChange(changes, originalVariableName);
    
    return Collections.unmodifiableList(changes);
}

private void addVariableRenamedChange(List<VariableChange> changes, 
                                   VariableRow previousRepresentation, 
                                   String originalVariableName) {
    if (!originalVariableName.equals(getVariableName())) {
        changes.add(new VariableRenamed(originalVariableName, getVariableName()));
    }
}

private void addVariableUnitChangedChange(List<VariableChange> changes, 
                                        VariableRow previousRepresentation, 
                                        String originalVariableName) {
    if (!previousRepresentation.getUnit().equals(getUnit())) {
        changes.add(new VariableUnitChanged(originalVariableName,
            previousRepresentation.getUnit().orElse(null),
            getUnit().orElse(null)));
    }
}

private void addVariableLevelsChangedChange(List<VariableChange> changes, String originalVariableName) {
    if (variableLevels.hasChanges()) {
        changes.add(new VariableLevelsChanged(originalVariableName, variableLevels.getValue()));
    }
}