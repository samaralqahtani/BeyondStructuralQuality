Registration control(
    SampleUploadDisplay sampleUploadDisplay,
    ContentUploadComponent contentUploadComponent) {

  Objects.requireNonNull(sampleUploadDisplay);
  Objects.requireNonNull(contentUploadComponent);

  var changeRegistration = contentUploadComponent.addChangeListener(event -> {
    var changedFiles = event.changedFiles();
    var componentUI = contentUploadComponent.getUI();

    switch (event.changeType()) {
      case FILE_ADDED -> {
        changedFiles.forEach(file -> {
          var fileName = file.fileName();
          sampleUploadDisplay.setDisplay(fileName, new InProgressDisplay(fileName));
        });

        changedFiles.forEach(file -> {
          var fileName = file.fileName();
          java.util.function.Consumer<Runnable> accessUi =
              action -> componentUI.ifPresent(ui -> ui.access(action));

          contentUploadComponent.getContent(fileName).ifPresentOrElse(fileContent -> {
            final List<SampleInformationForNewSample> sampleInformation;
            try {
              sampleInformation = new ArrayList<>(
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

            if (sampleInformation.isEmpty()) {
              accessUi.accept(() -> sampleUploadDisplay.setDisplay(
                  fileName,
                  new InvalidUploadDisplay(fileName, "No valid metadata provided.")));
              return;
            }

            var registrations = sampleInformation.stream()
                .distinct()
                .map(RegisterSampleBatchDialog::convertToRegistration)
                .toList();

            if (registrations.isEmpty()) {
              return;
            }

            var validationResults = executeValidation(
                registrations, projectId, experimentId)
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

            var failedValidations = validationResults.stream()
                .filter(ValidationResult::containsFailures)
                .toList();

            if (!failedValidations.isEmpty()) {
              var failures = failedValidations.stream()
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
        });
      }

      case FILE_REMOVED -> {
        changedFiles.forEach(
            file -> validatedSampleMetadata.remove(file.fileName()));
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