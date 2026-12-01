public CompletableFuture<Void> updateSamples(
    Collection<SampleMetadata> sampleMetadata,
    ProjectId projectId,
    BatchId batchId,
    String batchLabel,
    boolean isPilot,
    ExperimentReference experiment) throws RegistrationException {

    Batch batch = updateBatch(batchId, batchLabel, isPilot);
    var sampleIds = extractSampleIds(sampleMetadata);
    var sampleBySampleCode = fetchSamplesByCode(sampleIds);
    var updatedSamples = updateSamples(sampleBySampleCode, sampleMetadata);

    updateSampleRepository(projectId, updatedSamples);
    updateConfoundingVariables(projectId, experiment, updatedSamples);
    registerSamplesToBatch(sampleIds, batchId, projectId);
    batchRepository.update(batch);

    return CompletableFuture.completedFuture(null);
}

private Batch updateBatch(BatchId batchId, String batchLabel, boolean isPilot) throws RegistrationException {
    Batch batch = batchRepository.find(batchId)
        .orElseThrow(() -> new RegistrationException("Batch not found."));
    batch.setLabel(batchLabel);
    batch.setPilot(isPilot);
    return batch;
}

private List<String> extractSampleIds(Collection<SampleMetadata> sampleMetadata) {
    return sampleMetadata.stream()
        .map(SampleMetadata::sampleId)
        .toList();
}

private Map<String, Sample> fetchSamplesByCode(List<String> sampleIds) {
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
        confoundingVariableService.setVariableLevelsForSample(
            projectId.value(), experiment, sampleReference, levels);
    });
}

private void registerSamplesToBatch(List<String> sampleIds, BatchId batchId, ProjectId projectId) {
    batchRegistrationService.addSamplesToBatch(sampleIds, batchId, projectId);
}