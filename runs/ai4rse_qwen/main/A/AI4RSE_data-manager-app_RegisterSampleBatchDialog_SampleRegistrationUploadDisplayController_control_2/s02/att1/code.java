Registration control(SampleUploadDisplay sampleUploadDisplay,
        ContentUploadComponent contentUploadComponent) {

      Objects.requireNonNull(sampleUploadDisplay);
      Objects.requireNonNull(contentUploadComponent);
      
      var changeRegistration = contentUploadComponent.addChangeListener(event -> {
        switch (event.changeType()) {
          case FILE_ADDED -> handleFileAdded(event, sampleUploadDisplay, contentUploadComponent);
          case FILE_REMOVED -> handleFileRemoved(event, sampleUploadDisplay);
        }
      });

      var removedRegistration = contentUploadComponent.addFileRemovedListener(
          event -> sampleUploadDisplay.removeDisplay(List.of(event.getFileName())));

      return () -> {
        changeRegistration.remove();
        removedRegistration.remove();
      };
    }

    private void handleFileAdded(ChangeEvent event, SampleUploadDisplay sampleUploadDisplay,
        ContentUploadComponent contentUploadComponent) {
      var componentUI = contentUploadComponent.getUI();
      
      // Display validation started
      event.changedFiles().forEach(it -> sampleUploadDisplay.setDisplay(it.fileName(),
          new InProgressDisplay(it.fileName())));

      // Validate each file
      event.changedFiles().forEach(fileEntry -> 
          validateFile(fileEntry, sampleUploadDisplay, componentUI));
    }

    private void handleFileRemoved(ChangeEvent event, SampleUploadDisplay sampleUploadDisplay) {
      event.changedFiles().forEach(it -> validatedSampleMetadata.remove(it.fileName()));
      sampleUploadDisplay.removeDisplay(event.changedFiles().stream()
          .map(FileEntry::fileName)
          .toList());
    }

    private void validateFile(FileEntry fileEntry, SampleUploadDisplay sampleUploadDisplay,
        Optional<UI> componentUI) {
      String fileName = fileEntry.fileName();
      contentUploadComponent.getContent(fileName).ifPresentOrElse(
          fileContent -> processFileContent(fileName, fileContent, sampleUploadDisplay, componentUI),
          () -> handleMissingFileContent(fileName, sampleUploadDisplay, componentUI)
      );
    }

    private void processFileContent(String fileName, String fileContent,
        SampleUploadDisplay sampleUploadDisplay, Optional<UI> componentUI) {
      
      List<SampleInformationForNewSample> sampleInfos;
      try {
        sampleInfos = new ArrayList<>(extractSampleInformationForNewSamples(fileContent));
      } catch (ParsingException parsingException) {
        handleParsingException(fileName, parsingException, sampleUploadDisplay, componentUI);
        return;
      }

      if (sampleInfos.isEmpty()) {
        handleEmptySampleInfo(fileName, sampleUploadDisplay, componentUI);
        return;
      }

      processValidSampleInfo(fileName, sampleInfos, sampleUploadDisplay, componentUI);
    }

    private void handleParsingException(String fileName, ParsingException parsingException,
        SampleUploadDisplay sampleUploadDisplay, Optional<UI> componentUI) {
      log.warn("Could not parse sample file content " + parsingException.getMessage());
      componentUI.ifPresent(ui -> ui.access(() -> sampleUploadDisplay.setDisplay(fileName,
          new InvalidUploadDisplay(fileName,
              "Could not complete validation. " + parsingException.getMessage()))));
    }

    private void handleEmptySampleInfo(String fileName, SampleUploadDisplay sampleUploadDisplay,
        Optional<UI> componentUI) {
      componentUI.ifPresent(ui -> ui.access(() -> sampleUploadDisplay.setDisplay(
          fileName,
          new InvalidUploadDisplay(fileName, "No valid metadata provided."))));
    }

    private void processValidSampleInfo(String fileName,
        List<SampleInformationForNewSample> sampleInfos, SampleUploadDisplay sampleUploadDisplay,
        Optional<UI> componentUI) {
      
      List<SampleRegistrationInformation> registrations = sampleInfos.stream()
          .distinct()
          .map(RegisterSampleBatchDialog::convertToRegistration)
          .toList();

      if (registrations.isEmpty()) {
        return;
      }

      validateRegistrations(fileName, registrations, sampleUploadDisplay, componentUI);
    }

    private void validateRegistrations(String fileName,
        List<SampleRegistrationInformation> registrations, SampleUploadDisplay sampleUploadDisplay,
        Optional<UI> componentUI) {
      
      Stream<ValidationResponse> responseStream = executeValidation(registrations, projectId, experimentId)
          .doOnError(cause -> handleValidationException(fileName, cause, sampleUploadDisplay, componentUI))
          .toStream();

      List<ValidationResult> failedValidations = new ArrayList<>();
      List<ValidationResult> successfulValidations = new ArrayList<>();

      responseStream.forEach(responseResult -> {
        if (responseResult.result().containsFailures()) {
          failedValidations.add(responseResult.result());
        } else {
          successfulValidations.add(responseResult.result());
        }
      });

      if (!failedValidations.isEmpty()) {
        handleFailedValidations(fileName, failedValidations, sampleUploadDisplay, componentUI);
        return;
      }

      if (!successfulValidations.isEmpty()) {
        handleSuccessfulValidations(fileName, successfulValidations, registrations, 
            sampleUploadDisplay, componentUI);
      }
    }

    private void handleValidationException(String fileName, Throwable cause,
        SampleUploadDisplay sampleUploadDisplay, Optional<UI> componentUI) {
      log.error("Validation failed.", cause);
      InvalidUploadDisplay invalidUploadDisplay = new InvalidUploadDisplay(
          fileName,
          "Apologies, the validation failed. Please try again.");
      componentUI.ifPresent(ui -> ui.access(
          () -> sampleUploadDisplay.setDisplay(fileName, invalidUploadDisplay)));
    }

    private void handleFailedValidations(String fileName,
        List<ValidationResult> failedValidations, SampleUploadDisplay sampleUploadDisplay,
        Optional<UI> componentUI) {
      componentUI.ifPresent(ui -> ui.access(
          () -> sampleUploadDisplay.setDisplay(fileName,
              new InvalidUploadDisplay(
                  fileName,
                  failedValidations.stream()
                      .flatMap(res -> res.failures().stream())
                      .toList()))));
      validatedSampleMetadata.put(fileName, List.of());
    }

    private void handleSuccessfulValidations(String fileName,
        List<ValidationResult> successfulValidations, List<SampleRegistrationInformation> registrations,
        SampleUploadDisplay sampleUploadDisplay, Optional<UI> componentUI) {
      componentUI.ifPresent(ui -> ui.access(() -> sampleUploadDisplay
          .setDisplay(fileName, new ValidUploadDisplay(fileName,
              successfulValidations.size()))));
      validatedSampleMetadata.put(fileName, registrations);
    }

    private void handleMissingFileContent(String fileName, SampleUploadDisplay sampleUploadDisplay,
        Optional<UI> componentUI) {
      componentUI.ifPresent(
          ui -> ui.access(() -> sampleUploadDisplay.setDisplay(fileName,
              new InvalidUploadDisplay(fileName,
                  "No valid sample metadata provided."))));
    }