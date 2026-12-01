public CompletableFuture<Void> updateSamples(
      Collection<SampleMetadata> sampleMetadata,
      ProjectId projectId,
      BatchId batchId,
      String batchLabel,
      boolean isPilot,
      ExperimentReference experiment)
      throws RegistrationException {

    Batch batch = batchRepository.find(batchId)
        .orElseThrow(() -> new RegistrationException("Batch not found."));
    updateBatchProperties(batch, batchLabel, isPilot);

    var sampleIds = sampleMetadata.stream()
        .map(SampleMetadata::sampleId)
        .toList();
    var samples = sampleRepository.findSamplesBySampleId(sampleIds);
    var sampleBySampleCode = samples.stream()
        .collect(Collectors.toMap(sample -> sample.sampleCode().code(), Function.identity()));
    var updatedSamples = updateSamples(sampleBySampleCode, sampleMetadata);
    sampleRepository.updateAll(projectId, updatedSamples.keySet());

    updateConfoundingVariables(projectId, experiment, updatedSamples);
    batchRegistrationService.addSamplesToBatch(sampleIds, batchId, projectId);
    batchRepository.update(batch);
    return CompletableFuture.completedFuture(null);
  }

  private void updateBatchProperties(Batch batch, String batchLabel, boolean isPilot) {
    batch.setLabel(batchLabel);
    batch.setPilot(isPilot);
  }

  private void updateConfoundingVariables(ProjectId projectId, 
                                        ExperimentReference experiment, 
                                        Map<Sample, SampleMetadata> updatedSamples) {
    for (Entry<Sample, SampleMetadata> updatedSample : updatedSamples.entrySet()) {
      Map<VariableReference, String> levels = updatedSample.getValue().confoundingVariables()
          .entrySet().stream()
          .collect(Collectors.toMap(entry -> entry.getKey().id(), Entry::getValue));

      SampleReference sampleReference = new SampleReference(
          updatedSample.getKey().sampleId().value());
      confoundingVariableService.setVariableLevelsForSample(projectId.value(), experiment,
          sampleReference, levels);
    }
  }