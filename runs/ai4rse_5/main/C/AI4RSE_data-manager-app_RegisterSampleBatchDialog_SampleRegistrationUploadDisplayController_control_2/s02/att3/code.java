Registration control(
    SampleUploadDisplay sampleUploadDisplay,
    ContentUploadComponent contentUploadComponent) {

  Objects.requireNonNull(sampleUploadDisplay);
  Objects.requireNonNull(contentUploadComponent);

  class UploadHandler {

    void validateFile(
        String fileName,
        java.util.function.Consumer<Runnable> runInUi) {

      contentUploadComponent.getContent(fileName).ifPresentOrElse(
          fileContent -> validateContent(fileName, fileContent, runInUi),
          () -> showInvalid(
              fileName,
              "No valid sample metadata provided.",
              runInUi));
    }

    void validateContent(
        String fileName,
        String fileContent,
        java.util.function.Consumer<Runnable> runInUi) {

      List<SampleInformationForNewSample> sampleInformation;
      try {
        sampleInformation = new ArrayList<>(
            extractSampleInformationForNewSamples(fileContent));
      } catch (ParsingException exception) {
        log.warn("Could not parse sample file content " + exception.getMessage());
        showInvalid(
            fileName,
            "Could not complete validation. " + exception.getMessage(),
            runInUi);
        return;
      }

      if (sampleInformation.isEmpty()) {
        showInvalid(fileName, "No valid metadata provided.", runInUi);
        return;
      }

      List<SampleRegistrationInformation> registrations = sampleInformation.stream()
          .distinct()
          .map(RegisterSampleBatchDialog::convertToRegistration)
          .toList();

      if (!registrations.isEmpty()) {
        validateRegistrations(fileName, registrations, runInUi);
      }
    }

    void validateRegistrations(
        String fileName,
        List<SampleRegistrationInformation> registrations,
        java.util.function.Consumer<Runnable> runInUi) {

      List<ValidationResult> failedValidations = new ArrayList<>();
      List<ValidationResult> successfulValidations = new ArrayList<>();

      executeValidation(registrations, projectId, experimentId)
          .doOnError(cause -> {
            log.error("Validation failed.", cause);
            showInvalid(
                fileName,
                "Apologies, the validation failed. Please try again.",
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
        showValidationFailures(fileName, failedValidations, runInUi);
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

    void showValidationFailures(
        String fileName,
        List<ValidationResult> failedValidations,
        java.util.function.Consumer<Runnable> runInUi) {

      var failures = failedValidations.stream()
          .flatMap(result -> result.failures().stream())
          .toList();

      runInUi.accept(() -> sampleUploadDisplay.setDisplay(
          fileName,
          new InvalidUploadDisplay(fileName, failures)));
    }

    void showInvalid(
        String fileName,
        String message,
        java.util.function.Consumer<Runnable> runInUi) {

      runInUi.accept(() -> sampleUploadDisplay.setDisplay(
          fileName,
          new InvalidUploadDisplay(fileName, message)));
    }
  }

  var uploadHandler = new UploadHandler();

  var changeRegistration = contentUploadComponent.addChangeListener(event -> {
    var componentUI = contentUploadComponent.getUI();
    java.util.function.Consumer<Runnable> runInUi =
        action -> componentUI.ifPresent(ui -> ui.access(action));

    switch (event.changeType()) {
      case FILE_ADDED -> {
        event.changedFiles().forEach(fileEntry -> {
          String fileName = fileEntry.fileName();
          sampleUploadDisplay.setDisplay(
              fileName,
              new InProgressDisplay(fileName));
        });

        event.changedFiles().forEach(fileEntry ->
            uploadHandler.validateFile(fileEntry.fileName(), runInUi));
      }
      case FILE_REMOVED -> {
        List<String> fileNames = event.changedFiles().stream()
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