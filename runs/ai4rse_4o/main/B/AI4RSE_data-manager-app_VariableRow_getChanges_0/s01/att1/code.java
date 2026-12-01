List<VariableChange> getChanges() throws InvalidChangesException {
    if (!hasChanges()) {
        return List.of(); // Avoid unnecessary work
    }

    validateChanges();

    if (initialState instanceof ExperimentalVariableSnapshot experimentalVariableSnapshot) {
        return computeChanges(experimentalVariableSnapshot);
    }

    throw new IllegalStateException();
}

private void validateChanges() throws InvalidChangesException {
    if (!validate().hasPassed()) {
        throw new InvalidChangesException();
    }
}

private List<VariableChange> computeChanges(ExperimentalVariableSnapshot snapshot) {
    VariableRow previousRepresentation = restorePreviousRepresentation(snapshot);
    String originalVariableName = previousRepresentation.getVariableName();

    if (isVariableAdded(originalVariableName)) {
        return List.of(createVariableAddedChange());
    }

    List<VariableChange> changes = new ArrayList<>();
    addVariableRenamedChangeIfNeeded(changes, originalVariableName, previousRepresentation);
    addVariableUnitChangedChangeIfNeeded(changes, originalVariableName, previousRepresentation);
    addVariableLevelsChangedChangeIfNeeded(changes, originalVariableName);

    return Collections.unmodifiableList(changes);
}

private VariableRow restorePreviousRepresentation(ExperimentalVariableSnapshot snapshot) {
    VariableRow previousRepresentation = new VariableRow();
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

private void addVariableRenamedChangeIfNeeded(List<VariableChange> changes, String originalVariableName, VariableRow previousRepresentation) {
    if (!originalVariableName.equals(this.getVariableName())) {
        changes.add(new VariableRenamed(originalVariableName, this.getVariableName()));
    }
}

private void addVariableUnitChangedChangeIfNeeded(List<VariableChange> changes, String originalVariableName, VariableRow previousRepresentation) {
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