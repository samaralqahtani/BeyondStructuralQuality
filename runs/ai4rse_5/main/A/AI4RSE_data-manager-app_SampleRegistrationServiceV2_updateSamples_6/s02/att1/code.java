public CompletableFuture<Void> updateSamples(
    Collection<SampleMetadata> sampleMetadata,
    ProjectId projectId,
    BatchId batchId,
    String batchLabel,
    boolean isPilot,
    ExperimentReference experiment)
    throws RegistrationException {

  Batch batch = getBatch(batchId);
  updateBatchDetails(batch, batchLabel, isPilot);

  var sampleIds = sampleMetadata.stream()
      .map(SampleMetadata::sampleId)
      .toList();

  var samplesByCode = sampleRepository.findSamplesBySampleId(sampleIds).stream()
      .collect(Collectors.toMap(
          sample -> sample.sampleCode().code(),
          Function.identity()));

  var updatedSamples = updateSamples(samplesByCode, sampleMetadata);

  sampleRepository.updateAll(projectId, updatedSamples.keySet());
  updateConfoundingVariables(projectId, experiment, updatedSamples);
  batchRegistrationService.addSamplesToBatch(sampleIds, batchId, projectId);
  batchRepository.update(batch);

  return CompletableFuture.completedFuture(null);
}

private Batch getBatch(BatchId batchId) throws RegistrationException {
  return batchRepository.find(batchId)
      .orElseThrow(() -> new RegistrationException("Batch not found."));
}

private void updateBatchDetails(Batch batch, String label, boolean isPilot) {
  batch.setLabel(label);
  batch.setPilot(isPilot);
}

private void updateConfoundingVariables(
    ProjectId projectId,
    ExperimentReference experiment,
    Map<Sample, SampleMetadata> updatedSamples) {

  updatedSamples.forEach((sample, metadata) -> {
    Map<VariableReference, String> levels = metadata.confoundingVariables().entrySet().stream()
        .collect(Collectors.toMap(
            entry -> entry.getKey().id(),
            Entry::getValue));

    SampleReference sampleReference = new SampleReference(sample.sampleId().value());

    confoundingVariableService.setVariableLevelsForSample(
        projectId.value(),
        experiment,
        sampleReference,
        levels);
  });
}