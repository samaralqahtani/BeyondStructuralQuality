public CompletableFuture<Void> updateSamples(
    Collection<SampleMetadata> sampleMetadata,
    ProjectId projectId,
    BatchId batchId,
    String batchLabel,
    boolean isPilot,
    ExperimentReference experiment)
    throws RegistrationException {

  Batch batch = findAndConfigureBatch(batchId, batchLabel, isPilot);
  
  var samplesToUpdate = prepareSamplesForUpdate(sampleMetadata);
  sampleRepository.updateAll(projectId, samplesToUpdate.keySet());
  
  updateConfoundingVariables(samplesToUpdate, projectId, experiment);
  
  var sampleIds = extractSampleIds(sampleMetadata);
  batchRegistrationService.addSamplesToBatch(sampleIds, batchId, projectId);
  batchRepository.update(batch);
  
  return CompletableFuture.completedFuture(null);
}

private Batch findAndConfigureBatch(BatchId batchId, String batchLabel, boolean isPilot) 
    throws RegistrationException {
  Batch batch = batchRepository.find(batchId)
      .orElseThrow(() -> new RegistrationException("Batch not found."));
  batch.setLabel(batchLabel);
  batch.setPilot(isPilot);
  return batch;
}

private List<SampleId> extractSampleIds(Collection<SampleMetadata> sampleMetadata) {
  return sampleMetadata.stream()
      .map(SampleMetadata::sampleId)
      .toList();
}

private Map<Sample, SampleMetadata> prepareSamplesForUpdate(Collection<SampleMetadata> sampleMetadata) {
  var sampleIds = extractSampleIds(sampleMetadata);
  var samples = sampleRepository.findSamplesBySampleId(sampleIds);
  var sampleBySampleCode = samples.stream()
      .collect(Collectors.toMap(sample -> sample.sampleCode().code(), Function.identity()));
  return updateSamples(sampleBySampleCode, sampleMetadata);
}

private void updateConfoundingVariables(Map<Sample, SampleMetadata> samplesToUpdate, 
                                       ProjectId projectId, 
                                       ExperimentReference experiment) {
  for (Entry<Sample, SampleMetadata> updatedSample : samplesToUpdate.entrySet()) {
    Map<VariableReference, String> levels = updatedSample.getValue().confoundingVariables()
        .entrySet().stream()
        .collect(Collectors.toMap(entry -> entry.getKey().id(), Entry::getValue));

    SampleReference sampleReference = new SampleReference(updatedSample.getKey().sampleId().value());
    confoundingVariableService.setVariableLevelsForSample(projectId.value(), experiment,
        sampleReference, levels);
  }
}