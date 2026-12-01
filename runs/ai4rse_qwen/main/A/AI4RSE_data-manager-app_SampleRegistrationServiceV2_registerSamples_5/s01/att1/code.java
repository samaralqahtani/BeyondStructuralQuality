public CompletableFuture<Void> registerSamples(Collection<SampleMetadata> sampleMetadata,
    ProjectId projectId, String batchLabel, boolean batchIsPilot, ExperimentReference experiment)
    throws RegistrationException {
  
  BatchId batchId = registerBatch(batchLabel, batchIsPilot, projectId, experiment);
  
  try {
    Map<Sample, SampleMetadata> registeredSamples = registerSamples(sampleMetadata, batchId, projectId);
    setConfoundingVariables(registeredSamples, projectId, experiment);
    addSamplesToBatch(registeredSamples.keySet(), batchId, projectId);
  } catch (RuntimeException e) {
    handleRegistrationFailure(e, projectId, batchId, sampleMetadata);
  }
  
  return CompletableFuture.completedFuture(null);
}

private BatchId registerBatch(String batchLabel, boolean batchIsPilot, ProjectId projectId, 
    ExperimentReference experiment) throws RegistrationException {
  var result = batchRegistrationService.registerBatch(batchLabel, batchIsPilot, projectId,
      ExperimentId.parse(experiment.id()));
  if (result.isError()) {
    throw new RegistrationException("Batch registration failed");
  }
  return result.getValue();
}

private void setConfoundingVariables(Map<Sample, SampleMetadata> registeredSamples, 
    ProjectId projectId, ExperimentReference experiment) {
  for (Entry<Sample, SampleMetadata> registeredSample : registeredSamples.entrySet()) {
    Map<VariableReference, String> levels = registeredSample.getValue().confoundingVariables()
        .entrySet().stream()
        .collect(Collectors.toMap(entry -> entry.getKey().id(), Entry::getValue));
    SampleReference sampleReference = new SampleReference(
        registeredSample.getKey().sampleId().value());
    confoundingVariableService.setVariableLevelsForSample(projectId.value(),
        experiment,
        sampleReference, levels);
  }
}

private void addSamplesToBatch(Set<Sample> samples, BatchId batchId, ProjectId projectId) {
  Set<SampleId> sampleIds = samples.stream().map(Sample::sampleId).collect(Collectors.toSet());
  batchRegistrationService.addSamplesToBatch(sampleIds, batchId, projectId);
}

private void handleRegistrationFailure(RuntimeException e, ProjectId projectId, BatchId batchId,
    Collection<SampleMetadata> sampleMetadata) {
  log.error(e.getMessage(), e);
  rollbackSampleRegistration(batchId);
  deletionService.deleteSamples(projectId, batchId,
      sampleMetadata.stream().map(SampleMetadata::sampleId).toList());
  deletionService.deleteBatch(projectId, batchId);
  throw e;
}