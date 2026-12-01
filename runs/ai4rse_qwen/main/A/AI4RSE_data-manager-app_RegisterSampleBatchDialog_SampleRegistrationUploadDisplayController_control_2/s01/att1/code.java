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
  event.changedFiles().forEach(fileEntry -> {
    String fileName = fileEntry.fileName();
    sampleUploadDisplay.setDisplay(fileName, new InProgressDisplay(fileName));
    
    contentUploadComponent.getContent(fileName).ifPresentOrElse(
        fileContent -> validateFileContent(fileName, fileContent, sampleUploadDisplay, contentUploadComponent),
        () -> handleMissingFileContent(fileName, sampleUploadDisplay, contentUploadComponent)
    );
  });
}

private void validateFileContent(String fileName, String fileContent,
    SampleUploadDisplay sampleUploadDisplay, ContentUploadComponent contentUploadComponent) {
  
  List<SampleInformationForNewSample> sampleInfos;
  try {
    sampleInfos = new ArrayList<>(extractSampleInformationForNewSamples(fileContent));
  } catch (ParsingException parsingException) {
    handleParsingException(fileName, parsingException, sampleUploadDisplay, contentUploadComponent);
    return;
  }
  
  if (sampleInfos.isEmpty()) {
    handleEmptySampleInfo(fileName, sampleUploadDisplay, contentUploadComponent);
    return;
  }
  
  processValidSampleInfo(fileName, sampleInfos, sampleUploadDisplay, contentUploadComponent);
}

private void processValidSampleInfo(String fileName, 
    List<SampleInformationForNewSample> sampleInfos,
    SampleUploadDisplay sampleUploadDisplay, 
    ContentUploadComponent contentUploadComponent) {
    
  List<SampleRegistrationInformation> registrations = sampleInfos.stream()
      .distinct()
      .map(RegisterSampleBatchDialog::convertToRegistration)
      .toList();
      
  if (registrations.isEmpty()) {
    return;
  }
  
  executeValidationAndHandleResults(fileName, registrations, sampleUploadDisplay, contentUploadComponent);
}

private void executeValidationAndHandleResults(String fileName,
    List<SampleRegistrationInformation> registrations,
    SampleUploadDisplay sampleUploadDisplay,
    ContentUploadComponent contentUploadComponent) {
    
  Stream<ValidationResponse> responseStream = executeValidation(registrations, projectId, experimentId)
      .doOnError(cause -> handleValidationException(fileName, cause, sampleUploadDisplay, contentUploadComponent))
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
    handleFailedValidation(fileName, failedValidations, sampleUploadDisplay, contentUploadComponent);
    return;
  }

  if (!successfulValidations.isEmpty()) {
    handleSuccessfulValidation(fileName, successfulValidations, registrations, sampleUploadDisplay, contentUploadComponent);
  }
}

private void handleFileRemoved(ChangeEvent event, SampleUploadDisplay sampleUploadDisplay) {
  event.changedFiles().forEach(it -> validatedSampleMetadata.remove(it.fileName()));
  sampleUploadDisplay.removeDisplay(event.changedFiles().stream().map(FileEntry::fileName).toList());
}

private void handleParsingException(String fileName, ParsingException parsingException,
    SampleUploadDisplay sampleUploadDisplay, ContentUploadComponent contentUploadComponent) {
  log.warn("Could not parse sample file content " + parsingException.getMessage());
  updateDisplayAsync(sampleUploadDisplay, fileName,
      new InvalidUploadDisplay(fileName, "Could not complete validation. " + parsingException.getMessage()),
      contentUploadComponent);
}

private void handleEmptySampleInfo(String fileName, SampleUploadDisplay sampleUploadDisplay,
    ContentUploadComponent contentUploadComponent) {
  updateDisplayAsync(sampleUploadDisplay, fileName,
      new InvalidUploadDisplay(fileName, "No valid metadata provided."),
      contentUploadComponent);
}

private void handleValidationException(String fileName, Throwable cause,
    SampleUploadDisplay sampleUploadDisplay, ContentUploadComponent contentUploadComponent) {
  log.error("Validation failed.", cause);
  InvalidUploadDisplay invalidUploadDisplay = new InvalidUploadDisplay(fileName,
      "Apologies, the validation failed. Please try again.");
  updateDisplayAsync(sampleUploadDisplay, fileName, invalidUploadDisplay, contentUploadComponent);
}

private void handleFailedValidation(String fileName, List<ValidationResult> failedValidations,
    SampleUploadDisplay sampleUploadDisplay, ContentUploadComponent contentUploadComponent) {
  List<String> failureMessages = failedValidations.stream()
      .flatMap(res -> res.failures().stream())
      .toList();
      
  updateDisplayAsync(sampleUploadDisplay, fileName,
      new InvalidUploadDisplay(fileName, failureMessages),
      contentUploadComponent);
  validatedSampleMetadata.put(fileName, List.of());
}

private void handleSuccessfulValidation(String fileName, List<ValidationResult> successfulValidations,
    List<SampleRegistrationInformation> registrations, SampleUploadDisplay sampleUploadDisplay,
    ContentUploadComponent contentUploadComponent) {
  updateDisplayAsync(sampleUploadDisplay, fileName,
      new ValidUploadDisplay(fileName, successfulValidations.size()),
      contentUploadComponent);
  validatedSampleMetadata.put(fileName, registrations);
}

private void handleMissingFileContent(String fileName, SampleUploadDisplay sampleUploadDisplay,
    ContentUploadComponent contentUploadComponent) {
  updateDisplayAsync(sampleUploadDisplay, fileName,
      new InvalidUploadDisplay(fileName, "No valid sample metadata provided."),
      contentUploadComponent);
}

private void updateDisplayAsync(SampleUploadDisplay sampleUploadDisplay, String fileName,
    UploadDisplay display, ContentUploadComponent contentUploadComponent) {
  var componentUI = contentUploadComponent.getUI();
  componentUI.ifPresent(ui -> ui.access(() -> sampleUploadDisplay.setDisplay(fileName, display)));
}