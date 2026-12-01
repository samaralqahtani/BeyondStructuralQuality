List<VariableChange> getChanges() throws InvalidChangesException {
    if (!hasChanges()) {
        return List.of(); // Avoid unnecessary work
    }

    validateChanges();

    if (initialState instanceof ExperimentalVariableSnapshot snapshot) {
        return processExperimentalVariableSnapshot(snapshot);
    }

    throw new IllegalStateException();
}

private void validateChanges() throws InvalidChangesException {
    if (!validate().hasPassed()) {
        throw new InvalidChangesException();
    }
}

private List<VariableChange> processExperimentalVariableSnapshot(ExperimentalVariableSnapshot snapshot) {
    var previousRepresentation = restorePreviousRepresentation(snapshot);
    var changes = new ArrayList<VariableChange>();
    String originalVariableName = previousRepresentation.getVariableName();

    if (isVariableAdded(originalVariableName)) {
        return List.of(createVariableAddedChange());
    }

    addVariableRenamedChangeIfNeeded(changes, originalVariableName);
    addVariableUnitChangedChangeIfNeeded(changes, previousRepresentation, originalVariableName);
    addVariableLevelsChangedChangeIfNeeded(changes, originalVariableName);

    return Collections.unmodifiableList(changes);
}

private VariableRow restorePreviousRepresentation(ExperimentalVariableSnapshot snapshot) {
    var previousRepresentation = new VariableRow();
    previousRepresentation.restore(snapshot);
    return previousRepresentation;
}

private boolean isVariableAdded(String originalVariableName) {
    return originalVariableName.isBlank() && !this.getVariableName().isBlank();
}

private VariableChange createVariableAddedChange() {
    return new VariableAdded(
        getVariableName(),
        getUnit().orElse(null),
        variableLevels.getLevels()
    );
}

private void addVariableRenamedChangeIfNeeded(List<VariableChange> changes, String originalVariableName) {
    if (!originalVariableName.equals(this.getVariableName())) {
        changes.add(new VariableRenamed(originalVariableName, this.getVariableName()));
    }
}

private void addVariableUnitChangedChangeIfNeeded(List<VariableChange> changes, VariableRow previousRepresentation, String originalVariableName) {
    if (!previousRepresentation.getUnit().equals(this.getUnit())) {
        changes.add(new VariableUnitChanged(
            originalVariableName,
            previousRepresentation.getUnit().orElse(null),
            this.getUnit().orElse(null)
        ));
    }
}

private void addVariableLevelsChangedChangeIfNeeded(List<VariableChange> changes, String originalVariableName) {
    if (this.variableLevels.hasChanges()) {
        changes.add(new VariableLevelsChanged(originalVariableName, variableLevels.getValue()));
    }
}