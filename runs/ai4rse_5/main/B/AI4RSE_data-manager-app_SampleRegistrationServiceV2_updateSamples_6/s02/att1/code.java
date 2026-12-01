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
  updateBatchDetails(batch, batchLabel, isPilot);

  List<SampleId> sampleIds = sampleMetadata.stream()
      .map(SampleMetadata::sampleId)
      .toList();

  Map<String, Sample> samplesByCode = sampleRepository.findSamplesBySampleId(sampleIds).stream()
      .collect(Collectors.toMap(
          sample -> sample.sampleCode().code(),
          Function.identity()));

  Map<Sample, SampleMetadata> updatedSamples = updateSamples(samplesByCode, sampleMetadata);

  sampleRepository.updateAll(projectId, updatedSamples.keySet());
  updateConfoundingVariables(projectId, experiment, updatedSamples);
  batchRegistrationService.addSamplesToBatch(sampleIds, batchId, projectId);
  batchRepository.update(batch);

  return CompletableFuture.completedFuture(null);
}

private void updateBatchDetails(Batch batch, String label, boolean isPilot) {
  batch.setLabel(label);
  batch.setPilot(isPilot);
}

private void updateConfoundingVariables(
    ProjectId projectId,
    ExperimentReference experiment,
    Map<Sample, SampleMetadata> updatedSamples) {

  updatedSamples.forEach((sample, metadata) ->
      confoundingVariableService.setVariableLevelsForSample(
          projectId.value(),
          experiment,
          new SampleReference(sample.sampleId().value()),
          toVariableLevels(metadata)));
}

private Map<VariableReference, String> toVariableLevels(SampleMetadata metadata) {
  return metadata.confoundingVariables().entrySet().stream()
      .collect(Collectors.toMap(
          entry -> entry.getKey().id(),
          Map.Entry::getValue));
}