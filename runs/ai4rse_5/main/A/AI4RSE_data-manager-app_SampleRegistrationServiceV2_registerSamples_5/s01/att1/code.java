public CompletableFuture<Void> registerSamples(
    Collection<SampleMetadata> sampleMetadata,
    ProjectId projectId,
    String batchLabel,
    boolean batchIsPilot,
    ExperimentReference experiment) throws RegistrationException {

  var registration = batchRegistrationService.registerBatch(
      batchLabel,
      batchIsPilot,
      projectId,
      ExperimentId.parse(experiment.id()));

  if (registration.isError()) {
    throw new RegistrationException("Batch registration failed");
  }

  var batchId = registration.getValue();

  try {
    registerSamplesAndAssignToBatch(sampleMetadata, projectId, experiment, batchId);
    return CompletableFuture.completedFuture(null);
  } catch (RuntimeException exception) {
    log.error(exception.getMessage(), exception);
    rollbackRegistration(sampleMetadata, projectId, batchId);
    throw exception;
  }
}

private void registerSamplesAndAssignToBatch(
    Collection<SampleMetadata> sampleMetadata,
    ProjectId projectId,
    ExperimentReference experiment,
    BatchId batchId) {

  var registeredSamples = registerSamples(sampleMetadata, batchId, projectId);

  registeredSamples.forEach((sample, metadata) ->
      setConfoundingVariableLevels(projectId, experiment, sample, metadata));

  var sampleIds = registeredSamples.keySet().stream()
      .map(Sample::sampleId)
      .collect(Collectors.toSet());

  batchRegistrationService.addSamplesToBatch(sampleIds, batchId, projectId);
}

private void setConfoundingVariableLevels(
    ProjectId projectId,
    ExperimentReference experiment,
    Sample sample,
    SampleMetadata metadata) {

  Map<VariableReference, String> levels = metadata.confoundingVariables().entrySet().stream()
      .collect(Collectors.toMap(
          entry -> entry.getKey().id(),
          Map.Entry::getValue));

  var sampleReference = new SampleReference(sample.sampleId().value());

  confoundingVariableService.setVariableLevelsForSample(
      projectId.value(),
      experiment,
      sampleReference,
      levels);
}

private void rollbackRegistration(
    Collection<SampleMetadata> sampleMetadata,
    ProjectId projectId,
    BatchId batchId) {

  rollbackSampleRegistration(batchId);

  var sampleIds = sampleMetadata.stream()
      .map(SampleMetadata::sampleId)
      .toList();

  deletionService.deleteSamples(projectId, batchId, sampleIds);
  deletionService.deleteBatch(projectId, batchId);
}