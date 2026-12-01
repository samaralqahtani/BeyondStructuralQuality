Registration control(
    SampleUploadDisplay sampleUploadDisplay,
    ContentUploadComponent contentUploadComponent) {

  Objects.requireNonNull(sampleUploadDisplay);
  Objects.requireNonNull(contentUploadComponent);

  var changeRegistration = contentUploadComponent.addChangeListener(event -> {
    switch (event.changeType()) {
      case FILE_ADDED -> handleAddedFiles(
          event.changedFiles(), sampleUploadDisplay, contentUploadComponent);
      case FILE_REMOVED -> handleRemovedFiles(event.changedFiles(), sampleUploadDisplay);
    }
  });

  var removedRegistration = contentUploadComponent.addFileRemovedListener(
      event -> sampleUploadDisplay.removeDisplay(List.of(event.getFileName())));

  return () -> {
    changeRegistration.remove();
    removedRegistration.remove();
  };
}

private void handleAddedFiles(
    Collection<FileEntry> files,
    SampleUploadDisplay sampleUploadDisplay,
    ContentUploadComponent contentUploadComponent) {

  files.forEach(file -> sampleUploadDisplay.setDisplay(
      file.fileName(), new InProgressDisplay(file.fileName())));

  files.forEach(file -> validateFile(
      file.fileName(), sampleUploadDisplay, contentUploadComponent));
}

private void handleRemovedFiles(
    Collection<FileEntry> files,
    SampleUploadDisplay sampleUploadDisplay) {

  files.forEach(file -> validatedSampleMetadata.remove(file.fileName()));
  sampleUploadDisplay.removeDisplay(files.stream().map(FileEntry::fileName).toList());
}

private void validateFile(
    String fileName,
    SampleUploadDisplay sampleUploadDisplay,
    ContentUploadComponent contentUploadComponent) {

  contentUploadComponent.getContent(fileName).ifPresentOrElse(
      fileContent -> {
        List<SampleInformationForNewSample> sampleInfos;

        try {
          sampleInfos = new ArrayList<>(
              extractSampleInformationForNewSamples(fileContent));
        } catch (ParsingException exception) {
          log.warn("Could not parse sample file content " + exception.getMessage());
          showInvalidUpload(
              fileName,
              "Could not complete validation. " + exception.getMessage(),
              sampleUploadDisplay,
              contentUploadComponent);
          return;
        }

        if (sampleInfos.isEmpty()) {
          showInvalidUpload(
              fileName,
              "No valid metadata provided.",
              sampleUploadDisplay,
              contentUploadComponent);
          return;
        }

        var registrations = sampleInfos.stream()
            .distinct()
            .map(RegisterSampleBatchDialog::convertToRegistration)
            .toList();

        if (!registrations.isEmpty()) {
          validateRegistrations(
              fileName,
              registrations,
              sampleUploadDisplay,
              contentUploadComponent);
        }
      },
      () -> showInvalidUpload(
          fileName,
          "No valid sample metadata provided.",
          sampleUploadDisplay,
          contentUploadComponent));
}

private void validateRegistrations(
    String fileName,
    List<SampleRegistrationInformation> registrations,
    SampleUploadDisplay sampleUploadDisplay,
    ContentUploadComponent contentUploadComponent) {

  List<ValidationResult> validationResults = executeValidation(
      registrations, projectId, experimentId)
      .doOnError(cause -> {
        log.error("Validation failed.", cause);
        showInvalidUpload(
            fileName,
            "Apologies, the validation failed. Please try again.",
            sampleUploadDisplay,
            contentUploadComponent);
      })
      .toStream()
      .map(ValidationResponse::result)
      .toList();

  var failedValidations = validationResults.stream()
      .filter(ValidationResult::containsFailures)
      .toList();

  if (!failedValidations.isEmpty()) {
    var failures = failedValidations.stream()
        .flatMap(result -> result.failures().stream())
        .toList();

    accessUi(contentUploadComponent, () -> sampleUploadDisplay.setDisplay(
        fileName, new InvalidUploadDisplay(fileName, failures)));
    validatedSampleMetadata.put(fileName, List.of());
    return;
  }

  int successfulValidationCount = validationResults.size();
  if (successfulValidationCount > 0) {
    accessUi(contentUploadComponent, () -> sampleUploadDisplay.setDisplay(
        fileName, new ValidUploadDisplay(fileName, successfulValidationCount)));
    validatedSampleMetadata.put(fileName, registrations);
  }
}

private void showInvalidUpload(
    String fileName,
    String message,
    SampleUploadDisplay sampleUploadDisplay,
    ContentUploadComponent contentUploadComponent) {

  accessUi(contentUploadComponent, () -> sampleUploadDisplay.setDisplay(
      fileName, new InvalidUploadDisplay(fileName, message)));
}

private void accessUi(
    ContentUploadComponent contentUploadComponent,
    Runnable action) {

  contentUploadComponent.getUI().ifPresent(ui -> ui.access(action));
}