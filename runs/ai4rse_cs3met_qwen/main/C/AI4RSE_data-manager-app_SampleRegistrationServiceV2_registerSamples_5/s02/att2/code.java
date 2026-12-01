public CompletableFuture<Void> registerSamples(Collection<SampleMetadata> sampleMetadata,
    ProjectId projectId, String batchLabel, boolean batchIsPilot, ExperimentReference experiment)
    throws RegistrationException {
  
  BatchId batchId = registerBatch(batchLabel, batchIsPilot, projectId, experiment);
  
  try {
    processSampleRegistration(sampleMetadata, projectId, experiment, batchId);
  } catch (RuntimeException e) {
    handleRegistrationFailure(projectId, batchId, sampleMetadata, e);
    throw e;
  }
  
  return CompletableFuture.completedFuture(null);
}

private BatchId registerBatch(String batchLabel, boolean batchIsPilot, 
    ProjectId projectId, ExperimentReference experiment) throws RegistrationException {
  ValidationResultWithPayload<BatchId> batchResult = batchRegistrationService.registerBatch(
      batchLabel, batchIsPilot, projectId, ExperimentId.parse(experiment.id()));
      
  if (batchResult.isError()) {
    throw new RegistrationException("Batch registration failed");
  }
  
  return batchResult.getValue();
}

private void processSampleRegistration(Collection<SampleMetadata> sampleMetadata,
    ProjectId projectId, ExperimentReference experiment, BatchId batchId) throws RegistrationException {
  Map<Sample, SampleMetadata> registeredSamples = registerSamples(sampleMetadata, batchId, projectId);
  updateConfoundingVariables(projectId, experiment, registeredSamples);
  associateSamplesWithBatch(registeredSamples.keySet(), batchId, projectId);
}

private void updateConfoundingVariables(ProjectId projectId, ExperimentReference experiment,
    Map<Sample, SampleMetadata> registeredSamples) {
  registeredSamples.entrySet().stream()
      .map(this::createVariableUpdateRequest)
      .forEach(request -> confoundingVariableService.setVariableLevelsForSample(
          projectId.value(), experiment, request.sampleReference(), request.levels()));
}

private VariableUpdateRequest createVariableUpdateRequest(
    Entry<Sample, SampleMetadata> entry) {
  Map<VariableReference, String> levels = entry.getValue().confoundingVariables()
      .entrySet().stream()
      .collect(Collectors.toMap(entry2 -> entry2.getKey().id(), Entry::getValue));
      
  SampleReference sampleReference = new SampleReference(entry.getKey().sampleId().value());
  return new VariableUpdateRequest(sampleReference, levels);
}

private void associateSamplesWithBatch(Set<Sample> samples, BatchId batchId, ProjectId projectId) {
  Set<SampleId> sampleIds = samples.stream().map(Sample::sampleId).collect(Collectors.toSet());
  batchRegistrationService.addSamplesToBatch(sampleIds, batchId, projectId);
}

private void handleRegistrationFailure(ProjectId projectId, BatchId batchId,
    Collection<SampleMetadata> sampleMetadata, RuntimeException e) {
  log.error(e.getMessage(), e);
  rollbackSampleRegistration(batchId);
  
  deletionService.deleteSamples(projectId, batchId,
      sampleMetadata.stream().map(SampleMetadata::sampleId).toList());
  deletionService.deleteBatch(projectId, batchId);
}

private record VariableUpdateRequest(SampleReference sampleReference, 
    Map<VariableReference, String> levels) {}