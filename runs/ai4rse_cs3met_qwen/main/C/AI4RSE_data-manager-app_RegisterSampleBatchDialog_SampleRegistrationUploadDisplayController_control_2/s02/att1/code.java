Registration control(SampleUploadDisplay sampleUploadDisplay,
    ContentUploadComponent contentUploadComponent) {

  Objects.requireNonNull(sampleUploadDisplay);
  Objects.requireNonNull(contentUploadComponent);
  
  var changeRegistration = contentUploadComponent.addChangeListener(this::handleContentChange);
  var removedRegistration = contentUploadComponent.addFileRemovedListener(
      event -> sampleUploadDisplay.removeDisplay(List.of(event.getFileName())));

  return () -> {
    changeRegistration.remove();
    removedRegistration.remove();
  };
}

private void handleContentChange(ContentChangeEvent event) {
  switch (event.changeType()) {
    case FILE_ADDED -> handleFileAdded(event);
    case FILE_REMOVED -> handleFileRemoved(event);
  }
}

private void handleFileAdded(ContentChangeEvent event) {
  event.changedFiles().forEach(fileEntry -> {
    String fileName = fileEntry.fileName();
    sampleUploadDisplay.setDisplay(fileName, new InProgressDisplay(fileName));
    
    contentUploadComponent.getContent(fileName).ifPresentOrElse(
        fileContent -> validateAndProcessFile(fileName, fileContent),
        () -> handleMissingFileContent(fileName)
    );
  });
}

private void handleFileRemoved(ContentChangeEvent event) {
  event.changedFiles().forEach(it -> validatedSampleMetadata.remove(it.fileName()));
  sampleUploadDisplay.removeDisplay(event.changedFiles().stream()
      .map(FileEntry::fileName)
      .toList());
}

private void validateAndProcessFile(String fileName, String fileContent) {
  try {
    List<SampleInformationForNewSample> sampleInfos = new ArrayList<>(
        extractSampleInformationForNewSamples(fileContent));
        
    if (sampleInfos.isEmpty()) {
      updateDisplay(fileName, new InvalidUploadDisplay(fileName, "No valid metadata provided."));
      return;
    }
    
    processSampleRegistrations(fileName, sampleInfos);
  } catch (ParsingException parsingException) {
    handleParsingException(fileName, parsingException);
  }
}

private void processSampleRegistrations(String fileName, 
    List<SampleInformationForNewSample> sampleInfos) {
    
  List<SampleRegistrationInformation> registrations = sampleInfos.stream()
      .distinct()
      .map(RegisterSampleBatchDialog::convertToRegistration)
      .toList();
      
  if (registrations.isEmpty()) {
    return;
  }
  
  validateRegistrations(fileName, registrations);
}

private void validateRegistrations(String fileName, 
    List<SampleRegistrationInformation> registrations) {
    
  Stream<ValidationResponse> responseStream = executeValidation(registrations, projectId, experimentId)
      .doOnError(cause -> handleValidationException(fileName, cause))
      .toStream();

  Map<Boolean, List<ValidationResult>> partitionedResults = responseStream
      .map(ResponseResult::result)
      .collect(Collectors.partitioningBy(result -> !result.containsFailures()));

  List<ValidationResult> failedValidations = partitionedResults.get(true);
  List<ValidationResult> successfulValidations = partitionedResults.get(false);

  if (!failedValidations.isEmpty()) {
    handleFailedValidations(fileName, failedValidations);
  } else if (!successfulValidations.isEmpty()) {
    handleSuccessfulValidations(fileName, successfulValidations);
  }
}

private void handleParsingException(String fileName, ParsingException parsingException) {
  log.warn("Could not parse sample file content " + parsingException.getMessage());
  updateDisplay(fileName, new InvalidUploadDisplay(fileName,
      "Could not complete validation. " + parsingException.getMessage()));
}

private void handleValidationException(String fileName, Throwable cause) {
  log.error("Validation failed.", cause);
  updateDisplay(fileName, new InvalidUploadDisplay(fileName,
      "Apologies, the validation failed. Please try again."));
}

private void handleFailedValidations(String fileName, List<ValidationResult> failedValidations) {
  List<String> failures = failedValidations.stream()
      .flatMap(result -> result.failures().stream())
      .toList();
      
  updateDisplay(fileName, new InvalidUploadDisplay(fileName, failures));
  validatedSampleMetadata.put(fileName, List.of());
}

private void handleSuccessfulValidations(String fileName, List<ValidationResult> successfulValidations) {
  updateDisplay(fileName, new ValidUploadDisplay(fileName, successfulValidations.size()));
  validatedSampleMetadata.put(fileName, successfulValidations.stream()
      .map(ValidationResult::originalData)
      .filter(Objects::nonNull)
      .toList());
}

private void handleMissingFileContent(String fileName) {
  updateDisplay(fileName, new InvalidUploadDisplay(fileName, "No valid sample metadata provided."));
}

private void updateDisplay(String fileName, UploadDisplay display) {
  contentUploadComponent.getUI().ifPresent(ui -> 
      ui.access(() -> sampleUploadDisplay.setDisplay(fileName, display)));
}