Registration control(SampleUploadDisplay sampleUploadDisplay,
        ContentUploadComponent contentUploadComponent) {

      Objects.requireNonNull(sampleUploadDisplay);
      Objects.requireNonNull(contentUploadComponent);
      
      var changeRegistration = contentUploadComponent.addChangeListener(event -> 
          handleContentChange(event, sampleUploadDisplay, contentUploadComponent));

      var removedRegistration = contentUploadComponent.addFileRemovedListener(
          event -> sampleUploadDisplay.removeDisplay(List.of(event.getFileName())));

      return () -> {
        changeRegistration.remove();
        removedRegistration.remove();
      };
    }

    private void handleContentChange(ChangeEvent event, 
        SampleUploadDisplay sampleUploadDisplay, 
        ContentUploadComponent contentUploadComponent) {
        
      var componentUI = contentUploadComponent.getUI();
      
      switch (event.changeType()) {
        case FILE_ADDED -> handleFileAdded(event, sampleUploadDisplay, contentUploadComponent);
        case FILE_REMOVED -> handleFileRemoved(event, sampleUploadDisplay);
      }
    }

    private void handleFileAdded(ChangeEvent event, 
        SampleUploadDisplay sampleUploadDisplay, 
        ContentUploadComponent contentUploadComponent) {
        
      // Display validation started
      event.changedFiles().forEach(it -> sampleUploadDisplay.setDisplay(it.fileName(),
          new InProgressDisplay(it.fileName())));

      // Validate each file
      event.changedFiles().forEach(fileEntry -> 
          validateAndProcessFile(fileEntry, sampleUploadDisplay, contentUploadComponent));
    }

    private void handleFileRemoved(ChangeEvent event, SampleUploadDisplay sampleUploadDisplay) {
      event.changedFiles().forEach(it -> validatedSampleMetadata.remove(it.fileName()));
      sampleUploadDisplay.removeDisplay(event.changedFiles().stream()
          .map(FileEntry::fileName).toList());
    }

    private void validateAndProcessFile(FileEntry fileEntry,
        SampleUploadDisplay sampleUploadDisplay, 
        ContentUploadComponent contentUploadComponent) {
        
      String fileName = fileEntry.fileName();
      var componentUI = contentUploadComponent.getUI();
      
      contentUploadComponent.getContent(fileName).ifPresentOrElse(
          fileContent -> processFileContent(fileName, fileContent, sampleUploadDisplay, componentUI),
          () -> handleMissingFileContent(fileName, sampleUploadDisplay, componentUI)
      );
    }

    private void processFileContent(String fileName, 
        String fileContent, 
        SampleUploadDisplay sampleUploadDisplay, 
        java.util.Optional<com.vaadin.flow.component.UI> componentUI) {
        
      List<SampleInformationForNewSample> sampleInfos;
      try {
        sampleInfos = new ArrayList<>(extractSampleInformationForNewSamples(fileContent));
      } catch (ParsingException parsingException) {
        log.warn("Could not parse sample file content " + parsingException.getMessage());
        componentUI.ifPresent(ui -> ui.access(() -> sampleUploadDisplay.setDisplay(fileName,
            new InvalidUploadDisplay(fileName,
                "Could not complete validation. " + parsingException.getMessage()))));
        return;
      }
      
      if (sampleInfos.isEmpty()) {
        componentUI.ifPresent(ui -> ui.access(() -> sampleUploadDisplay.setDisplay(
            fileName,
            new InvalidUploadDisplay(fileName, "No valid metadata provided."))));
        return;
      }
      
      processValidSampleInfo(fileName, sampleInfos, sampleUploadDisplay, componentUI);
    }

    private void processValidSampleInfo(String fileName,
        List<SampleInformationForNewSample> sampleInfos,
        SampleUploadDisplay sampleUploadDisplay,
        java.util.Optional<com.vaadin.flow.component.UI> componentUI) {
        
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
        List<SampleRegistrationInformation> registrations,
        SampleUploadDisplay sampleUploadDisplay,
        java.util.Optional<com.vaadin.flow.component.UI> componentUI) {
        
      reactor.core.publisher.Flux<ValidationResponse> responseFlux = executeValidation(registrations, projectId, experimentId)
          .doOnError(cause -> handleValidationError(fileName, cause, sampleUploadDisplay, componentUI));

      java.util.stream.Stream<ValidationResponse> responseStream = responseFlux.toStream();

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
        handleSuccessfulValidations(fileName, successfulValidations, registrations, sampleUploadDisplay, componentUI);
      }
    }

    private void handleValidationError(String fileName, 
        Throwable cause, 
        SampleUploadDisplay sampleUploadDisplay, 
        java.util.Optional<com.vaadin.flow.component.UI> componentUI) {
        
      log.error("Validation failed.", cause);
      InvalidUploadDisplay invalidUploadDisplay = new InvalidUploadDisplay(
          fileName,
          "Apologies, the validation failed. Please try again.");
      componentUI.ifPresent(ui -> ui.access(
          () -> sampleUploadDisplay.setDisplay(fileName, invalidUploadDisplay)));
    }

    private void handleFailedValidations(String fileName,
        List<ValidationResult> failedValidations,
        SampleUploadDisplay sampleUploadDisplay,
        java.util.Optional<com.vaadin.flow.component.UI> componentUI) {
        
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
        List<ValidationResult> successfulValidations,
        List<SampleRegistrationInformation> registrations,
        SampleUploadDisplay sampleUploadDisplay,
        java.util.Optional<com.vaadin.flow.component.UI> componentUI) {
        
      componentUI.ifPresent(ui -> ui.access(() -> sampleUploadDisplay
          .setDisplay(fileName, new ValidUploadDisplay(fileName,
              successfulValidations.size()))));
      validatedSampleMetadata.put(fileName, registrations);
    }

    private void handleMissingFileContent(String fileName,
        SampleUploadDisplay sampleUploadDisplay,
        java.util.Optional<com.vaadin.flow.component.UI> componentUI) {
        
      componentUI.ifPresent(
          ui -> ui.access(() -> sampleUploadDisplay.setDisplay(fileName,
              new InvalidUploadDisplay(fileName,
                  "No valid sample metadata provided."))));
    }