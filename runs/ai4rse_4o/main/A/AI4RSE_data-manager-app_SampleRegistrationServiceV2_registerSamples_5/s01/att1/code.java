public CompletableFuture<Void> registerSamples(Collection<SampleMetadata> sampleMetadata,
    ProjectId projectId, String batchLabel, boolean batchIsPilot, ExperimentReference experiment)
    throws RegistrationException {

    var batchId = registerBatch(batchLabel, batchIsPilot, projectId, experiment);
    try {
        var registeredSamples = registerSamples(sampleMetadata, batchId, projectId);
        processRegisteredSamples(registeredSamples, projectId, experiment);
        addSamplesToBatch(registeredSamples, batchId, projectId);
    } catch (RuntimeException e) {
        handleRegistrationFailure(e, batchId, projectId, sampleMetadata);
        throw e;
    }
    return CompletableFuture.completedFuture(null);
}

private BatchId registerBatch(String batchLabel, boolean batchIsPilot, ProjectId projectId, ExperimentReference experiment)
    throws RegistrationException {
    var result = batchRegistrationService.registerBatch(batchLabel, batchIsPilot, projectId,
        ExperimentId.parse(experiment.id()));
    if (result.isError()) {
        throw new RegistrationException("Batch registration failed");
    }
    return result.getValue();
}

private void processRegisteredSamples(Map<Sample, SampleMetadata> registeredSamples, ProjectId projectId, ExperimentReference experiment) {
    for (Entry<Sample, SampleMetadata> registeredSample : registeredSamples.entrySet()) {
        Map<VariableReference, String> levels = extractVariableLevels(registeredSample.getValue());
        SampleReference sampleReference = new SampleReference(registeredSample.getKey().sampleId().value());
        confoundingVariableService.setVariableLevelsForSample(projectId.value(), experiment, sampleReference, levels);
    }
}

private Map<VariableReference, String> extractVariableLevels(SampleMetadata sampleMetadata) {
    return sampleMetadata.confoundingVariables()
        .entrySet().stream()
        .collect(Collectors.toMap(entry -> entry.getKey().id(), Entry::getValue));
}

private void addSamplesToBatch(Map<Sample, SampleMetadata> registeredSamples, BatchId batchId, ProjectId projectId) {
    Set<SampleId> sampleIds = registeredSamples.keySet().stream()
        .map(Sample::sampleId)
        .collect(Collectors.toSet());
    batchRegistrationService.addSamplesToBatch(sampleIds, batchId, projectId);
}

private void handleRegistrationFailure(RuntimeException e, BatchId batchId, ProjectId projectId, Collection<SampleMetadata> sampleMetadata) {
    log.error(e.getMessage(), e);
    rollbackSampleRegistration(batchId);
    deletionService.deleteSamples(projectId, batchId, sampleMetadata.stream()
        .map(SampleMetadata::sampleId)
        .toList());
    deletionService.deleteBatch(projectId, batchId);
}