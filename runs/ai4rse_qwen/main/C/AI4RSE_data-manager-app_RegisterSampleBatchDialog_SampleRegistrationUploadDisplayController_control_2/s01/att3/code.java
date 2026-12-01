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

private void handleContentChange(ContentChangeEvent event, 
    SampleUploadDisplay sampleUploadDisplay, 
    ContentUploadComponent contentUploadComponent) {
    
  var componentUI = contentUploadComponent.getUI();
  
  switch (event.changeType()) {
    case FILE_ADDED -> handleFileAdded(event, sampleUploadDisplay, 
        contentUploadComponent, componentUI);
    case FILE_REMOVED -> handleFileRemoved(event, sampleUploadDisplay);
  }
}

private void handleFileAdded(ContentChangeEvent event, 
    SampleUploadDisplay sampleUploadDisplay, 
    ContentUploadComponent contentUploadComponent, 
    java.util.Optional<com.vaadin.flow.component.UI> componentUI) {
      
  // Display validation started
  event.changedFiles().forEach(it -> sampleUploadDisplay.setDisplay(it.fileName(),
      new InProgressDisplay(it.fileName())));
      
  event.changedFiles().forEach(fileEntry -> 
      validateFile(fileEntry, contentUploadComponent, sampleUploadDisplay, componentUI));
}

private void handleFileRemoved(ContentChangeEvent event, 
    SampleUploadDisplay sampleUploadDisplay) {
      
  event.changedFiles().forEach(it -> validatedSampleMetadata.remove(it.fileName()));
  sampleUploadDisplay.removeDisplay(event.changedFiles().stream()
      .map(FileEntry::fileName).toList());
}

private void validateFile(FileEntry fileEntry, 
    ContentUploadComponent contentUploadComponent, 
    SampleUploadDisplay sampleUploadDisplay, 
    java.util.Optional<com.vaadin.flow.component.UI> componentUI) {
      
  String fileName = fileEntry.fileName();
  contentUploadComponent.getContent(fileName).ifPresentOrElse(
      fileContent -> processFileContent(fileContent, fileName, 
          sampleUploadDisplay, componentUI),
      () -> handleMissingFileContent(fileName, sampleUploadDisplay, componentUI)
  );
}

private void processFileContent(String fileContent, 
    String fileName, 
    SampleUploadDisplay sampleUploadDisplay, 
    java.util.Optional<com.vaadin.flow.component.UI> componentUI) {
      
  try {
    java.util.List<SampleInformationForNewSample> sampleInfos = 
        new java.util.ArrayList<>(extractSampleInformationForNewSamples(fileContent));
        
    if (sampleInfos.isEmpty()) {
      handleEmptySampleInfo(fileName, sampleUploadDisplay, componentUI);
      return;
    }
    
    java.util.List<SampleRegistrationInformation> registrations = sampleInfos.stream()
        .distinct()
        .map(RegisterSampleBatchDialog::convertToRegistration)
        .toList();
        
    if (registrations.isEmpty()) {
      return;
    }
    
    validateRegistrations(registrations, fileName, sampleUploadDisplay, componentUI);
    
  } catch (ParsingException parsingException) {
    handleParsingException(parsingException, fileName, sampleUploadDisplay, componentUI);
  }
}

private void handleMissingFileContent(String fileName, 
    SampleUploadDisplay sampleUploadDisplay, 
    java.util.Optional<com.vaadin.flow.component.UI> componentUI) {
      
  componentUI.ifPresent(ui -> ui.access(() -> sampleUploadDisplay.setDisplay(fileName,
      new InvalidUploadDisplay(fileName, "No valid sample metadata provided."))));
}

private void handleEmptySampleInfo(String fileName, 
    SampleUploadDisplay sampleUploadDisplay, 
    java.util.Optional<com.vaadin.flow.component.UI> componentUI) {
      
  componentUI.ifPresent(ui -> ui.access(() -> sampleUploadDisplay.setDisplay(
      fileName, new InvalidUploadDisplay(fileName, "No valid metadata provided."))));
}

