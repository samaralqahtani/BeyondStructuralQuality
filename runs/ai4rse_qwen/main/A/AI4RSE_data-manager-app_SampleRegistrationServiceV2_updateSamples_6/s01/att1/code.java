public CompletableFuture<Void> updateSamples(
    Collection<SampleMetadata> sampleMetadata,
    ProjectId projectId,
    BatchId batchId,
    String batchLabel,
    boolean isPilot,
    ExperimentReference experiment)
    throws RegistrationException {

  Batch batch = findAndPrepareBatch(batchId, batchLabel, isPilot);
  Map<String, Sample> sampleBySampleCode = findSamplesByMetadata(sampleMetadata);
  
  var updatedSamples = updateSamples(sampleBySampleCode, sampleMetadata);
  sampleRepository.updateAll(projectId, updatedSamples.keySet());
  
  updateConfoundingVariables(projectId, experiment, updatedSamples);
  batchRegistrationService.addSamplesToBatch(getSampleIds(sampleMetadata), batchId, projectId);
  batchRepository.update(batch);
  
  return CompletableFuture.completedFuture(null);
}

private Batch findAndPrepareBatch(BatchId batchId, String batchLabel, boolean isPilot) 
    throws RegistrationException {
  Batch batch = batchRepository.find(batchId)
      .orElseThrow(() -> new RegistrationException("Batch not found."));
  batch.setLabel(batchLabel);
  batch.setPilot(isPilot);
  return batch;
}

private Map<String, Sample> findSamplesByMetadata(Collection<SampleMetadata> sampleMetadata) {
  var sampleIds = getSampleIds(sampleMetadata);
  var samples = sampleRepository.findSamplesBySampleId(sampleIds);
  return samples.stream()
      .collect(Collectors.toMap(sample -> sample.sampleCode().code(), Function.identity()));
}

private List<SampleId> getSampleIds(Collection<SampleMetadata> sampleMetadata) {
  return sampleMetadata.stream()
      .map(SampleMetadata::sampleId)
      .toList();
}

private void updateConfoundingVariables(ProjectId projectId, ExperimentReference experiment,
    Map<Sample, SampleMetadata> updatedSamples) {
  for (Entry<Sample, SampleMetadata> updatedSample : updatedSamples.entrySet()) {
    Map<VariableReference, String> levels = updatedSample.getValue().confoundingVariables()
        .entrySet().stream()
        .collect(Collectors.toMap(entry -> entry.getKey().id(), Entry::getValue));

    SampleReference sampleReference = new SampleReference(updatedSample.getKey().sampleId().value());
    confoundingVariableService.setVariableLevelsForSample(projectId.value(), experiment,
        sampleReference, levels);
  }
}