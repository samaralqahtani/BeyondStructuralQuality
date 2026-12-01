Registration control(SampleUploadDisplay sampleUploadDisplay,
    ContentUploadComponent contentUploadComponent) {

  Objects.requireNonNull(sampleUploadDisplay);
  Objects.requireNonNull(contentUploadComponent);
  
  var changeRegistration = contentUploadComponent.addChangeListener(this::handleChange);
  var removedRegistration = contentUploadComponent.addFileRemovedListener(
      event -> sampleUploadDisplay.removeDisplay(List.of(event.getFileName())));

  return () -> {
    changeRegistration.remove();
    removedRegistration.remove();
  };
}

private void handleChange(ContentChangeEvent event) {
  switch (event.changeType()) {
    case FILE_ADDED -> handleFilesAdded(event);
    case FILE_REMOVED -> handleFilesRemoved(event);
  }
}

private void handleFilesAdded(ContentChangeEvent event) {
  event.changedFiles().forEach(fileEntry -> {
    String fileName = fileEntry.fileName();
    sampleUploadDisplay.setDisplay(fileName, new InProgressDisplay(fileName));
    processFileContent(fileName);
  });
}

private void handleFilesRemoved(ContentChangeEvent event) {
  event.changedFiles().forEach(it -> validatedSampleMetadata.remove(it.fileName()));
  sampleUploadDisplay.removeDisplay(
      event.changedFiles().stream().map(FileEntry::fileName).toList());
}

private void processFileContent(String fileName) {
  contentUploadComponent.getContent(fileName).ifPresentOrElse(
      fileContent -> validateFileContent(fileName, fileContent),
      () -> handleMissingContent(fileName));
}

private void validateFileContent(String fileName, String fileContent) {
  try {
    List<SampleInformationForNewSample> sampleInfos = 
        extractSampleInformationForNewSamples(fileContent);
    
    if (sampleInfos.isEmpty()) {
      handleEmptySampleInfo(fileName);
      return;
    }
    
    List<SampleRegistrationInformation> registrations = sampleInfos.stream()
        .distinct()
        .map(RegisterSampleBatchDialog::convertToRegistration)
        .filter(Objects::nonNull)
        .toList();
        
    if (!registrations.isEmpty()) {
      performValidation(fileName, registrations);
    }
  } catch (ParsingException e) {
    handleParsingError(fileName, e);
  }
}

private void performValidation(String fileName, 
    List<SampleRegistrationInformation> registrations) {
  
  executeValidation(registrations, projectId, experimentId)
      .doOnError(cause -> handleValidationError(fileName, cause))
      .toStream()
      .map(ResponseResult::result)
      .collect(Collectors.partitioningBy(result -> !result.containsFailures()))
      .forEach((hasFailures, results) -> {
        if (hasFailures) {
          handleValidationFailures(fileName, results);
        } else {
          handleValidationSuccesses(fileName, results);
        }
      });
}

private void handleValidationFailures(String fileName, List<ValidationResult> failures) {
  List<String> errorMessages = failures.stream()
      .flatMap(result -> result.failures().stream())
      .toList();
      
  updateDisplay(fileName, new InvalidUploadDisplay(fileName, errorMessages));
  validatedSampleMetadata.put(fileName, List.of());
}

private void handleValidationSuccesses(String fileName, List<ValidationResult> successes) {
  updateDisplay(fileName, new ValidUploadDisplay(fileName, successes.size()));
  validatedSampleMetadata.put(fileName, 
      successes.stream()
          .map(ValidationResult::originalData)
          .filter(Objects::nonNull)
          .toList());
}

private void handleParsingError(String fileName, ParsingException e) {
  log.warn("Could not parse sample file content: {}", e.getMessage());
  updateDisplay(fileName, new InvalidUploadDisplay(fileName, 
      "Could not complete validation. " + e.getMessage()));
}

private void handleValidationError(String fileName, Throwable cause) {
  log.error("Validation failed", cause);
  updateDisplay(fileName, new InvalidUploadDisplay(fileName, 
      "Apologies, the validation failed. Please try again."));
}

private void handleEmptySampleInfo(String fileName) {
  updateDisplay(fileName, new InvalidUploadDisplay(fileName, 
      "No valid metadata provided."));
}

private void handleMissingContent(String fileName) {
  updateDisplay(fileName, new InvalidUploadDisplay(fileName, 
      "No valid sample metadata provided."));
}

private void updateDisplay(String fileName, UploadDisplay display) {
  contentUploadComponent.getUI()
      .ifPresent(ui -> ui.access(() -> sampleUploadDisplay.setDisplay(fileName, display)));
}