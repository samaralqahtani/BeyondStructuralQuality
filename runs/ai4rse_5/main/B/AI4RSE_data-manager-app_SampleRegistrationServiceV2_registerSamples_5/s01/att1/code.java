public CompletableFuture<Void> registerSamples(Collection<SampleMetadata> sampleMetadata,
    ProjectId projectId, String batchLabel, boolean batchIsPilot, ExperimentReference experiment)
    throws RegistrationException {
  var batchId = registerBatch(batchLabel, batchIsPilot, projectId, experiment);

  try {
    var registeredSamples = registerSamples(sampleMetadata, batchId, projectId);
    registerConfoundingVariables(registeredSamples, projectId, experiment);
    addSamplesToBatch(registeredSamples.keySet(), batchId, projectId);
  } catch (RuntimeException exception) {
    rollbackRegistration(sampleMetadata, projectId, batchId, exception);
    throw exception;
  }

  return CompletableFuture.completedFuture(null);
}

private BatchId registerBatch(String batchLabel, boolean batchIsPilot, ProjectId projectId,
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

private void registerConfoundingVariables(Map<Sample, SampleMetadata> registeredSamples,
    ProjectId projectId, ExperimentReference experiment) {
  registeredSamples.forEach((sample, metadata) ->
      confoundingVariableService.setVariableLevelsForSample(
          projectId.value(),
          experiment,
          new SampleReference(sample.sampleId().value()),
          variableLevels(metadata)));
}

private Map<VariableReference, String> variableLevels(SampleMetadata metadata) {
  return metadata.confoundingVariables()
      .entrySet()
      .stream()
      .collect(Collectors.toMap(entry -> entry.getKey().id(), Entry::getValue));
}

private void addSamplesToBatch(Set<Sample> samples, BatchId batchId, ProjectId projectId) {
  var sampleIds = samples.stream()
      .map(Sample::sampleId)
      .collect(Collectors.toSet());

  batchRegistrationService.addSamplesToBatch(sampleIds, batchId, projectId);
}

private void rollbackRegistration(Collection<SampleMetadata> sampleMetadata, ProjectId projectId,
    BatchId batchId, RuntimeException exception) {
  log.error(exception.getMessage(), exception);
  rollbackSampleRegistration(batchId);
  deletionService.deleteSamples(
      projectId,
      batchId,
      sampleMetadata.stream().map(SampleMetadata::sampleId).toList());
  deletionService.deleteBatch(projectId, batchId);
}