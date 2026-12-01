List<VariableChange> getChanges() throws InvalidChangesException {
  if (!hasChanges()) {
    return List.of();
  }

  if (!validate().hasPassed()) {
    throw new InvalidChangesException();
  }

  if (!(initialState instanceof ExperimentalVariableSnapshot snapshot)) {
    throw new IllegalStateException();
  }

  var previous = new VariableRow();
  previous.restore(snapshot);

  var originalName = previous.getVariableName();
  var currentName = getVariableName();
  var previousUnit = previous.getUnit();
  var currentUnit = getUnit();

  if (originalName.isBlank() && !currentName.isBlank()) {
    return List.of(new VariableAdded(
        currentName,
        currentUnit.orElse(null),
        variableLevels.getLevels()));
  }

  return java.util.stream.Stream.<VariableChange>of(
          originalName.equals(currentName)
              ? null
              : new VariableRenamed(originalName, currentName),
          previousUnit.equals(currentUnit)
              ? null
              : new VariableUnitChanged(
                  originalName,
                  previousUnit.orElse(null),
                  currentUnit.orElse(null)),
          variableLevels.hasChanges()
              ? new VariableLevelsChanged(originalName, variableLevels.getValue())
              : null)
      .filter(VariableChange.class::isInstance)
      .toList();
}