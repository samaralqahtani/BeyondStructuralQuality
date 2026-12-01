Registration control(SampleUploadDisplay sampleUploadDisplay,
    ContentUploadComponent contentUploadComponent) {

  Objects.requireNonNull(sampleUploadDisplay, "sampleUploadDisplay");
  Objects.requireNonNull(contentUploadComponent, "contentUploadComponent");

  var changeRegistration = contentUploadComponent.addChangeListener(event -> {
    switch (event.changeType()) {
      case FILE_ADDED -> {
        event.changedFiles().forEach(fileEntry -> sampleUploadDisplay.setDisplay(
            fileEntry.fileName(),
            new InProgressDisplay(fileEntry.fileName())));

        event.changedFiles().forEach(fileEntry ->
            processUploadedFile(fileEntry, sampleUploadDisplay, contentUploadComponent));
      }
      case FILE_REMOVED -> {
        event.changedFiles().forEach(fileEntry ->
            validatedSampleMetadata.remove(fileEntry.fileName()));

        sampleUploadDisplay.removeDisplay(event.changedFiles().stream()
            .map(FileEntry::fileName)
            .toList());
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

private void processUploadedFile(FileEntry fileEntry,
    SampleUploadDisplay sampleUploadDisplay,
    ContentUploadComponent contentUploadComponent) {

  String fileName = fileEntry.fileName();
  var fileContent = contentUploadComponent.getContent(fileName);

  if (fileContent.isEmpty()) {
    showInvalidUpload(
        fileName,
        "No valid sample metadata provided.",
        sampleUploadDisplay,
        contentUploadComponent);
    return;
  }

  List<SampleInformationForNewSample> sampleInformation;
  try {
    sampleInformation = new ArrayList<>(
        extractSampleInformationForNewSamples(fileContent.orElseThrow()));
  } catch (ParsingException exception) {
    log.warn("Could not parse sample file content " + exception.getMessage());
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

  List<SampleRegistrationInformation> registrations = sampleInformation.stream()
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
}

private void validateRegistrations(String fileName,
    List<SampleRegistrationInformation> registrations,
    SampleUploadDisplay sampleUploadDisplay,
    ContentUploadComponent contentUploadComponent) {

  List<ValidationResult> failedValidations = new ArrayList<>();
  List<ValidationResult> successfulValidations = new ArrayList<>();

  executeValidation(registrations, projectId, experimentId)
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
      .forEach(result -> {
        if (result.containsFailures()) {
          failedValidations.add(result);
        } else {
          successfulValidations.add(result);
        }
      });

  if (!failedValidations.isEmpty()) {
    var failures = failedValidations.stream()
        .flatMap(result -> result.failures().stream())
        .toList();

    accessUi(contentUploadComponent, () -> sampleUploadDisplay.setDisplay(
        fileName,
        new InvalidUploadDisplay(fileName, failures)));

    validatedSampleMetadata.put(fileName, List.of());
    return;
  }

  if (!successfulValidations.isEmpty()) {
    accessUi(contentUploadComponent, () -> sampleUploadDisplay.setDisplay(
        fileName,
        new ValidUploadDisplay(fileName, successfulValidations.size())));

    validatedSampleMetadata.put(fileName, registrations);
  }
}

private void showInvalidUpload(String fileName,
    String message,
    SampleUploadDisplay sampleUploadDisplay,
    ContentUploadComponent contentUploadComponent) {

  accessUi(contentUploadComponent, () -> sampleUploadDisplay.setDisplay(
      fileName,
      new InvalidUploadDisplay(fileName, message)));
}

private void accessUi(ContentUploadComponent contentUploadComponent, Runnable action) {
  contentUploadComponent.getUI().ifPresent(ui -> ui.access(action));
}