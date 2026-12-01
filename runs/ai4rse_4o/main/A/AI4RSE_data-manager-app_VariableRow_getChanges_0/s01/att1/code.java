List<VariableChange> getChanges() throws InvalidChangesException {
    if (!hasChanges()) {
        return List.of(); // Avoid unnecessary work
    }

    validateChanges();

    if (initialState instanceof ExperimentalVariableSnapshot snapshot) {
        return processExperimentalVariableSnapshot(snapshot);
    }

    throw new IllegalStateException("Unexpected initial state type");
}

private void validateChanges() throws InvalidChangesException {
    if (!validate().hasPassed()) {
        throw new InvalidChangesException();
    }
}

private List<VariableChange> processExperimentalVariableSnapshot(ExperimentalVariableSnapshot snapshot) {
    VariableRow previousRepresentation = restorePreviousRepresentation(snapshot);
    String originalVariableName = previousRepresentation.getVariableName();

    if (isVariableAdded(originalVariableName)) {
        return List.of(createVariableAddedChange());
    }

    return collectChanges(previousRepresentation, originalVariableName);
}

private VariableRow restorePreviousRepresentation(ExperimentalVariableSnapshot snapshot) {
    VariableRow previousRepresentation = new VariableRow();
    previousRepresentation.restore(snapshot);
    return previousRepresentation;
}

private boolean isVariableAdded(String originalVariableName) {
    return originalVariableName.isBlank() && !getVariableName().isBlank();
}

private VariableChange createVariableAddedChange() {
    return new VariableAdded(
        getVariableName(),
        getUnit().orElse(null),
        variableLevels.getLevels()
    );
}

private List<VariableChange> collectChanges(VariableRow previousRepresentation, String originalVariableName) {
    List<VariableChange> changes = new ArrayList<>();

    addVariableRenamedChangeIfNeeded(changes, originalVariableName);
    addVariableUnitChangedChangeIfNeeded(changes, previousRepresentation, originalVariableName);
    addVariableLevelsChangedChangeIfNeeded(changes, originalVariableName);

    return Collections.unmodifiableList(changes);
}

private void addVariableRenamedChangeIfNeeded(List<VariableChange> changes, String originalVariableName) {
    if (!originalVariableName.equals(getVariableName())) {
        changes.add(new VariableRenamed(originalVariableName, getVariableName()));
    }
}

private void addVariableUnitChangedChangeIfNeeded(List<VariableChange> changes, VariableRow previousRepresentation, String originalVariableName) {
    if (!previousRepresentation.getUnit().equals(getUnit())) {
        changes.add(new VariableUnitChanged(
            originalVariableName,
            previousRepresentation.getUnit().orElse(null),
            getUnit().orElse(null)
        ));
    }
}

private void addVariableLevelsChangedChangeIfNeeded(List<VariableChange> changes, String originalVariableName) {
    if (variableLevels.hasChanges()) {
        changes.add(new VariableLevelsChanged(originalVariableName, variableLevels.getValue()));
    }
}