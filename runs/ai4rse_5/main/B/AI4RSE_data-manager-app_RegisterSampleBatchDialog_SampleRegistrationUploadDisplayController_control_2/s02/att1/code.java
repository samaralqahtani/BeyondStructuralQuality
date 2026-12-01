Registration control(SampleUploadDisplay sampleUploadDisplay,
    ContentUploadComponent contentUploadComponent) {

  Objects.requireNonNull(sampleUploadDisplay);
  Objects.requireNonNull(contentUploadComponent);

  var changeRegistration = contentUploadComponent.addChangeListener(event -> {
    switch (event.changeType()) {
      case FILE_ADDED -> {
        event.changedFiles().forEach(file -> sampleUploadDisplay.setDisplay(
            file.fileName(), new InProgressDisplay(file.fileName())));

        event.changedFiles().forEach(file -> processUploadedFile(
            file, sampleUploadDisplay, contentUploadComponent));
      }
      case FILE_REMOVED -> removeFiles(event.changedFiles(), sampleUploadDisplay);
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
  var componentUI = contentUploadComponent.getUI();
  java.util.function.Consumer<Runnable> updateUi =
      update -> componentUI.ifPresent(ui -> ui.access(update::run));

  contentUploadComponent.getContent(fileName).ifPresentOrElse(
      fileContent -> validateFileContent(
          fileName, fileContent, sampleUploadDisplay, updateUi),
      () -> updateUi.accept(() -> sampleUploadDisplay.setDisplay(
          fileName,
          new InvalidUploadDisplay(fileName, "No valid sample metadata provided."))));
}

private void validateFileContent(String fileName,
    String fileContent,
    SampleUploadDisplay sampleUploadDisplay,
    java.util.function.Consumer<Runnable> updateUi) {

  List<SampleInformationForNewSample> sampleInfos;
  try {
    sampleInfos = new ArrayList<>(extractSampleInformationForNewSamples(fileContent));
  } catch (ParsingException exception) {
    log.warn("Could not parse sample file content " + exception.getMessage());
    updateUi.accept(() -> sampleUploadDisplay.setDisplay(
        fileName,
        new InvalidUploadDisplay(
            fileName, "Could not complete validation. " + exception.getMessage())));
    return;
  }

  if (sampleInfos.isEmpty()) {
    updateUi.accept(() -> sampleUploadDisplay.setDisplay(
        fileName,
        new InvalidUploadDisplay(fileName, "No valid metadata provided.")));
    return;
  }

  List<SampleRegistrationInformation> registrations = sampleInfos.stream()
      .distinct()
      .map(RegisterSampleBatchDialog::convertToRegistration)
      .toList();

  if (!registrations.isEmpty()) {
    validateRegistrations(fileName, registrations, sampleUploadDisplay, updateUi);
  }
}

private void validateRegistrations(String fileName,
    List<SampleRegistrationInformation> registrations,
    SampleUploadDisplay sampleUploadDisplay,
    java.util.function.Consumer<Runnable> updateUi) {

  Stream<ValidationResponse> responses = executeValidation(
      registrations, projectId, experimentId)
      .doOnError(cause -> {
        log.error("Validation failed.", cause);
        updateUi.accept(() -> sampleUploadDisplay.setDisplay(
            fileName,
            new InvalidUploadDisplay(
                fileName, "Apologies, the validation failed. Please try again.")));
      })
      .toStream();

  List<ValidationResult> failedValidations = new ArrayList<>();
  List<ValidationResult> successfulValidations = new ArrayList<>();

  responses.map(ValidationResponse::result).forEach(result -> {
    if (result.containsFailures()) {
      failedValidations.add(result);
    } else {
      successfulValidations.add(result);
    }
  });

  if (!failedValidations.isEmpty()) {
    displayFailedValidations(
        fileName, failedValidations, sampleUploadDisplay, updateUi);
    validatedSampleMetadata.put(fileName, List.of());
    return;
  }

  if (!successfulValidations.isEmpty()) {
    updateUi.accept(() -> sampleUploadDisplay.setDisplay(
        fileName,
        new ValidUploadDisplay(fileName, successfulValidations.size())));
    validatedSampleMetadata.put(fileName, registrations);
  }
}

private void displayFailedValidations(String fileName,
    List<ValidationResult> failedValidations,
    SampleUploadDisplay sampleUploadDisplay,
    java.util.function.Consumer<Runnable> updateUi) {

  var failures = failedValidations.stream()
      .flatMap(result -> result.failures().stream())
      .toList();

  updateUi.accept(() -> sampleUploadDisplay.setDisplay(
      fileName,
      new InvalidUploadDisplay(fileName, failures)));
}

private void removeFiles(List<FileEntry> files,
    SampleUploadDisplay sampleUploadDisplay) {

  files.forEach(file -> validatedSampleMetadata.remove(file.fileName()));
  sampleUploadDisplay.removeDisplay(
      files.stream().map(FileEntry::fileName).toList());
}