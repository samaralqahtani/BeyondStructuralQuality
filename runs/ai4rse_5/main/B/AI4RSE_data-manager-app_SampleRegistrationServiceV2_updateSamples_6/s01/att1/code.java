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

  List<SampleId> sampleIds = sampleMetadata.stream()
      .map(SampleMetadata::sampleId)
      .toList();

  Map<String, Sample> samplesByCode = sampleRepository.findSamplesBySampleId(sampleIds).stream()
      .collect(Collectors.toMap(
          sample -> sample.sampleCode().code(),
          Function.identity()));

  Map<Sample, SampleMetadata> updatedSamples =
      updateSamples(samplesByCode, sampleMetadata);

  sampleRepository.updateAll(projectId, updatedSamples.keySet());

  updatedSamples.forEach((sample, metadata) -> {
    Map<VariableReference, String> variableLevels = metadata.confoundingVariables()
        .entrySet()
        .stream()
        .collect(Collectors.toMap(
            entry -> entry.getKey().id(),
            Entry::getValue));

    var sampleReference = new SampleReference(sample.sampleId().value());
    confoundingVariableService.setVariableLevelsForSample(
        projectId.value(),
        experiment,
        sampleReference,
        variableLevels);
  });

  batchRegistrationService.addSamplesToBatch(sampleIds, batchId, projectId);
  batchRepository.update(batch);

  return CompletableFuture.completedFuture(null);
}