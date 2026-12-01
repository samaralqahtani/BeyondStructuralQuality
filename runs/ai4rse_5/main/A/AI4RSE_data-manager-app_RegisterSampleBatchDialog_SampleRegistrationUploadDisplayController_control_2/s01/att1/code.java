Registration control(
    SampleUploadDisplay sampleUploadDisplay,
    ContentUploadComponent contentUploadComponent) {

  Objects.requireNonNull(sampleUploadDisplay);
  Objects.requireNonNull(contentUploadComponent);

  var changeRegistration = contentUploadComponent.addChangeListener(event -> {
    switch (event.changeType()) {
      case FILE_ADDED ->
          handleAddedFiles(event.changedFiles(), sampleUploadDisplay, contentUploadComponent);
      case FILE_REMOVED ->
          handleRemovedFiles(event.changedFiles(), sampleUploadDisplay);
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
    SampleUploadDisplay display,
    ContentUploadComponent uploadComponent) {

  files.forEach(file -> display.setDisplay(
      file.fileName(),
      new InProgressDisplay(file.fileName())));

  files.forEach(file -> validateFile(file, display, uploadComponent));
}

private void validateFile(
    FileEntry file,
    SampleUploadDisplay display,
    ContentUploadComponent uploadComponent) {

  String fileName = file.fileName();

  uploadComponent.getContent(fileName).ifPresentOrElse(
      content -> validateContent(fileName, content, display, uploadComponent),
      () -> showInvalid(
          fileName,
          "No valid sample metadata provided.",
          display,
          uploadComponent));
}

private void validateContent(
    String fileName,
    byte[] content,
    SampleUploadDisplay display,
    ContentUploadComponent uploadComponent) {

  List<SampleInformationForNewSample> sampleInformation;

  try {
    sampleInformation = new ArrayList<>(
        extractSampleInformationForNewSamples(content));
  } catch (ParsingException exception) {
    log.warn("Could not parse sample file content {}", exception.getMessage());
    showInvalid(
        fileName,
        "Could not complete validation. " + exception.getMessage(),
        display,
        uploadComponent);
    return;
  }

  if (sampleInformation.isEmpty()) {
    showInvalid(fileName, "No valid metadata provided.", display, uploadComponent);
    return;
  }

  List<SampleRegistrationInformation> registrations = sampleInformation.stream()
      .distinct()
      .map(RegisterSampleBatchDialog::convertToRegistration)
      .toList();

  if (registrations.isEmpty()) {
    return;
  }

  processValidationResults(
      fileName,
      registrations,
      executeValidation(registrations, projectId, experimentId)
          .doOnError(cause -> handleValidationError(
              fileName,
              cause,
              display,
              uploadComponent))
          .toStream(),
      display,
      uploadComponent);
}

private void processValidationResults(
    String fileName,
    List<SampleRegistrationInformation> registrations,
    Stream<ValidationResponse> responses,
    SampleUploadDisplay display,
    ContentUploadComponent uploadComponent) {

  List<ValidationResult> results = responses
      .map(ValidationResponse::result)
      .toList();

  List<ValidationResult> failedValidations = results.stream()
      .filter(ValidationResult::containsFailures)
      .toList();

  if (!failedValidations.isEmpty()) {
    showValidationFailures(
        fileName,
        failedValidations,
        display,
        uploadComponent);
    validatedSampleMetadata.put(fileName, List.of());
    return;
  }

  if (!results.isEmpty()) {
    accessUi(uploadComponent, () -> display.setDisplay(
        fileName,
        new ValidUploadDisplay(fileName, results.size())));
    validatedSampleMetadata.put(fileName, registrations);
  }
}

private void showValidationFailures(
    String fileName,
    List<ValidationResult> failures,
    SampleUploadDisplay display,
    ContentUploadComponent uploadComponent) {

  var failureDetails = failures.stream()
      .flatMap(result -> result.failures().stream())
      .toList();

  accessUi(uploadComponent, () -> display.setDisplay(
      fileName,
      new InvalidUploadDisplay(fileName, failureDetails)));
}

private void handleValidationError(
    String fileName,
    Throwable cause,
    SampleUploadDisplay display,
    ContentUploadComponent uploadComponent) {

  log.error("Validation failed.", cause);
  showInvalid(
      fileName,
      "Apologies, the validation failed. Please try again.",
      display,
      uploadComponent);
}

private void showInvalid(
    String fileName,
    String message,
    SampleUploadDisplay display,
    ContentUploadComponent uploadComponent) {

  accessUi(uploadComponent, () -> display.setDisplay(
      fileName,
      new InvalidUploadDisplay(fileName, message)));
}

private void accessUi(ContentUploadComponent uploadComponent, Runnable action) {
  uploadComponent.getUI().ifPresent(ui -> ui.access(action));
}

private void handleRemovedFiles(
    Collection<FileEntry> files,
    SampleUploadDisplay display) {

  List<String> fileNames = files.stream()
      .map(FileEntry::fileName)
      .toList();

  fileNames.forEach(validatedSampleMetadata::remove);
  display.removeDisplay(fileNames);
}