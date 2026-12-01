public CompletableFuture<Void> updateSamples(
      Collection<SampleMetadata> sampleMetadata,
      ProjectId projectId,
      BatchId batchId,
      String batchLabel,
      boolean isPilot,
      ExperimentReference experiment)
      throws RegistrationException {

    Batch batch = updateBatch(batchId, batchLabel, isPilot);
    Map<String, Sample> sampleBySampleCode = fetchSamplesByCode(sampleMetadata);
    Map<Sample, SampleMetadata> updatedSamples = updateSamples(sampleBySampleCode, sampleMetadata);

    updateSampleRepository(projectId, updatedSamples);
    updateConfoundingVariables(projectId, experiment, updatedSamples);
    updateBatchWithSamples(batch, sampleMetadata, batchId, projectId);

    return CompletableFuture.completedFuture(null);
  }

  private Batch updateBatch(BatchId batchId, String batchLabel, boolean isPilot) throws RegistrationException {
    Batch batch = batchRepository.find(batchId)
        .orElseThrow(() -> new RegistrationException("Batch not found."));
    batch.setLabel(batchLabel);
    batch.setPilot(isPilot);
    return batch;
  }

  private Map<String, Sample> fetchSamplesByCode(Collection<SampleMetadata> sampleMetadata) {
    var sampleIds = sampleMetadata.stream()
        .map(SampleMetadata::sampleId)
        .toList();
    var samples = sampleRepository.findSamplesBySampleId(sampleIds);
    return samples.stream()
        .collect(Collectors.toMap(sample -> sample.sampleCode().code(), Function.identity()));
  }

  private void updateSampleRepository(ProjectId projectId, Map<Sample, SampleMetadata> updatedSamples) {
    sampleRepository.updateAll(projectId, updatedSamples.keySet());
  }

  private void updateConfoundingVariables(ProjectId projectId, ExperimentReference experiment, 
                                          Map<Sample, SampleMetadata> updatedSamples) {
    updatedSamples.forEach((sample, metadata) -> {
      Map<VariableReference, String> levels = metadata.confoundingVariables()
          .entrySet().stream()
          .collect(Collectors.toMap(entry -> entry.getKey().id(), Entry::getValue));

      SampleReference sampleReference = new SampleReference(sample.sampleId().value());
      confoundingVariableService.setVariableLevelsForSample(projectId.value(), experiment, sampleReference, levels);
    });
  }

  private void updateBatchWithSamples(Batch batch, Collection<SampleMetadata> sampleMetadata, 
                                      BatchId batchId, ProjectId projectId) {
    var sampleIds = sampleMetadata.stream()
        .map(SampleMetadata::sampleId)
        .toList();
    batchRegistrationService.addSamplesToBatch(sampleIds, batchId, projectId);
    batchRepository.update(batch);
  }