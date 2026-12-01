Registration control(
    SampleUploadDisplay sampleUploadDisplay,
    ContentUploadComponent contentUploadComponent) {

  Objects.requireNonNull(sampleUploadDisplay);
  Objects.requireNonNull(contentUploadComponent);

  var changeRegistration = contentUploadComponent.addChangeListener(event -> {
    var changedFiles = event.changedFiles();
    var componentUI = contentUploadComponent.getUI();

    java.util.function.Consumer<Runnable> accessUi =
        action -> componentUI.ifPresent(ui -> ui.access(action));

    java.util.function.Consumer<FileEntry> validateFile = fileEntry -> {
      String fileName = fileEntry.fileName();

      contentUploadComponent.getContent(fileName).ifPresentOrElse(fileContent -> {
        List<SampleInformationForNewSample> sampleInfos;

        try {
          sampleInfos = new ArrayList<>(
              extractSampleInformationForNewSamples(fileContent));
        } catch (ParsingException exception) {
          log.warn("Could not parse sample file content " + exception.getMessage());
          accessUi.accept(() -> sampleUploadDisplay.setDisplay(
              fileName,
              new InvalidUploadDisplay(
                  fileName,
                  "Could not complete validation. " + exception.getMessage())));
          return;
        }

        if (sampleInfos.isEmpty()) {
          accessUi.accept(() -> sampleUploadDisplay.setDisplay(
              fileName,
              new InvalidUploadDisplay(fileName, "No valid metadata provided.")));
          return;
        }

        List<SampleRegistrationInformation> registrations = sampleInfos.stream()
            .distinct()
            .map(RegisterSampleBatchDialog::convertToRegistration)
            .toList();

        if (registrations.isEmpty()) {
          return;
        }

        List<ValidationResult> validationResults = executeValidation(
            registrations,
            projectId,
            experimentId)
            .doOnError(cause -> {
              log.error("Validation failed.", cause);
              accessUi.accept(() -> sampleUploadDisplay.setDisplay(
                  fileName,
                  new InvalidUploadDisplay(
                      fileName,
                      "Apologies, the validation failed. Please try again.")));
            })
            .toStream()
            .map(ValidationResponse::result)
            .toList();

        List<ValidationResult> failedValidations = validationResults.stream()
            .filter(ValidationResult::containsFailures)
            .toList();

        if (!failedValidations.isEmpty()) {
          List<?> failures = failedValidations.stream()
              .flatMap(result -> result.failures().stream())
              .toList();

          accessUi.accept(() -> sampleUploadDisplay.setDisplay(
              fileName,
              new InvalidUploadDisplay(fileName, failures)));
          validatedSampleMetadata.put(fileName, List.of());
          return;
        }

        if (!validationResults.isEmpty()) {
          accessUi.accept(() -> sampleUploadDisplay.setDisplay(
              fileName,
              new ValidUploadDisplay(fileName, validationResults.size())));
          validatedSampleMetadata.put(fileName, registrations);
        }
      }, () -> accessUi.accept(() -> sampleUploadDisplay.setDisplay(
          fileName,
          new InvalidUploadDisplay(
              fileName,
              "No valid sample metadata provided."))));
    };

    switch (event.changeType()) {
      case FILE_ADDED -> {
        changedFiles.forEach(fileEntry -> {
          String fileName = fileEntry.fileName();
          sampleUploadDisplay.setDisplay(
              fileName,
              new InProgressDisplay(fileName));
        });
        changedFiles.forEach(validateFile);
      }
      case FILE_REMOVED -> {
        changedFiles.forEach(
            fileEntry -> validatedSampleMetadata.remove(fileEntry.fileName()));
        sampleUploadDisplay.removeDisplay(
            changedFiles.stream().map(FileEntry::fileName).toList());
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