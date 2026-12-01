public CompletableFuture<Void> registerSamples(Collection<SampleMetadata> sampleMetadata,
    ProjectId projectId, String batchLabel, boolean batchIsPilot, ExperimentReference experiment)
    throws RegistrationException {
  
  BatchId batchId = registerBatch(batchLabel, batchIsPilot, projectId, experiment);
  
  try {
    processSampleRegistration(sampleMetadata, projectId, batchId, experiment);
  } catch (RuntimeException e) {
    handleRegistrationFailure(projectId, batchId, sampleMetadata, e);
    throw e;
  }
  
  return CompletableFuture.completedFuture(null);
}

private BatchId registerBatch(String batchLabel, boolean batchIsPilot, 
    ProjectId projectId, ExperimentReference experiment) throws RegistrationException {
  
  ValidationResultWithPayload<BatchId> batchResult = batchRegistrationService
      .registerBatch(batchLabel, batchIsPilot, projectId, ExperimentId.parse(experiment.id()));
  
  if (batchResult.isError()) {
    throw new RegistrationException("Batch registration failed");
  }
  
  return batchResult.getValue();
}

private void processSampleRegistration(Collection<SampleMetadata> sampleMetadata,
    ProjectId projectId, BatchId batchId, ExperimentReference experiment) {
  
  Map<Sample, SampleMetadata> registeredSamples = registerSamples(sampleMetadata, batchId, projectId);
  updateConfoundingVariables(registeredSamples, projectId, experiment);
  addSamplesToBatch(registeredSamples, batchId, projectId);
}

private void updateConfoundingVariables(Map<Sample, SampleMetadata> registeredSamples,
    ProjectId projectId, ExperimentReference experiment) {
  
  registeredSamples.forEach((sample, metadata) -> {
    Map<VariableReference, String> levels = extractVariableLevels(metadata);
    SampleReference sampleReference = new SampleReference(sample.sampleId().value());
    confoundingVariableService.setVariableLevelsForSample(
        projectId.value(), experiment, sampleReference, levels);
  });
}

private Map<VariableReference, String> extractVariableLevels(SampleMetadata metadata) {
  return metadata.confoundingVariables().entrySet().stream()
      .collect(Collectors.toMap(entry -> entry.getKey().id(), Entry::getValue));
}

private void addSamplesToBatch(Map<Sample, SampleMetadata> registeredSamples, 
    BatchId batchId, ProjectId projectId) {
  
  Set<SampleId> sampleIds = registeredSamples.keySet().stream()
      .map(Sample::sampleId)
      .collect(Collectors.toSet());
  
  batchRegistrationService.addSamplesToBatch(sampleIds, batchId, projectId);
}

private void handleRegistrationFailure(ProjectId projectId, BatchId batchId,
    Collection<SampleMetadata> sampleMetadata, RuntimeException e) {
  
  log.error(e.getMessage(), e);
  rollbackSampleRegistration(batchId);
  
  List<String> sampleIds = sampleMetadata.stream()
      .map(SampleMetadata::sampleId)
      .toList();
      
  deletionService.deleteSamples(projectId, batchId, sampleIds);
  deletionService.deleteBatch(projectId, batchId);
}