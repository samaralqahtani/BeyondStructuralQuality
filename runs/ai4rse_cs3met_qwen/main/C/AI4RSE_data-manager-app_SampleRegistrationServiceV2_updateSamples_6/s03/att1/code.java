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
    batch.setLabel(batchLabel);
    batch.setPilot(isPilot);

    Map<String, Sample> sampleBySampleCode = findExistingSamples(sampleMetadata);
    Map<Sample, SampleMetadata> updatedSamples = updateSamples(sampleBySampleCode, sampleMetadata);
    
    sampleRepository.updateAll(projectId, updatedSamples.keySet());
    updateConfoundingVariables(projectId, experiment, updatedSamples);
    
    List<SampleId> sampleIds = sampleMetadata.stream()
        .map(SampleMetadata::sampleId)
        .toList();
    batchRegistrationService.addSamplesToBatch(sampleIds, batchId, projectId);
    batchRepository.update(batch);
    
    return CompletableFuture.completedFuture(null);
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
    for (Entry<Sample, SampleMetadata> updatedSample : updatedSamples.entrySet()) {
      Map<VariableReference, String> levels = updatedSample.getValue().confoundingVariables()
          .entrySet().stream()
          .collect(Collectors.toMap(Entry::getKey, Entry::getValue));
      
      SampleReference sampleReference = new SampleReference(
          updatedSample.getKey().sampleId().value());
      confoundingVariableService.setVariableLevelsForSample(projectId.value(), experiment,
          sampleReference, levels);
    }
  }