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
        () -> handleMissingContent(fileName, sampleUploadDisplay));
  });
}

private void handleFileRemoved(ChangeEvent event, SampleUploadDisplay sampleUploadDisplay) {
  event.changedFiles().forEach(it -> validatedSampleMetadata.remove(it.fileName()));
  sampleUploadDisplay.removeDisplay(
      event.changedFiles().stream().map(FileEntry::fileName).toList());
}

private void validateAndProcessFile(String fileName, String fileContent,
    SampleUploadDisplay sampleUploadDisplay) {
      
  List<SampleInformationForNewSample> sampleInfos;
  try {
    sampleInfos = new ArrayList<>(extractSampleInformationForNewSamples(fileContent));
  } catch (ParsingException parsingException) {
    handleParsingException(fileName, parsingException, sampleUploadDisplay);
    return;
  }
  
  if (sampleInfos.isEmpty()) {
    handleEmptySampleInfo(fileName, sampleUploadDisplay);
    return;
  }
  
  processSampleRegistrations(fileName, sampleInfos, sampleUploadDisplay);
}

private void handleParsingException(String fileName, ParsingException exception,
    SampleUploadDisplay sampleUploadDisplay) {
      
  log.warn("Could not parse sample file content " + exception.getMessage());
  updateDisplayAsync(fileName, 
      new InvalidUploadDisplay(fileName,
          "Could not complete validation. " + exception.getMessage()),
      sampleUploadDisplay);
}

private void handleEmptySampleInfo(String fileName, SampleUploadDisplay sampleUploadDisplay) {
  updateDisplayAsync(fileName,
      new InvalidUploadDisplay(fileName, "No valid metadata provided."),
      sampleUploadDisplay);
  validatedSampleMetadata.put(fileName, List.of());
}

private void handleMissingContent(String fileName, SampleUploadDisplay sampleUploadDisplay) {
  updateDisplayAsync(fileName,
      new InvalidUploadDisplay(fileName, "No valid sample metadata provided."),
      sampleUploadDisplay);
}

private void updateDisplayAsync(String fileName, UploadDisplay display,
    SampleUploadDisplay sampleUploadDisplay) {
      
  UI.getCurrent().ifPresent(ui -> ui.access(
      () -> sampleUploadDisplay.setDisplay(fileName, display)));
}

private void processSampleRegistrations(String fileName,
    List<SampleInformationForNewSample> sampleInfos,
    SampleUploadDisplay sampleUploadDisplay) {
      
  List<SampleRegistrationInformation> registrations = sampleInfos.stream()
      .distinct()
      .map(RegisterSampleBatchDialog::convertToRegistration)
      .toList();
      
  if (registrations.isEmpty()) {
    return;
  }
  
  executeValidationAndHandleResults(fileName, registrations, sampleUploadDisplay);
}

private void executeValidationAndHandleResults(String fileName,
    List<SampleRegistrationInformation> registrations,
    SampleUploadDisplay sampleUploadDisplay) {
      
  Stream<ValidationResponse> responseStream = executeValidation(registrations,
      projectId, experimentId)
      .doOnError(cause -> handleValidationException(fileName, cause, sampleUploadDisplay))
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
    handleFailedValidations(fileName, failedValidations, sampleUploadDisplay);
  } else if (!successfulValidations.isEmpty()) {
    handleSuccessfulValidations(fileName, successfulValidations, sampleUploadDisplay, registrations);
  }
}

private void handleValidationException(String fileName, Throwable cause,
    SampleUploadDisplay sampleUploadDisplay) {
      
  log.error("Validation failed.", cause);
  updateDisplayAsync(fileName,
      new InvalidUploadDisplay(fileName, "Apologies, the validation failed. Please try again."),
      sampleUploadDisplay);
}

private void handleFailedValidations(String fileName,
    List<ValidationResult> failedValidations,
    SampleUploadDisplay sampleUploadDisplay) {
      
  List<String> failureMessages = failedValidations.stream()
      .flatMap(res -> res.failures().stream())
      .toList();
      
  updateDisplayAsync(fileName,
      new InvalidUploadDisplay(fileName, failureMessages),
      sampleUploadDisplay);
  validatedSampleMetadata.put(fileName, List.of());
}

private void handleSuccessfulValidations(String fileName,
    List<ValidationResult> successfulValidations,
    SampleUploadDisplay sampleUploadDisplay,
    List<SampleRegistrationInformation> registrations) {
      
  updateDisplayAsync(fileName,
      new ValidUploadDisplay(fileName, successfulValidations.size()),
      sampleUploadDisplay);
  validatedSampleMetadata.put(fileName, registrations);
}