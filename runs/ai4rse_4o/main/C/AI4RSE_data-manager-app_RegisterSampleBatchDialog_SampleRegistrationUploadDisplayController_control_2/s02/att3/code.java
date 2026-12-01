Registration control(SampleUploadDisplay sampleUploadDisplay, ContentUploadComponent contentUploadComponent) {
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
        event -> sampleUploadDisplay.removeDisplay(List.of(event.getFileName()))
    );

    return () -> {
        changeRegistration.remove();
        removedRegistration.remove();
    };
}

private void handleFileAdded(ChangeEvent event, SampleUploadDisplay sampleUploadDisplay, ContentUploadComponent contentUploadComponent, Optional<ComponentUI> componentUI) {
    event.changedFiles().forEach(fileEntry -> {
        String fileName = fileEntry.fileName();
        sampleUploadDisplay.setDisplay(fileName, new InProgressDisplay(fileName));
        validateFile(fileName, sampleUploadDisplay, contentUploadComponent, componentUI);
    });
}

private void validateFile(String fileName, SampleUploadDisplay sampleUploadDisplay, ContentUploadComponent contentUploadComponent, Optional<ComponentUI> componentUI) {
    contentUploadComponent.getContent(fileName).ifPresentOrElse(
        fileContent -> processFileContent(fileName, fileContent, sampleUploadDisplay, componentUI),
        () -> setInvalidDisplay(fileName, sampleUploadDisplay, componentUI, "No valid sample metadata provided.")
    );
}

private void processFileContent(String fileName, String fileContent, SampleUploadDisplay sampleUploadDisplay, Optional<ComponentUI> componentUI) {
    List<SampleInformationForNewSample> sampleInfos = parseFileContent(fileName, fileContent, sampleUploadDisplay, componentUI);
    if (sampleInfos == null || sampleInfos.isEmpty()) {
        setInvalidDisplay(fileName, sampleUploadDisplay, componentUI, "No valid metadata provided.");
        return;
    }

    List<SampleRegistrationInformation> registrations = sampleInfos.stream()
        .distinct()
        .map(RegisterSampleBatchDialog::convertToRegistration)
        .toList();

    if (registrations.isEmpty()) {
        return;
    }

    validateRegistrations(fileName, registrations, sampleUploadDisplay, componentUI);
}

private List<SampleInformationForNewSample> parseFileContent(String fileName, String fileContent, SampleUploadDisplay sampleUploadDisplay, Optional<ComponentUI> componentUI) {
    try {
        return new ArrayList<>(extractSampleInformationForNewSamples(fileContent));
    } catch (ParsingException parsingException) {
        log.warn("Could not parse sample file content: " + parsingException.getMessage());
        setInvalidDisplay(fileName, sampleUploadDisplay, componentUI, "Could not complete validation. " + parsingException.getMessage());
        return null;
    }
}

private void validateRegistrations(String fileName, List<SampleRegistrationInformation> registrations, SampleUploadDisplay sampleUploadDisplay, Optional<ComponentUI> componentUI) {
    Stream<ValidationResponse> responseStream = executeValidation(registrations, projectId, experimentId)
        .doOnError(cause -> handleValidationError(fileName, sampleUploadDisplay, componentUI, cause))
        .toStream();

    List<ValidationResult> failedValidations = new ArrayList<>();
    List<ValidationResult> successfulValidations = new ArrayList<>();

    responseStream.forEach(responseResult -> {
        if (responseResult.result().containsFailures()) {
            failedValidations.add(responseResult.result());
        } else {
            successfulValidations.add(responseResult.result());
        }
    });

    handleValidationResults(fileName, registrations, failedValidations, successfulValidations, sampleUploadDisplay, componentUI);
}

private void handleValidationError(String fileName, SampleUploadDisplay sampleUploadDisplay, Optional<ComponentUI> componentUI, Throwable cause) {
    log.error("Validation failed.", cause);
    setInvalidDisplay(fileName, sampleUploadDisplay, componentUI, "Apologies, the validation failed. Please try again.");
}

private void handleValidationResults(String fileName, List<SampleRegistrationInformation> registrations, List<ValidationResult> failedValidations, List<ValidationResult> successfulValidations, SampleUploadDisplay sampleUploadDisplay, Optional<ComponentUI> componentUI) {
    if (!failedValidations.isEmpty()) {
        setInvalidDisplay(fileName, sampleUploadDisplay, componentUI, failedValidations.stream()
            .flatMap(res -> res.failures().stream())
            .toList());
        validatedSampleMetadata.put(fileName, List.of());
        return;
    }

    if (!successfulValidations.isEmpty()) {
        componentUI.ifPresent(ui -> ui.access(() -> sampleUploadDisplay.setDisplay(fileName, new ValidUploadDisplay(fileName, successfulValidations.size()))));
        validatedSampleMetadata.put(fileName, registrations);
    }
}

private void setInvalidDisplay(String fileName, SampleUploadDisplay sampleUploadDisplay, Optional<ComponentUI> componentUI, Object message) {
    componentUI.ifPresent(ui -> ui.access(() -> sampleUploadDisplay.setDisplay(fileName, new InvalidUploadDisplay(fileName, message))));
}

private void handleFileRemoved(ChangeEvent event, SampleUploadDisplay sampleUploadDisplay) {
    event.changedFiles().forEach(it -> validatedSampleMetadata.remove(it.fileName()));
    sampleUploadDisplay.removeDisplay(event.changedFiles().stream().map(FileEntry::fileName).toList());
}