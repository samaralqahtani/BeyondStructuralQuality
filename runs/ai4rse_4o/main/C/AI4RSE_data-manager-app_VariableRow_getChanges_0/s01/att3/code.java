List<VariableChange> getChanges() throws InvalidChangesException {
    if (!hasChanges()) {
        return List.of(); // Avoid unnecessary work
    }

    validateChanges();

    if (!(initialState instanceof ExperimentalVariableSnapshot snapshot)) {
        throw new IllegalStateException("Invalid initial state type");
    }

    return computeChanges(snapshot);
}

private void validateChanges() throws InvalidChangesException {
    if (!validate().hasPassed()) {
        throw new InvalidChangesException();
    }
}

private List<VariableChange> computeChanges(ExperimentalVariableSnapshot snapshot) {
    VariableRow previousRepresentation = restorePreviousRepresentation(snapshot);

    String originalVariableName = previousRepresentation.getVariableName();
    String currentVariableName = this.getVariableName();

    if (isVariableAdded(originalVariableName, currentVariableName)) {
        return List.of(createVariableAddedChange(currentVariableName));
    }

    return gatherChanges(previousRepresentation, originalVariableName, currentVariableName);
}

private VariableRow restorePreviousRepresentation(ExperimentalVariableSnapshot snapshot) {
    var previousRepresentation = new VariableRow();
    previousRepresentation.restore(snapshot);
    return previousRepresentation;
}

private boolean isVariableAdded(String originalVariableName, String currentVariableName) {
    return originalVariableName.isBlank() && !currentVariableName.isBlank();
}

private VariableChange createVariableAddedChange(String currentVariableName) {
    return new VariableAdded(currentVariableName, getUnit().orElse(null), variableLevels.getLevels());
}

private List<VariableChange> gatherChanges(VariableRow previousRepresentation, String originalVariableName, String currentVariableName) {
    var changes = new ArrayList<VariableChange>();

    if (isVariableRenamed(originalVariableName, currentVariableName)) {
        changes.add(createVariableRenamedChange(originalVariableName, currentVariableName));
    }

    if (isUnitChanged(previousRepresentation)) {
        changes.add(createVariableUnitChangedChange(previousRepresentation, originalVariableName));
    }

    if (variableLevels.hasChanges()) {
        changes.add(createVariableLevelsChangedChange(originalVariableName));
    }

    return Collections.unmodifiableList(changes);
}

private boolean isVariableRenamed(String originalVariableName, String currentVariableName) {
    return !originalVariableName.equals(currentVariableName);
}

private VariableChange createVariableRenamedChange(String originalVariableName, String currentVariableName) {
    return new VariableRenamed(originalVariableName, currentVariableName);
}

private boolean isUnitChanged(VariableRow previousRepresentation) {
    return !previousRepresentation.getUnit().equals(this.getUnit());
}

private VariableChange createVariableUnitChangedChange(VariableRow previousRepresentation, String originalVariableName) {
    return new VariableUnitChanged(originalVariableName, previousRepresentation.getUnit().orElse(null), this.getUnit().orElse(null));
}

private VariableChange createVariableLevelsChangedChange(String originalVariableName) {
    return new VariableLevelsChanged(originalVariableName, variableLevels.getValue());
}