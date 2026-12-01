List<VariableChange> getChanges() throws InvalidChangesException {
    if (!hasChanges()) {
        return List.of(); // Avoid unnecessary work
    }

    validateChanges();

    if (!(initialState instanceof ExperimentalVariableSnapshot experimentalVariableSnapshot)) {
        throw new IllegalStateException("Invalid initial state type");
    }

    return computeChangesFromSnapshot(experimentalVariableSnapshot);
}

private void validateChanges() throws InvalidChangesException {
    if (!validate().hasPassed()) {
        throw new InvalidChangesException();
    }
}

private List<VariableChange> computeChangesFromSnapshot(ExperimentalVariableSnapshot snapshot) {
    VariableRow previousRepresentation = createPreviousRepresentation(snapshot);

    String originalVariableName = previousRepresentation.getVariableName();
    String currentVariableName = this.getVariableName();

    if (isVariableAdded(originalVariableName, currentVariableName)) {
        return List.of(createVariableAddedChange(currentVariableName));
    }

    return collectChanges(previousRepresentation, originalVariableName, currentVariableName);
}

private VariableRow createPreviousRepresentation(ExperimentalVariableSnapshot snapshot) {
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

private List<VariableChange> collectChanges(VariableRow previousRepresentation, String originalVariableName, String currentVariableName) {
    var changes = new ArrayList<VariableChange>();

    addVariableRenamedChange(changes, originalVariableName, currentVariableName);
    addVariableUnitChangedChange(changes, previousRepresentation, originalVariableName);
    addVariableLevelsChangedChange(changes, originalVariableName);

    return Collections.unmodifiableList(changes);
}

private void addVariableRenamedChange(List<VariableChange> changes, String originalVariableName, String currentVariableName) {
    if (!originalVariableName.equals(currentVariableName)) {
        changes.add(new VariableRenamed(originalVariableName, currentVariableName));
    }
}

private void addVariableUnitChangedChange(List<VariableChange> changes, VariableRow previousRepresentation, String originalVariableName) {
    if (!previousRepresentation.getUnit().equals(this.getUnit())) {
        changes.add(new VariableUnitChanged(originalVariableName, previousRepresentation.getUnit().orElse(null), this.getUnit().orElse(null)));
    }
}

private void addVariableLevelsChangedChange(List<VariableChange> changes, String originalVariableName) {
    if (this.variableLevels.hasChanges()) {
        changes.add(new VariableLevelsChanged(originalVariableName, variableLevels.getValue()));
    }
}