private void handleParsingException(ParsingException parsingException, 
    String fileName, 
    SampleUploadDisplay sampleUploadDisplay, 
    java.util.Optional<com.vaadin.flow.component.UI> componentUI) {
      
  log.warn("Could not parse sample file content " + parsingException.getMessage());
  componentUI.ifPresent(ui -> ui.access(() -> sampleUploadDisplay.setDisplay(fileName,
      new InvalidUploadDisplay(fileName, "Could not complete validation. "
          + parsingException.getMessage()))));
}

private void validateRegistrations(java.util.List<SampleRegistrationInformation> registrations, 
    String fileName, 
    SampleUploadDisplay sampleUploadDisplay, 
    java.util.Optional<com.vaadin.flow.component.UI> componentUI) {
      
  io.reactivex.Single<java.util.List<ValidationResponse>> responseSingle = executeValidation(registrations,
      projectId, experimentId);
      
  responseSingle
      .doOnError(cause -> handleValidationError(cause, fileName, sampleUploadDisplay, componentUI))
      .subscribe(responseList -> processValidationResults(responseList, fileName, 
          sampleUploadDisplay, componentUI, registrations));
}

private void handleValidationError(Throwable cause, 
    String fileName, 
    SampleUploadDisplay sampleUploadDisplay, 
    java.util.Optional<com.vaadin.flow.component.UI> componentUI) {
      
  log.error("Validation failed.", cause);
  InvalidUploadDisplay invalidUploadDisplay = new InvalidUploadDisplay(
      fileName, "Apologies, the validation failed. Please try again.");
  componentUI.ifPresent(ui -> ui.access(
      () -> sampleUploadDisplay.setDisplay(fileName, invalidUploadDisplay)));
}

private void processValidationResults(java.util.List<ValidationResponse> responses, 
    String fileName, 
    SampleUploadDisplay sampleUploadDisplay, 
    java.util.Optional<com.vaadin.flow.component.UI> componentUI, 
    java.util.List<SampleRegistrationInformation> registrations) {
      
  java.util.List<ValidationResult> failedValidations = new java.util.ArrayList<>();
  java.util.List<ValidationResult> successfulValidations = new java.util.ArrayList<>();

  responses.forEach(responseResult -> {
    if (responseResult.result().containsFailures()) {
      failedValidations.add(responseResult.result());
    } else {
      successfulValidations.add(responseResult.result());
    }
  });

  if (!failedValidations.isEmpty()) {
    handleFailedValidations(fileName, sampleUploadDisplay, componentUI, failedValidations);
    return;
  }

  if (!successfulValidations.isEmpty()) {
    handleSuccessfulValidations(fileName, sampleUploadDisplay, componentUI, 
        successfulValidations, registrations);
  }
}

private void handleFailedValidations(String fileName, 
    SampleUploadDisplay sampleUploadDisplay, 
    java.util.Optional<com.vaadin.flow.component.UI> componentUI, 
    java.util.List<ValidationResult> failedValidations) {
      
  componentUI.ifPresent(ui -> ui.access(
      () -> sampleUploadDisplay.setDisplay(fileName,
          new InvalidUploadDisplay(fileName, failedValidations.stream()
              .flatMap(res -> res.failures().stream())
              .toList()))));
  validatedSampleMetadata.put(fileName, java.util.List.of());
}

private void handleSuccessfulValidations(String fileName, 
    SampleUploadDisplay sampleUploadDisplay, 
    java.util.Optional<com.vaadin.flow.component.UI> componentUI, 
    java.util.List<ValidationResult> successfulValidations, 
    java.util.List<SampleRegistrationInformation> registrations) {
      
  componentUI.ifPresent(ui -> ui.access(() -> sampleUploadDisplay
      .setDisplay(fileName, new ValidUploadDisplay(fileName,
          successfulValidations.size()))));
  validatedSampleMetadata.put(fileName, registrations);
}