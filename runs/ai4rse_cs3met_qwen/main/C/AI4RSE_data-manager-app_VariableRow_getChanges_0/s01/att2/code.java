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
    
    return buildChangesList(previousRepresentation, originalVariableName);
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

private List<VariableChange> buildChangesList(VariableRow previousRepresentation, 
                                           String originalVariableName) {
    var changes = new ArrayList<VariableChange>();
    
    if (hasVariableRenamed(originalVariableName)) {
        changes.add(createVariableRenamedChange(originalVariableName));
    }
    
    if (hasUnitChanged(previousRepresentation)) {
        changes.add(createVariableUnitChangedChange(previousRepresentation, originalVariableName));
    }
    
    if (variableLevels.hasChanges()) {
        changes.add(createVariableLevelsChangedChange(originalVariableName));
    }
    
    return Collections.unmodifiableList(changes);
}

private boolean hasVariableRenamed(String originalVariableName) {
    return !originalVariableName.equals(getVariableName());
}

private boolean hasUnitChanged(VariableRow previousRepresentation) {
    return !previousRepresentation.getUnit().equals(getUnit());
}

private VariableRenamed createVariableRenamedChange(String originalVariableName) {
    return new VariableRenamed(originalVariableName, getVariableName());
}

private VariableUnitChanged createVariableUnitChangedChange(VariableRow previousRepresentation, 
                                                          String originalVariableName) {
    return new VariableUnitChanged(originalVariableName,
        previousRepresentation.getUnit().orElse(null),
        getUnit().orElse(null));
}

private VariableLevelsChanged createVariableLevelsChangedChange(String originalVariableName) {
    return new VariableLevelsChanged(originalVariableName, variableLevels.getValue());
}