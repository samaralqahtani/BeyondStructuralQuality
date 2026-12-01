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
        validateUploadedFile(fileName, sampleUploadDisplay, contentUploadComponent);
      });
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

private void validateUploadedFile(
    String fileName,
    SampleUploadDisplay sampleUploadDisplay,
    ContentUploadComponent contentUploadComponent) {

  contentUploadComponent.getContent(fileName).ifPresentOrElse(
      fileContent -> {
        List<SampleInformationForNewSample> sampleInformation;

        try {
          sampleInformation = new ArrayList<>(
              extractSampleInformationForNewSamples(fileContent));
        } catch (ParsingException exception) {
          log.warn("Could not parse sample file content {}", exception.getMessage());
          showInvalidUpload(
              contentUploadComponent,
              sampleUploadDisplay,
              fileName,
              "Could not complete validation. " + exception.getMessage());
          return;
        }

        if (sampleInformation.isEmpty()) {
          showInvalidUpload(
              contentUploadComponent,
              sampleUploadDisplay,
              fileName,
              "No valid metadata provided.");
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
      },
      () -> showInvalidUpload(
          contentUploadComponent,
          sampleUploadDisplay,
          fileName,
          "No valid sample metadata provided."));
}

private void validateRegistrations(
    String fileName,
    List<SampleRegistrationInformation> registrations,
    SampleUploadDisplay sampleUploadDisplay,
    ContentUploadComponent contentUploadComponent) {

  List<ValidationResult> results = executeValidation(
      registrations,
      projectId,
      experimentId)
      .doOnError(cause -> {
        log.error("Validation failed.", cause);
        showInvalidUpload(
            contentUploadComponent,
            sampleUploadDisplay,
            fileName,
            "Apologies, the validation failed. Please try again.");
      })
      .toStream()
      .map(ValidationResponse::result)
      .toList();

  List<ValidationResult> failedValidations = results.stream()
      .filter(ValidationResult::containsFailures)
      .toList();

  if (!failedValidations.isEmpty()) {
    showValidationFailures(
        contentUploadComponent,
        sampleUploadDisplay,
        fileName,
        failedValidations);
    validatedSampleMetadata.put(fileName, List.of());
    return;
  }

  if (!results.isEmpty()) {
    showValidUpload(
        contentUploadComponent,
        sampleUploadDisplay,
        fileName,
        results.size());
    validatedSampleMetadata.put(fileName, registrations);
  }
}

private void showInvalidUpload(
    ContentUploadComponent contentUploadComponent,
    SampleUploadDisplay sampleUploadDisplay,
    String fileName,
    String message) {

  contentUploadComponent.getUI().ifPresent(ui -> ui.access(
      () -> sampleUploadDisplay.setDisplay(
          fileName,
          new InvalidUploadDisplay(fileName, message))));
}

private void showValidationFailures(
    ContentUploadComponent contentUploadComponent,
    SampleUploadDisplay sampleUploadDisplay,
    String fileName,
    List<ValidationResult> failedValidations) {

  contentUploadComponent.getUI().ifPresent(ui -> ui.access(
      () -> sampleUploadDisplay.setDisplay(
          fileName,
          new InvalidUploadDisplay(
              fileName,
              failedValidations.stream()
                  .flatMap(result -> result.failures().stream())
                  .toList()))));
}

private void showValidUpload(
    ContentUploadComponent contentUploadComponent,
    SampleUploadDisplay sampleUploadDisplay,
    String fileName,
    int successfulValidationCount) {

  contentUploadComponent.getUI().ifPresent(ui -> ui.access(
      () -> sampleUploadDisplay.setDisplay(
          fileName,
          new ValidUploadDisplay(fileName, successfulValidationCount))));
}