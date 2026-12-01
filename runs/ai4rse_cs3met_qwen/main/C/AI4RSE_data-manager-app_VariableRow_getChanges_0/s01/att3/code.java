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
    
    addVariableRenamedChangeIfApplicable(changes, originalVariableName);
    addVariableUnitChangedChangeIfApplicable(changes, previousRepresentation, originalVariableName);
    addVariableLevelsChangedChangeIfApplicable(changes, originalVariableName);
    
    return Collections.unmodifiableList(changes);
}

private void addVariableRenamedChangeIfApplicable(List<VariableChange> changes, 
                                                 String originalVariableName) {
    if (!originalVariableName.equals(getVariableName())) {
        changes.add(new VariableRenamed(originalVariableName, getVariableName()));
    }
}

private void addVariableUnitChangedChangeIfApplicable(List<VariableChange> changes,
                                                     VariableRow previousRepresentation, 
                                                     String originalVariableName) {
    if (!previousRepresentation.getUnit().equals(getUnit())) {
        changes.add(new VariableUnitChanged(originalVariableName,
            previousRepresentation.getUnit().orElse(null),
            getUnit().orElse(null)));
    }
}

private void addVariableLevelsChangedChangeIfApplicable(List<VariableChange> changes, 
                                                       String originalVariableName) {
    if (variableLevels.hasChanges()) {
        changes.add(new VariableLevelsChanged(originalVariableName, variableLevels.getValue()));
    }
}