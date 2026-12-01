public CompletableFuture<Void> updateSamples(
      Collection<SampleMetadata> sampleMetadata,
      ProjectId projectId,
      BatchId batchId,
      String batchLabel,
      boolean isPilot,
      ExperimentReference experiment)
      throws RegistrationException {

    Batch batch = prepareBatch(batchId, batchLabel, isPilot);
    Map<Sample, SampleMetadata> updatedSamples = performSampleUpdates(sampleMetadata);
    
    sampleRepository.updateAll(projectId, updatedSamples.keySet());
    updateConfoundingVariables(projectId, experiment, updatedSamples);
    
    completeBatchUpdate(sampleMetadata, batchId, projectId, batch);
    
    return CompletableFuture.completedFuture(null);
  }

  private Batch prepareBatch(BatchId batchId, String batchLabel, boolean isPilot) 
      throws RegistrationException {
    Batch batch = batchRepository.find(batchId)
        .orElseThrow(() -> new RegistrationException("Batch not found."));
    batch.setLabel(batchLabel);
    batch.setPilot(isPilot);
    return batch;
  }

  private Map<Sample, SampleMetadata> performSampleUpdates(Collection<SampleMetadata> sampleMetadata) 
      throws RegistrationException {
    Map<String, Sample> sampleBySampleCode = findExistingSamples(sampleMetadata);
    return updateSamples(sampleBySampleCode, sampleMetadata);
  }

  private Map<String, Sample> findExistingSamples(Collection<SampleMetadata> sampleMetadata) {
    List<SampleId> sampleIds = sampleMetadata.stream()
        .map(SampleMetadata::sampleId)
        .toList();
    Collection<Sample> samples = sampleRepository.findSamplesBySampleId(sampleIds);
    return samples.stream()
        .collect(Collectors.toMap(sample -> sample.sampleCode().code(), Function.identity()));
  }

  private void updateConfoundingVariables(ProjectId projectId, 
                                         ExperimentReference experiment, 
                                         Map<Sample, SampleMetadata> updatedSamples) {
    updatedSamples.forEach((sample, metadata) -> {
      Map<VariableReference, String> levels = metadata.confoundingVariables();
      SampleReference sampleReference = new SampleReference(sample.sampleId().value());
      confoundingVariableService.setVariableLevelsForSample(
          projectId.value(), experiment, sampleReference, levels);
    });
  }

  private void completeBatchUpdate(Collection<SampleMetadata> sampleMetadata,
                                  BatchId batchId, 
                                  ProjectId projectId, 
                                  Batch batch) {
    List<SampleId> sampleIds = sampleMetadata.stream()
        .map(SampleMetadata::sampleId)
        .toList();
    batchRegistrationService.addSamplesToBatch(sampleIds, batchId, projectId);
    batchRepository.update(batch);
  }