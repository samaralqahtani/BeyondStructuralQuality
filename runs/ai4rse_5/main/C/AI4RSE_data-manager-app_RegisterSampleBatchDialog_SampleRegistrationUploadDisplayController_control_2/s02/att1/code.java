Registration control(
    SampleUploadDisplay sampleUploadDisplay,
    ContentUploadComponent contentUploadComponent) {

  Objects.requireNonNull(sampleUploadDisplay);
  Objects.requireNonNull(contentUploadComponent);

  var changeRegistration = contentUploadComponent.addChangeListener(event -> {
    switch (event.changeType()) {
      case FILE_ADDED -> event.changedFiles().forEach(fileEntry -> {
        String fileName = fileEntry.fileName();
        sampleUploadDisplay.setDisplay(fileName, new InProgressDisplay(fileName));
        validateFile(fileName, sampleUploadDisplay, contentUploadComponent);
      });
      case FILE_REMOVED -> {
        var fileNames = event.changedFiles().stream()
            .map(FileEntry::fileName)
            .toList();

        fileNames.forEach(validatedSampleMetadata::remove);
        sampleUploadDisplay.removeDisplay(fileNames);
      }
    }
  });

  var removedRegistration = contentUploadComponent.addFileRemovedListener(
      event -> sampleUploadDisplay.removeDisplay(List.of(event.getFileName())));

  return () -> {
    changeRegistration.remove();
    removedRegistration.remove();
  };
}

private void validateFile(
    String fileName,
    SampleUploadDisplay sampleUploadDisplay,
    ContentUploadComponent contentUploadComponent) {

  contentUploadComponent.getContent(fileName).ifPresentOrElse(
      fileContent -> validateFileContent(
          fileName,
          fileContent,
          sampleUploadDisplay,
          contentUploadComponent),
      () -> showInvalidUpload(
          fileName,
          "No valid sample metadata provided.",
          sampleUploadDisplay,
          contentUploadComponent));
}

private void validateFileContent(
    String fileName,
    var fileContent,
    SampleUploadDisplay sampleUploadDisplay,
    ContentUploadComponent contentUploadComponent) {

  List<SampleInformationForNewSample> sampleInformation;

  try {
    sampleInformation = new ArrayList<>(
        extractSampleInformationForNewSamples(fileContent));
  } catch (ParsingException exception) {
    log.warn("Could not parse sample file content {}", exception.getMessage());
    showInvalidUpload(
        fileName,
        "Could not complete validation. " + exception.getMessage(),
        sampleUploadDisplay,
        contentUploadComponent);
    return;
  }

  if (sampleInformation.isEmpty()) {
    showInvalidUpload(
        fileName,
        "No valid metadata provided.",
        sampleUploadDisplay,
        contentUploadComponent);
    return;
  }

  var registrations = sampleInformation.stream()
      .distinct()
      .map(RegisterSampleBatchDialog::convertToRegistration)
      .toList();

  if (registrations.isEmpty()) {
    return;
  }

  validateRegistrations(
      fileName,
      registrations,
      sampleUploadDisplay,
      contentUploadComponent);
}

private void validateRegistrations(
    String fileName,
    List<SampleRegistrationInformation> registrations,
    SampleUploadDisplay sampleUploadDisplay,
    ContentUploadComponent contentUploadComponent) {

  var validationsByFailure = executeValidation(registrations, projectId, experimentId)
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
      .collect(java.util.stream.Collectors.partitioningBy(
          ValidationResult::containsFailures));

  var failedValidations = validationsByFailure.get(true);
  if (!failedValidations.isEmpty()) {
    showFailedValidations(
        fileName,
        failedValidations,
        sampleUploadDisplay,
        contentUploadComponent);
    validatedSampleMetadata.put(fileName, List.of());
    return;
  }

  var successfulValidations = validationsByFailure.get(false);
  if (!successfulValidations.isEmpty()) {
    runInUi(
        contentUploadComponent,
        () -> sampleUploadDisplay.setDisplay(
            fileName,
            new ValidUploadDisplay(fileName, successfulValidations.size())));
    validatedSampleMetadata.put(fileName, registrations);
  }
}

private void showFailedValidations(
    String fileName,
    List<ValidationResult> failedValidations,
    SampleUploadDisplay sampleUploadDisplay,
    ContentUploadComponent contentUploadComponent) {

  var failures = failedValidations.stream()
      .flatMap(validation -> validation.failures().stream())
      .toList();

  runInUi(
      contentUploadComponent,
      () -> sampleUploadDisplay.setDisplay(
          fileName,
          new InvalidUploadDisplay(fileName, failures)));
}

private void showInvalidUpload(
    String fileName,
    String message,
    SampleUploadDisplay sampleUploadDisplay,
    ContentUploadComponent contentUploadComponent) {

  runInUi(
      contentUploadComponent,
      () -> sampleUploadDisplay.setDisplay(
          fileName,
          new InvalidUploadDisplay(fileName, message)));
}

private void runInUi(
    ContentUploadComponent contentUploadComponent,
    Runnable action) {

  contentUploadComponent.getUI()
      .ifPresent(ui -> ui.access(action::run));
}