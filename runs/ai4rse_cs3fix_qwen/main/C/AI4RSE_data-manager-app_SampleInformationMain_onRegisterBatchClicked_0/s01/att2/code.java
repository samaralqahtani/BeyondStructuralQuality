private void onRegisterBatchClicked() {
  ProjectId projectId = context.projectId().orElseThrow();
  ExperimentId experimentId = context.experimentId().orElseThrow();

  Experiment experiment = experimentInformationService.find(projectId.value(), experimentId)
      .orElseThrow();

  if (experiment.getExperimentalGroups().isEmpty()) {
    return;
  }
  
  ProjectOverview projectOverview = projectInformationService.findOverview(projectId)
      .orElseThrow();
      
  RegisterSampleBatchDialog registerSampleBatchDialog = createRegisterSampleBatchDialog(
      projectId, experimentId, projectOverview);
      
  registerSampleBatchDialog.addConfirmListener(event -> 
      handleBatchRegistration(event, projectId, experimentId));
  registerSampleBatchDialog.addCancelListener(
      event -> showCancelConfirmationDialog(event.getSource()));
  registerSampleBatchDialog.setEscAction(
      () -> showCancelConfirmationDialog(registerSampleBatchDialog));
      
  registerSampleBatchDialog.open();
}

private RegisterSampleBatchDialog createRegisterSampleBatchDialog(
    ProjectId projectId, ExperimentId experimentId, ProjectOverview projectOverview) {
  return new RegisterSampleBatchDialog(
      asyncProjectService, messageFactory, experimentId.value(),
      projectId.value(), projectOverview.projectCode(),
      uploadConfiguration);
}

private void handleBatchRegistration(RegisterSampleBatchDialog.ConfirmEvent event, 
    ProjectId projectId, ExperimentId experimentId) {
  event.getSource().close();
  UI ui = UI.getCurrent();
  
  var pendingToast = notificationFactory.pendingTaskToast("task.in-progress",
      new Object[]{"Sample registration for batch %s".formatted(event.batchName())},
      getLocale());
  ui.access(pendingToast::open);

  CompletableFuture<Void> registrationTask = sampleRegistrationServiceV2
      .registerSamples(new ArrayList<>(event.validatedSampleMetadata()), 
          projectId, event.batchName(),
          new ExperimentReference(experimentId.value()))
      .orTimeout(5, TimeUnit.MINUTES);
      
  registrationTask
      .exceptionally(e -> handleRegistrationException(ui, pendingToast, event.batchName(), e))
      .thenRun(() -> ui.access(this::setBatchAndSampleInformation))
      .thenRun(() -> ui.access(() -> {
        pendingToast.close();
        displayRegistrationSuccess(event.batchName());
      }))
      .exceptionally(e -> {
        log.error("Error during batch registration", e);
        return null;
      });
}

private Void handleRegistrationException(UI ui, AlertDialog pendingToast, String batchName, Throwable e) {
  ui.access(() -> {
    pendingToast.close();
    var failureToast = notificationFactory.toast("task.failed",
        new Object[]{"Registration of batch '%s'".formatted(batchName)},
        getLocale());
    failureToast.open();
  });
  return null;
}