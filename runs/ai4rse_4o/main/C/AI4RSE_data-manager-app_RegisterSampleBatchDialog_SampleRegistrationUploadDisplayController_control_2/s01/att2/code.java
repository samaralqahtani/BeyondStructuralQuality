Registration control(SampleUploadDisplay sampleUploadDisplay,
                     ContentUploadComponent contentUploadComponent) {

    Objects.requireNonNull(sampleUploadDisplay);
    Objects.requireNonNull(contentUploadComponent);

    var changeRegistration = contentUploadComponent.addChangeListener(event -> {
        var componentUI = contentUploadComponent.getUI();

        switch (event.changeType()) {
            case FILE_ADDED -> handleFileAdded(event, sampleUploadDisplay, contentUploadComponent, componentUI);
            case FILE_REMOVED -> handleFileRemoved(event, sampleUploadDisplay);
        }
    });

    var removedRegistration = contentUploadComponent.addFileRemovedListener(
        event -> sampleUploadDisplay.removeDisplay(List.of(event.getFileName())));

    return () -> {
        changeRegistration.remove();
        removedRegistration.remove();
    };
}

private void handleFileAdded(ChangeEvent event, SampleUploadDisplay sampleUploadDisplay,
                             ContentUploadComponent contentUploadComponent, Optional<ComponentUI> componentUI) {
    event.changedFiles().forEach(fileEntry -> {
        String fileName = fileEntry.fileName();
        sampleUploadDisplay.setDisplay(fileName, new InProgressDisplay(fileName));

        contentUploadComponent.getContent(fileName).ifPresentOrElse(
            fileContent -> processFileContent(fileName, fileContent, sampleUploadDisplay, componentUI),
            () -> displayInvalidMetadata(fileName, sampleUploadDisplay, componentUI, "No valid sample metadata provided.")
        );
    });
}

private void handleFileRemoved(ChangeEvent event, SampleUploadDisplay sampleUploadDisplay) {
    event.changedFiles().forEach(it -> validatedSampleMetadata.remove(it.fileName()));
    sampleUploadDisplay.removeDisplay(event.changedFiles().stream()
        .map(FileEntry::fileName).toList());
}

private void processFileContent(String fileName, String fileContent, SampleUploadDisplay sampleUploadDisplay,
                                Optional<ComponentUI> componentUI) {
    List<SampleInformationForNewSample> sampleInfos = parseSampleInformation(fileName, fileContent, sampleUploadDisplay, componentUI);
    if (sampleInfos == null || sampleInfos.isEmpty()) {
        return;
    }

    List<SampleRegistrationInformation> registrations = sampleInfos.stream()
        .distinct()
        .map(RegisterSampleBatchDialog::convertToRegistration)
        .toList();

    if (registrations.isEmpty()) {
        return;
    }

    validateAndDisplayResults(fileName, registrations, sampleUploadDisplay, componentUI);
}

private List<SampleInformationForNewSample> parseSampleInformation(String fileName, String fileContent,
                                                                   SampleUploadDisplay sampleUploadDisplay,
                                                                   Optional<ComponentUI> componentUI) {
    try {
        return new ArrayList<>(extractSampleInformationForNewSamples(fileContent));
    } catch (ParsingException parsingException) {
        log.warn("Could not parse sample file content " + parsingException.getMessage());
        displayInvalidMetadata(fileName, sampleUploadDisplay, componentUI,
            "Could not complete validation. " + parsingException.getMessage());
        return null;
    }
}

private void validateAndDisplayResults(String fileName, List<SampleRegistrationInformation> registrations,
                                       SampleUploadDisplay sampleUploadDisplay, Optional<ComponentUI> componentUI) {
    Stream<ValidationResponse> responseStream = executeValidation(registrations, projectId, experimentId)
        .doOnError(cause -> {
            log.error("Validation failed.", cause);
            displayInvalidMetadata(fileName, sampleUploadDisplay, componentUI,
                "Apologies, the validation failed. Please try again.");
        })
        .toStream();

    ValidationResults results = categorizeValidationResults(responseStream);

    if (!results.failedValidations.isEmpty()) {
        displayInvalidMetadata(fileName, sampleUploadDisplay, componentUI,
            results.failedValidations.stream()
                .flatMap(res -> res.failures().stream())
                .toList());
        validatedSampleMetadata.put(fileName, List.of());
        return;
    }

    if (!results.successfulValidations.isEmpty()) {
        componentUI.ifPresent(ui -> ui.access(() -> sampleUploadDisplay.setDisplay(fileName,
            new ValidUploadDisplay(fileName, results.successfulValidations.size()))));
        validatedSampleMetadata.put(fileName, registrations);
    }
}

private ValidationResults categorizeValidationResults(Stream<ValidationResponse> responseStream) {
    List<ValidationResult> failedValidations = new ArrayList<>();
    List<ValidationResult> successfulValidations = new ArrayList<>();

    responseStream.forEach(responseResult -> {
        if (responseResult.result().containsFailures()) {
            failedValidations.add(responseResult.result());
        } else {
            successfulValidations.add(responseResult.result());
        }
    });

    return new ValidationResults(failedValidations, successfulValidations);
}

private void displayInvalidMetadata(String fileName, SampleUploadDisplay sampleUploadDisplay,
                                    Optional<ComponentUI> componentUI, Object message) {
    componentUI.ifPresent(ui -> ui.access(() -> sampleUploadDisplay.setDisplay(fileName,
        new InvalidUploadDisplay(fileName, message))));
}

private static class ValidationResults {
    final List<ValidationResult> failedValidations;
    final List<ValidationResult> successfulValidations;

    ValidationResults(List<ValidationResult> failedValidations, List<ValidationResult> successfulValidations) {
        this.failedValidations = failedValidations;
        this.successfulValidations = successfulValidations;
    }
}