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

private void handleFileAdded(ChangeEvent event,
                             SampleUploadDisplay sampleUploadDisplay,
                             ContentUploadComponent contentUploadComponent,
                             Optional<ComponentUI> componentUI) {

    event.changedFiles().forEach(fileEntry -> {
        String fileName = fileEntry.fileName();
        sampleUploadDisplay.setDisplay(fileName, new InProgressDisplay(fileName));

        contentUploadComponent.getContent(fileName).ifPresentOrElse(
                fileContent -> processFileContent(fileName, fileContent, sampleUploadDisplay, componentUI),
                () -> setInvalidDisplay(componentUI, sampleUploadDisplay, fileName, "No valid sample metadata provided.")
        );
    });
}

private void processFileContent(String fileName,
                                String fileContent,
                                SampleUploadDisplay sampleUploadDisplay,
                                Optional<ComponentUI> componentUI) {

    List<SampleInformationForNewSample> sampleInfos;
    try {
        sampleInfos = new ArrayList<>(extractSampleInformationForNewSamples(fileContent));
    } catch (ParsingException parsingException) {
        log.warn("Could not parse sample file content: {}", parsingException.getMessage());
        setInvalidDisplay(componentUI, sampleUploadDisplay, fileName,
                "Could not complete validation. " + parsingException.getMessage());
        return;
    }

    if (sampleInfos.isEmpty()) {
        setInvalidDisplay(componentUI, sampleUploadDisplay, fileName, "No valid metadata provided.");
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

private void validateAndDisplayResults(String fileName,
                                       List<SampleRegistrationInformation> registrations,
                                       SampleUploadDisplay sampleUploadDisplay,
                                       Optional<ComponentUI> componentUI) {

    Stream<ValidationResponse> responseStream = executeValidation(registrations, projectId, experimentId)
            .doOnError(cause -> {
                log.error("Validation failed.", cause);
                setInvalidDisplay(componentUI, sampleUploadDisplay, fileName,
                        "Apologies, the validation failed. Please try again.");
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
        setInvalidDisplay(componentUI, sampleUploadDisplay, fileName,
                failedValidations.stream()
                        .flatMap(res -> res.failures().stream())
                        .toList());
        validatedSampleMetadata.put(fileName, List.of());
        return;
    }

    if (!successfulValidations.isEmpty()) {
        componentUI.ifPresent(ui -> ui.access(() -> sampleUploadDisplay.setDisplay(
                fileName, new ValidUploadDisplay(fileName, successfulValidations.size()))));
        validatedSampleMetadata.put(fileName, registrations);
    }
}

private void handleFileRemoved(ChangeEvent event, SampleUploadDisplay sampleUploadDisplay) {
    event.changedFiles().forEach(it -> validatedSampleMetadata.remove(it.fileName()));
    sampleUploadDisplay.removeDisplay(event.changedFiles().stream()
            .map(FileEntry::fileName)
            .toList());
}

private void setInvalidDisplay(Optional<ComponentUI> componentUI,
                               SampleUploadDisplay sampleUploadDisplay,
                               String fileName,
                               Object message) {
    componentUI.ifPresent(ui -> ui.access(() -> sampleUploadDisplay.setDisplay(
            fileName, new InvalidUploadDisplay(fileName, message))));
}