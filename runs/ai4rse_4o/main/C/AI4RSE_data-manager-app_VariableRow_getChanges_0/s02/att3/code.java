List<VariableChange> getChanges() throws InvalidChangesException {
    if (!hasChanges()) {
        return List.of(); // Avoid unnecessary work
    }
    validateChanges();

    if (initialState instanceof ExperimentalVariableSnapshot snapshot) {
        return processSnapshotChanges(snapshot);
    }

    throw new IllegalStateException("Invalid initial state type");
}

private void validateChanges() throws InvalidChangesException {
    if (!validate().hasPassed()) {
        throw new InvalidChangesException();
    }
}

private List<VariableChange> processSnapshotChanges(ExperimentalVariableSnapshot snapshot) {
    VariableRow previousState = restorePreviousState(snapshot);
    String originalName = previousState.getVariableName();
    String currentName = this.getVariableName();

    if (isVariableAdded(originalName, currentName)) {
        return List.of(createVariableAddedChange(currentName));
    }

    return collectChanges(previousState, originalName, currentName);
}

private VariableRow restorePreviousState(ExperimentalVariableSnapshot snapshot) {
    VariableRow previousState = new VariableRow();
    previousState.restore(snapshot);
    return previousState;
}

private boolean isVariableAdded(String originalName, String currentName) {
    return originalName.isBlank() && !currentName.isBlank();
}

private VariableChange createVariableAddedChange(String currentName) {
    return new VariableAdded(currentName, getUnit().orElse(null), variableLevels.getLevels());
}

private List<VariableChange> collectChanges(VariableRow previousState, String originalName, String currentName) {
    List<VariableChange> changes = new ArrayList<>();
    addIfVariableRenamed(changes, originalName, currentName);
    addIfUnitChanged(changes, previousState, originalName);
    addIfLevelsChanged(changes, originalName);
    return Collections.unmodifiableList(changes);
}

private void addIfVariableRenamed(List<VariableChange> changes, String originalName, String currentName) {
    if (!originalName.equals(currentName)) {
        changes.add(new VariableRenamed(originalName, currentName));
    }
}

private void addIfUnitChanged(List<VariableChange> changes, VariableRow previousState, String originalName) {
    if (!previousState.getUnit().equals(this.getUnit())) {
        changes.add(new VariableUnitChanged(originalName,
                previousState.getUnit().orElse(null),
                this.getUnit().orElse(null)));
    }
}

private void addIfLevelsChanged(List<VariableChange> changes, String originalName) {
    if (this.variableLevels.hasChanges()) {
        changes.add(new VariableLevelsChanged(originalName, variableLevels.getValue()));
    }
}