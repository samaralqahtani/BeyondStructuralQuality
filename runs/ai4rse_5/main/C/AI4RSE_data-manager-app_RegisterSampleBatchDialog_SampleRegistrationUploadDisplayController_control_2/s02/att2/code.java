Registration control(
    SampleUploadDisplay sampleUploadDisplay,
    ContentUploadComponent contentUploadComponent) {

  Objects.requireNonNull(sampleUploadDisplay);
  Objects.requireNonNull(contentUploadComponent);

  var changeRegistration = contentUploadComponent.addChangeListener(event -> {
    var componentUI = contentUploadComponent.getUI();
    java.util.function.Consumer<Runnable> runInUi =
        action -> componentUI.ifPresent(ui -> ui.access(action));

    switch (event.changeType()) {
      case FILE_ADDED -> event.changedFiles().forEach(fileEntry -> {
        String fileName = fileEntry.fileName();
        sampleUploadDisplay.setDisplay(
            fileName,
            new InProgressDisplay(fileName));
        validateFile(
            fileName,
            sampleUploadDisplay,
            contentUploadComponent,
            runInUi);
      });
      case FILE_REMOVED -> removeFiles(
          event.changedFiles().stream()
              .map(FileEntry::fileName)
              .toList(),
          sampleUploadDisplay);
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
    ContentUploadComponent contentUploadComponent,
    java.util.function.Consumer<Runnable> runInUi) {

  contentUploadComponent.getContent(fileName).ifPresentOrElse(fileContent -> {
    List<SampleInformationForNewSample> sampleInformation;

    try {
      sampleInformation = new ArrayList<>(
          extractSampleInformationForNewSamples(fileContent));
    } catch (ParsingException exception) {
      log.warn("Could not parse sample file content " + exception.getMessage());
      showInvalidUpload(
          fileName,
          "Could not complete validation. " + exception.getMessage(),
          sampleUploadDisplay,
          runInUi);
      return;
    }

    if (sampleInformation.isEmpty()) {
      showInvalidUpload(
          fileName,
          "No valid metadata provided.",
          sampleUploadDisplay,
          runInUi);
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
          runInUi);
    }
  }, () -> showInvalidUpload(
      fileName,
      "No valid sample metadata provided.",
      sampleUploadDisplay,
      runInUi));
}

private void validateRegistrations(
    String fileName,
    List<SampleRegistrationInformation> registrations,
    SampleUploadDisplay sampleUploadDisplay,
    java.util.function.Consumer<Runnable> runInUi) {

  List<ValidationResult> failedValidations = new ArrayList<>();
  List<ValidationResult> successfulValidations = new ArrayList<>();

  executeValidation(registrations, projectId, experimentId)
      .doOnError(cause -> {
        log.error("Validation failed.", cause);
        showInvalidUpload(
            fileName,
            "Apologies, the validation failed. Please try again.",
            sampleUploadDisplay,
            runInUi);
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
    showFailedValidations(
        fileName,
        failedValidations,
        sampleUploadDisplay,
        runInUi);
    validatedSampleMetadata.put(fileName, List.of());
    return;
  }

  if (!successfulValidations.isEmpty()) {
    runInUi.accept(() -> sampleUploadDisplay.setDisplay(
        fileName,
        new ValidUploadDisplay(fileName, successfulValidations.size())));
    validatedSampleMetadata.put(fileName, registrations);
  }
}

private void showFailedValidations(
    String fileName,
    List<ValidationResult> failedValidations,
    SampleUploadDisplay sampleUploadDisplay,
    java.util.function.Consumer<Runnable> runInUi) {

  var failures = failedValidations.stream()
      .flatMap(result -> result.failures().stream())
      .toList();

  runInUi.accept(() -> sampleUploadDisplay.setDisplay(
      fileName,
      new InvalidUploadDisplay(fileName, failures)));
}

private void showInvalidUpload(
    String fileName,
    String message,
    SampleUploadDisplay sampleUploadDisplay,
    java.util.function.Consumer<Runnable> runInUi) {

  runInUi.accept(() -> sampleUploadDisplay.setDisplay(
      fileName,
      new InvalidUploadDisplay(fileName, message)));
}

private void removeFiles(
    List<String> fileNames,
    SampleUploadDisplay sampleUploadDisplay) {

  fileNames.forEach(validatedSampleMetadata::remove);
  sampleUploadDisplay.removeDisplay(fileNames);
}