public CompletableFuture<Void> registerSamples(Collection<SampleMetadata> sampleMetadata,
    ProjectId projectId, String batchLabel, boolean batchIsPilot, ExperimentReference experiment)
    throws RegistrationException {
  
  ValidationResultWithPayload<BatchId> batchResult = batchRegistrationService.registerBatch(
      batchLabel, batchIsPilot, projectId, ExperimentId.parse(experiment.id()));
      
  if (batchResult.isError()) {
    throw new RegistrationException("Batch registration failed");
  }
  
  BatchId batchId = batchResult.getValue();
  
  try {
    processSampleRegistration(sampleMetadata, projectId, experiment, batchId);
  } catch (RuntimeException e) {
    handleRegistrationFailure(sampleMetadata, projectId, batchId, e);
    throw e;
  }
  
  return CompletableFuture.completedFuture(null);
}

private void processSampleRegistration(Collection<SampleMetadata> sampleMetadata,
    ProjectId projectId, ExperimentReference experiment, BatchId batchId) 
    throws RegistrationException {
    
  Map<Sample, SampleMetadata> registeredSamples = registerSamples(sampleMetadata, batchId, projectId);
  
  updateConfoundingVariables(registeredSamples, projectId, experiment);
  
  Set<SampleId> sampleIds = registeredSamples.keySet().stream()
      .map(Sample::sampleId)
      .collect(Collectors.toSet());
      
  batchRegistrationService.addSamplesToBatch(sampleIds, batchId, projectId);
}

private void updateConfoundingVariables(Map<Sample, SampleMetadata> registeredSamples,
    ProjectId projectId, ExperimentReference experiment) {
    
  for (Entry<Sample, SampleMetadata> registeredSample : registeredSamples.entrySet()) {
    Map<VariableReference, String> levels = registeredSample.getValue().confoundingVariables()
        .entrySet().stream()
        .collect(Collectors.toMap(entry -> entry.getKey().id(), Entry::getValue));
        
    SampleReference sampleReference = new SampleReference(registeredSample.getKey().sampleId().value());
    
    confoundingVariableService.setVariableLevelsForSample(projectId.value(), experiment,
        sampleReference, levels);
  }
}

private void handleRegistrationFailure(Collection<SampleMetadata> sampleMetadata,
    ProjectId projectId, BatchId batchId, RuntimeException e) {
    
  log.error(e.getMessage(), e);
  rollbackSampleRegistration(batchId);
  
  deletionService.deleteSamples(projectId, batchId,
      sampleMetadata.stream().map(SampleMetadata::sampleId).toList());
  deletionService.deleteBatch(projectId, batchId);
}