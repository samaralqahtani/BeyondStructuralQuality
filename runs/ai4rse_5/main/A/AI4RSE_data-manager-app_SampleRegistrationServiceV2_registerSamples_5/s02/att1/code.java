public CompletableFuture<Void> registerSamples(
    Collection<SampleMetadata> sampleMetadata,
    ProjectId projectId,
    String batchLabel,
    boolean batchIsPilot,
    ExperimentReference experiment) throws RegistrationException {

  var batchId = registerBatch(batchLabel, batchIsPilot, projectId, experiment);

  try {
    registerSamplesAndVariables(sampleMetadata, batchId, projectId, experiment);
  } catch (RuntimeException exception) {
    handleRegistrationFailure(exception, sampleMetadata, batchId, projectId);
    throw exception;
  }

  return CompletableFuture.completedFuture(null);
}

private BatchId registerBatch(
    String batchLabel,
    boolean batchIsPilot,
    ProjectId projectId,
    ExperimentReference experiment) throws RegistrationException {

  var result = batchRegistrationService.registerBatch(
      batchLabel,
      batchIsPilot,
      projectId,
      ExperimentId.parse(experiment.id()));

  if (result.isError()) {
    throw new RegistrationException("Batch registration failed");
  }

  return result.getValue();
}

private void registerSamplesAndVariables(
    Collection<SampleMetadata> sampleMetadata,
    BatchId batchId,
    ProjectId projectId,
    ExperimentReference experiment) {

  var registeredSamples = registerSamples(sampleMetadata, batchId, projectId);

  registeredSamples.forEach((sample, metadata) ->
      registerVariableLevels(sample, metadata, projectId, experiment));

  var sampleIds = registeredSamples.keySet().stream()
      .map(Sample::sampleId)
      .collect(Collectors.toSet());

  batchRegistrationService.addSamplesToBatch(sampleIds, batchId, projectId);
}

private void registerVariableLevels(
    Sample sample,
    SampleMetadata metadata,
    ProjectId projectId,
    ExperimentReference experiment) {

  var levels = metadata.confoundingVariables().entrySet().stream()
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

private void handleRegistrationFailure(
    RuntimeException exception,
    Collection<SampleMetadata> sampleMetadata,
    BatchId batchId,
    ProjectId projectId) {

  log.error(exception.getMessage(), exception);
  rollbackSampleRegistration(batchId);

  var sampleIds = sampleMetadata.stream()
      .map(SampleMetadata::sampleId)
      .toList();

  deletionService.deleteSamples(projectId, batchId, sampleIds);
  deletionService.deleteBatch(projectId, batchId);
}