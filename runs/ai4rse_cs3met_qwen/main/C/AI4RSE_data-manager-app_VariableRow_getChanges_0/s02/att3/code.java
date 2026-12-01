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

private List<VariableChange> computeChanges(ExperimentalVariableSnapshot snapshot) {
    var previousRepresentation = createPreviousRepresentation(snapshot);
    String originalVariableName = previousRepresentation.getVariableName();
    
    if (isVariableAdded(originalVariableName)) {
        return createVariableAddedChange();
    }
    
    return buildVariableChanges(previousRepresentation, originalVariableName);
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

private List<VariableChange> buildVariableChanges(VariableRow previousRepresentation, 
                                                 String originalVariableName) {
    var changes = new ArrayList<VariableChange>();
    
    if (hasNameChange(originalVariableName)) {
        changes.add(createRenameChange(originalVariableName));
    }
    
    if (hasUnitChange(previousRepresentation)) {
        changes.add(createUnitChange(originalVariableName, previousRepresentation));
    }
    
    if (hasLevelChange()) {
        changes.add(createLevelChange(originalVariableName));
    }
    
    return Collections.unmodifiableList(changes);
}

private boolean hasNameChange(String originalVariableName) {
    return !originalVariableName.equals(getVariableName());
}

private VariableRenamed createRenameChange(String originalVariableName) {
    return new VariableRenamed(originalVariableName, getVariableName());
}

private boolean hasUnitChange(VariableRow previousRepresentation) {
    return !previousRepresentation.getUnit().equals(getUnit());
}

private VariableUnitChanged createUnitChange(String originalVariableName, 
                                           VariableRow previousRepresentation) {
    return new VariableUnitChanged(originalVariableName,
        previousRepresentation.getUnit().orElse(null), 
        getUnit().orElse(null));
}

private boolean hasLevelChange() {
    return variableLevels.hasChanges();
}

private VariableLevelsChanged createLevelChange(String originalVariableName) {
    return new VariableLevelsChanged(originalVariableName, variableLevels.getValue());
}