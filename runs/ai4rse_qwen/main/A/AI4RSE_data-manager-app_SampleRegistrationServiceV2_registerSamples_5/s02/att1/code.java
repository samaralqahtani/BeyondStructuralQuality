public CompletableFuture<Void> registerSamples(Collection<SampleMetadata> sampleMetadata,
    ProjectId projectId, String batchLabel, boolean batchIsPilot, ExperimentReference experiment)
    throws RegistrationException {
  
  BatchId batchId = createBatch(batchLabel, batchIsPilot, projectId, experiment);
  
  try {
    registerAndProcessSamples(sampleMetadata, batchId, projectId, experiment);
  } catch (RuntimeException e) {
    handleRegistrationFailure(batchId, projectId, sampleMetadata, e);
  }
  
  return CompletableFuture.completedFuture(null);
}

private BatchId createBatch(String batchLabel, boolean batchIsPilot, ProjectId projectId, 
    ExperimentReference experiment) throws RegistrationException {
  var result = batchRegistrationService.registerBatch(batchLabel, batchIsPilot, projectId,
      ExperimentId.parse(experiment.id()));
      
  if (result.isError()) {
    throw new RegistrationException("Batch registration failed");
  }
  
  return result.getValue();
}

private void registerAndProcessSamples(Collection<SampleMetadata> sampleMetadata, 
    BatchId batchId, ProjectId projectId, ExperimentReference experiment) {
  var registeredSamples = registerSamples(sampleMetadata, batchId, projectId);
  
  updateConfoundingVariables(registeredSamples, projectId, experiment);
  addSamplesToBatch(registeredSamples, batchId, projectId);
}

private void updateConfoundingVariables(Map<Sample, SampleMetadata> registeredSamples,
    ProjectId projectId, ExperimentReference experiment) {
  for (Entry<Sample, SampleMetadata> registeredSample : registeredSamples.entrySet()) {
    Map<VariableReference, String> levels = registeredSample.getValue().confoundingVariables()
        .entrySet().stream()
        .collect(Collectors.toMap(entry -> entry.getKey().id(), Entry::getValue));
        
    SampleReference sampleReference = new SampleReference(registeredSample.getKey().sampleId().value());
    confoundingVariableService.setVariableLevelsForSample(projectId.value(), experiment, sampleReference, levels);
  }
}

private void addSamplesToBatch(Map<Sample, SampleMetadata> registeredSamples, 
    BatchId batchId, ProjectId projectId) {
  Set<SampleId> sampleIds = registeredSamples.keySet().stream()
      .map(Sample::sampleId)
      .collect(Collectors.toSet());
      
  batchRegistrationService.addSamplesToBatch(sampleIds, batchId, projectId);
}

private void handleRegistrationFailure(BatchId batchId, ProjectId projectId,
    Collection<SampleMetadata> sampleMetadata, RuntimeException e) {
  log.error(e.getMessage(), e);
  rollbackSampleRegistration(batchId);
  deletionService.deleteSamples(projectId, batchId,
      sampleMetadata.stream().map(SampleMetadata::sampleId).toList());
  deletionService.deleteBatch(projectId, batchId);
  throw e;
}