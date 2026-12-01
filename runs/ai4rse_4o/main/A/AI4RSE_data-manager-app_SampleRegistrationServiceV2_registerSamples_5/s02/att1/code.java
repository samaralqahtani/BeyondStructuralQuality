public CompletableFuture<Void> registerSamples(Collection<SampleMetadata> sampleMetadata,
    ProjectId projectId, String batchLabel, boolean batchIsPilot, ExperimentReference experiment)
    throws RegistrationException {

  var batchId = registerBatch(batchLabel, batchIsPilot, projectId, experiment);

  try {
    var registeredSamples = registerAndProcessSamples(sampleMetadata, batchId, projectId, experiment);
    addSamplesToBatch(registeredSamples, batchId, projectId);
  } catch (RuntimeException e) {
    handleRegistrationFailure(e, batchId, projectId, sampleMetadata);
    throw e;
  }

  return CompletableFuture.completedFuture(null);
}

private BatchId registerBatch(String batchLabel, boolean batchIsPilot, ProjectId projectId, ExperimentReference experiment)
    throws RegistrationException {
  var result = batchRegistrationService.registerBatch(batchLabel, batchIsPilot, projectId,
      ExperimentId.parse(experiment.id()));
  if (result.isError()) {
    throw new RegistrationException("Batch registration failed");
  }
  return result.getValue();
}

private Map<Sample, SampleMetadata> registerAndProcessSamples(Collection<SampleMetadata> sampleMetadata, 
    BatchId batchId, ProjectId projectId, ExperimentReference experiment) {
  var registeredSamples = registerSamples(sampleMetadata, batchId, projectId);
  registeredSamples.forEach((sample, metadata) -> processSampleConfoundingVariables(sample, metadata, projectId, experiment));
  return registeredSamples;
}

private void processSampleConfoundingVariables(Sample sample, SampleMetadata metadata, 
    ProjectId projectId, ExperimentReference experiment) {
  Map<VariableReference, String> levels = metadata.confoundingVariables()
      .entrySet().stream()
      .collect(Collectors.toMap(entry -> entry.getKey().id(), Entry::getValue));
  SampleReference sampleReference = new SampleReference(sample.sampleId().value());
  confoundingVariableService.setVariableLevelsForSample(projectId.value(), experiment, sampleReference, levels);
}

private void addSamplesToBatch(Map<Sample, SampleMetadata> registeredSamples, BatchId batchId, ProjectId projectId) {
  Set<SampleId> sampleIds = registeredSamples.keySet().stream()
      .map(Sample::sampleId)
      .collect(Collectors.toSet());
  batchRegistrationService.addSamplesToBatch(sampleIds, batchId, projectId);
}

private void handleRegistrationFailure(RuntimeException e, BatchId batchId, ProjectId projectId, 
    Collection<SampleMetadata> sampleMetadata) {
  log.error(e.getMessage(), e);
  rollbackSampleRegistration(batchId);
  deletionService.deleteSamples(projectId, batchId,
      sampleMetadata.stream().map(SampleMetadata::sampleId).toList());
  deletionService.deleteBatch(projectId, batchId);
}