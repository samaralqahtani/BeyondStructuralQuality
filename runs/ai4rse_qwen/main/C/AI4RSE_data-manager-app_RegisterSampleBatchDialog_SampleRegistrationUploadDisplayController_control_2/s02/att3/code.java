Registration control(SampleUploadDisplay sampleUploadDisplay,
    ContentUploadComponent contentUploadComponent) {

  Objects.requireNonNull(sampleUploadDisplay);
  Objects.requireNonNull(contentUploadComponent);
  
  var changeRegistration = contentUploadComponent.addChangeListener(event -> {
    var componentUI = contentUploadComponent.getUI();
    switch (event.changeType()) {
      case FILE_ADDED -> handleFileAdded(event, sampleUploadDisplay, contentUploadComponent, componentUI);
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

private void handleFileAdded(ChangeEvent event, 
    SampleUploadDisplay sampleUploadDisplay, 
    ContentUploadComponent contentUploadComponent,
    Optional<UI> componentUI) {
  
  event.changedFiles().forEach(fileEntry -> {
    String fileName = fileEntry.fileName();
    sampleUploadDisplay.setDisplay(fileName, new InProgressDisplay(fileName));
    
    contentUploadComponent.getContent(fileName).ifPresentOrElse(
        fileContent -> validateAndProcessFile(fileContent, fileName, 
            sampleUploadDisplay, componentUI),
        () -> handleMissingFileContent(fileName, sampleUploadDisplay, componentUI)
    );
  });
}

private void validateAndProcessFile(String fileContent, String fileName,
    SampleUploadDisplay sampleUploadDisplay, Optional<UI> componentUI) {
  
  try {
    List<SampleInformationForNewSample> sampleInfos = 
        new ArrayList<>(extractSampleInformationForNewSamples(fileContent));
    
    if (sampleInfos.isEmpty()) {
      handleEmptySampleInfo(fileName, sampleUploadDisplay, componentUI);
      return;
    }
    
    processSampleRegistrations(sampleInfos, fileName, sampleUploadDisplay, componentUI);
    
  } catch (ParsingException parsingException) {
    handleParsingException(parsingException, fileName, sampleUploadDisplay, componentUI);
  }
}

private void processSampleRegistrations(List<SampleInformationForNewSample> sampleInfos,
    String fileName, SampleUploadDisplay sampleUploadDisplay, Optional<UI> componentUI) {
  
  List<SampleRegistrationInformation> registrations = sampleInfos.stream()
      .distinct()
      .map(RegisterSampleBatchDialog::convertToRegistration)
      .toList();
      
  if (registrations.isEmpty()) {
    return;
  }
  
  validateRegistrations(registrations, fileName, sampleUploadDisplay, componentUI);
}

private void validateRegistrations(List<SampleRegistrationInformation> registrations,
    String fileName, SampleUploadDisplay sampleUploadDisplay, Optional<UI> componentUI) {
  
  executeValidation(registrations, projectId, experimentId)
      .doOnError(cause -> handleValidationFailure(cause, fileName, 
          sampleUploadDisplay, componentUI))
      .toStream()
      .forEach(responseStream -> {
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
        } else if (!successfulValidations.isEmpty()) {
          handleSuccessfulValidations(fileName, successfulValidations, registrations, 
              sampleUploadDisplay, componentUI);
        }
      });
}

private void handleFileRemoved(ChangeEvent event, SampleUploadDisplay sampleUploadDisplay) {
  event.changedFiles().forEach(it -> validatedSampleMetadata.remove(it.fileName()));
  sampleUploadDisplay.removeDisplay(event.changedFiles().stream()
      .map(FileEntry::fileName).toList());
}

private void handleMissingFileContent(String fileName, 
    SampleUploadDisplay sampleUploadDisplay, Optional<UI> componentUI) {
  componentUI.ifPresent(ui -> ui.access(() -> sampleUploadDisplay.setDisplay(fileName,
      new InvalidUploadDisplay(fileName, "No valid sample metadata provided."))));
}

private void handleEmptySampleInfo(String fileName, 
    SampleUploadDisplay sampleUploadDisplay, Optional<UI> componentUI) {
  componentUI.ifPresent(ui -> ui.access(() -> sampleUploadDisplay.setDisplay(
      fileName, new InvalidUploadDisplay(fileName, "No valid metadata provided."))));
}

private void handleParsingException(ParsingException parsingException, String fileName,
    SampleUploadDisplay sampleUploadDisplay, Optional<UI> componentUI) {
  log.warn("Could not parse sample file content " + parsingException.getMessage());
  componentUI.ifPresent(ui -> ui.access(() -> sampleUploadDisplay.setDisplay(fileName,
      new InvalidUploadDisplay(fileName, "Could not complete validation. "
          + parsingException.getMessage()))));
}

private void handleValidationFailure(Throwable cause, String fileName,
    SampleUploadDisplay sampleUploadDisplay, Optional<UI> componentUI) {
  log.error("Validation failed.", cause);
  InvalidUploadDisplay invalidUploadDisplay = new InvalidUploadDisplay(
      fileName, "Apologies, the validation failed. Please try again.");
  componentUI.ifPresent(ui -> ui.access(
      () -> sampleUploadDisplay.setDisplay(fileName, invalidUploadDisplay)));
}

private void handleFailedValidations(String fileName, 
    List<ValidationResult> failedValidations,
    SampleUploadDisplay sampleUploadDisplay, Optional<UI> componentUI) {
  componentUI.ifPresent(ui -> ui.access(
      () -> sampleUploadDisplay.setDisplay(fileName,
          new InvalidUploadDisplay(fileName, failedValidations.stream()
              .flatMap(res -> res.failures().stream()).toList()))));
  validatedSampleMetadata.put(fileName, List.of());
}

private void handleSuccessfulValidations(String fileName, 
    List<ValidationResult> successfulValidations,
    List<SampleRegistrationInformation> registrations,
    SampleUploadDisplay sampleUploadDisplay, Optional<UI> componentUI) {
  componentUI.ifPresent(ui -> ui.access(() -> sampleUploadDisplay
      .setDisplay(fileName, new ValidUploadDisplay(fileName,
          successfulValidations.size()))));
  validatedSampleMetadata.put(fileName, registrations);
}