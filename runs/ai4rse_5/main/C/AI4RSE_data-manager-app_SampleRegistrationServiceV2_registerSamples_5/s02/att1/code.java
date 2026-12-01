public CompletableFuture<Void> registerSamples(Collection<SampleMetadata> sampleMetadata,
    ProjectId projectId, String batchLabel, boolean batchIsPilot, ExperimentReference experiment)
    throws RegistrationException {
  var registrationResult = batchRegistrationService.registerBatch(
      batchLabel, batchIsPilot, projectId, ExperimentId.parse(experiment.id()));

  if (registrationResult.isError()) {
    throw new RegistrationException("Batch registration failed");
  }

  var batchId = registrationResult.getValue();
  try {
    registerSamplesAndAssignToBatch(sampleMetadata, projectId, batchId, experiment);
  } catch (RuntimeException exception) {
    handleRegistrationFailure(exception, sampleMetadata, projectId, batchId);
    throw exception;
  }

  return CompletableFuture.completedFuture(null);
}

private void registerSamplesAndAssignToBatch(Collection<SampleMetadata> sampleMetadata,
    ProjectId projectId, BatchId batchId, ExperimentReference experiment)
    throws RegistrationException {
  var registeredSamples = registerSamples(sampleMetadata, batchId, projectId);
  registeredSamples.forEach((sample, metadata) ->
      setConfoundingVariableLevels(sample, metadata, projectId, experiment));

  var sampleIds = registeredSamples.keySet().stream()
      .map(Sample::sampleId)
      .collect(Collectors.toSet());

  batchRegistrationService.addSamplesToBatch(sampleIds, batchId, projectId);
}

private void setConfoundingVariableLevels(Sample sample, SampleMetadata metadata,
    ProjectId projectId, ExperimentReference experiment) {
  var levels = metadata.confoundingVariables().entrySet().stream()
      .collect(Collectors.toMap(entry -> entry.getKey().id(), Entry::getValue));

  var sampleReference = new SampleReference(sample.sampleId().value());
  confoundingVariableService.setVariableLevelsForSample(
      projectId.value(), experiment, sampleReference, levels);
}

private void handleRegistrationFailure(RuntimeException exception,
    Collection<SampleMetadata> sampleMetadata, ProjectId projectId, BatchId batchId) {
  log.error(exception.getMessage(), exception);
  rollbackSampleRegistration(batchId);
  deletionService.deleteSamples(
      projectId,
      batchId,
      sampleMetadata.stream().map(SampleMetadata::sampleId).toList());
  deletionService.deleteBatch(projectId, batchId);
}