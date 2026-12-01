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

private void handleFileAdded(ChangeEvent event, 
    SampleUploadDisplay sampleUploadDisplay, 
    ContentUploadComponent contentUploadComponent) {
  
  event.changedFiles().forEach(fileEntry -> {
    String fileName = fileEntry.fileName();
    sampleUploadDisplay.setDisplay(fileName, new InProgressDisplay(fileName));
    
    contentUploadComponent.getContent(fileName).ifPresentOrElse(
        fileContent -> validateAndProcessFile(fileName, fileContent, sampleUploadDisplay),
        () -> handleMissingContent(fileName, sampleUploadDisplay)
    );
  });
}

private void handleFileRemoved(ChangeEvent event, SampleUploadDisplay sampleUploadDisplay) {
  event.changedFiles().forEach(it -> validatedSampleMetadata.remove(it.fileName()));
  sampleUploadDisplay.removeDisplay(event.changedFiles().stream()
      .map(FileEntry::fileName)
      .toList());
}

private void validateAndProcessFile(String fileName, String fileContent,
    SampleUploadDisplay sampleUploadDisplay) {
      
  try {
    List<SampleInformationForNewSample> sampleInfos = 
        new ArrayList<>(extractSampleInformationForNewSamples(fileContent));
        
    if (sampleInfos.isEmpty()) {
      updateDisplay(fileName, sampleUploadDisplay, 
          new InvalidUploadDisplay(fileName, "No valid metadata provided."));
      return;
    }
    
    processValidSampleInfo(fileName, sampleInfos, sampleUploadDisplay);
    
  } catch (ParsingException parsingException) {
    log.warn("Could not parse sample file content " + parsingException.getMessage());
    updateDisplay(fileName, sampleUploadDisplay,
        new InvalidUploadDisplay(fileName, "Could not complete validation. " 
            + parsingException.getMessage()));
  }
}

private void processValidSampleInfo(String fileName, 
    List<SampleInformationForNewSample> sampleInfos,
    SampleUploadDisplay sampleUploadDisplay) {
      
  List<SampleRegistrationInformation> registrations = sampleInfos.stream()
      .distinct()
      .map(RegisterSampleBatchDialog::convertToRegistration)
      .toList();
      
  if (registrations.isEmpty()) {
    return;
  }
  
  validateRegistrations(fileName, registrations, sampleUploadDisplay);
}

private void validateRegistrations(String fileName,
    List<SampleRegistrationInformation> registrations,
    SampleUploadDisplay sampleUploadDisplay) {
      
  Stream<ValidationResponse> responseStream = executeValidation(registrations, projectId, experimentId)
      .doOnError(cause -> handleValidationError(fileName, sampleUploadDisplay, cause))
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
    handleFailedValidation(fileName, sampleUploadDisplay, failedValidations);
  } else if (!successfulValidations.isEmpty()) {
    handleSuccessfulValidation(fileName, sampleUploadDisplay, successfulValidations, registrations);
  }
}

private void handleValidationError(String fileName, 
    SampleUploadDisplay sampleUploadDisplay, Throwable cause) {
      
  log.error("Validation failed.", cause);
  updateDisplay(fileName, sampleUploadDisplay,
      new InvalidUploadDisplay(fileName, "Apologies, the validation failed. Please try again."));
}

private void handleFailedValidation(String fileName,
    SampleUploadDisplay sampleUploadDisplay,
    List<ValidationResult> failedValidations) {
      
  List<String> failureMessages = failedValidations.stream()
      .flatMap(res -> res.failures().stream())
      .toList();
      
  updateDisplay(fileName, sampleUploadDisplay, 
      new InvalidUploadDisplay(fileName, failureMessages));
  validatedSampleMetadata.put(fileName, List.of());
}

private void handleSuccessfulValidation(String fileName,
    SampleUploadDisplay sampleUploadDisplay,
    List<ValidationResult> successfulValidations,
    List<SampleRegistrationInformation> registrations) {
      
  updateDisplay(fileName, sampleUploadDisplay,
      new ValidUploadDisplay(fileName, successfulValidations.size()));
  validatedSampleMetadata.put(fileName, registrations);
}

private void handleMissingContent(String fileName, SampleUploadDisplay sampleUploadDisplay) {
  updateDisplay(fileName, sampleUploadDisplay,
      new InvalidUploadDisplay(fileName, "No valid sample metadata provided."));
}

private void updateDisplay(String fileName, SampleUploadDisplay sampleUploadDisplay, 
    UploadDisplay display) {
      
  contentUploadComponent.getUI().ifPresent(ui -> 
      ui.access(() -> sampleUploadDisplay.setDisplay(fileName, display)));
}