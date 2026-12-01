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
                             ContentUploadComponent contentUploadComponent, Optional<UI> componentUI) {
    event.changedFiles().forEach(fileEntry -> {
        String fileName = fileEntry.fileName();
        sampleUploadDisplay.setDisplay(fileName, new InProgressDisplay(fileName));

        contentUploadComponent.getContent(fileName).ifPresentOrElse(
            fileContent -> processFileContent(fileName, fileContent, sampleUploadDisplay, componentUI),
            () -> displayInvalidUpload(fileName, "No valid sample metadata provided.", sampleUploadDisplay, componentUI)
        );
    });
}

private void handleFileRemoved(ChangeEvent event, SampleUploadDisplay sampleUploadDisplay) {
    event.changedFiles().forEach(it -> validatedSampleMetadata.remove(it.fileName()));
    sampleUploadDisplay.removeDisplay(event.changedFiles().stream()
        .map(FileEntry::fileName)
        .toList());
}

private void processFileContent(String fileName, String fileContent, SampleUploadDisplay sampleUploadDisplay,
                                Optional<UI> componentUI) {
    List<SampleInformationForNewSample> sampleInfos;

    try {
        sampleInfos = new ArrayList<>(extractSampleInformationForNewSamples(fileContent));
    } catch (ParsingException parsingException) {
        log.warn("Could not parse sample file content: {}", parsingException.getMessage());
        displayInvalidUpload(fileName, "Could not complete validation. " + parsingException.getMessage(),
            sampleUploadDisplay, componentUI);
        return;
    }

    if (sampleInfos.isEmpty()) {
        displayInvalidUpload(fileName, "No valid metadata provided.", sampleUploadDisplay, componentUI);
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

private void validateAndDisplayResults(String fileName, List<SampleRegistrationInformation> registrations,
                                       SampleUploadDisplay sampleUploadDisplay, Optional<UI> componentUI) {
    Stream<ValidationResponse> responseStream = executeValidation(registrations, projectId, experimentId)
        .doOnError(cause -> {
            log.error("Validation failed.", cause);
            displayInvalidUpload(fileName, "Apologies, the validation failed. Please try again.",
                sampleUploadDisplay, componentUI);
        })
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

    if (!failedValidations.isEmpty()) {
        displayInvalidUpload(fileName, failedValidations.stream()
            .flatMap(res -> res.failures().stream())
            .toList(), sampleUploadDisplay, componentUI);
        validatedSampleMetadata.put(fileName, List.of());
        return;
    }

    if (!successfulValidations.isEmpty()) {
        componentUI.ifPresent(ui -> ui.access(() -> sampleUploadDisplay.setDisplay(fileName,
            new ValidUploadDisplay(fileName, successfulValidations.size()))));
        validatedSampleMetadata.put(fileName, registrations);
    }
}

private void displayInvalidUpload(String fileName, Object message, SampleUploadDisplay sampleUploadDisplay,
                                  Optional<UI> componentUI) {
    componentUI.ifPresent(ui -> ui.access(() -> sampleUploadDisplay.setDisplay(fileName,
        new InvalidUploadDisplay(fileName, message))));
}