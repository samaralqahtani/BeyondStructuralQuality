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
      
  setupDialogEventHandlers(registerSampleBatchDialog);
  registerSampleBatchDialog.open();
}

private RegisterSampleBatchDialog createRegisterSampleBatchDialog(
    ProjectId projectId, ExperimentId experimentId, ProjectOverview projectOverview) {
  return new RegisterSampleBatchDialog(
      asyncProjectService, messageFactory, experimentId.value(),
      projectId.value(), projectOverview.projectCode(),
      uploadConfiguration);
}

private void setupDialogEventHandlers(RegisterSampleBatchDialog dialog) {
  dialog.addConfirmListener(event -> 
      handleBatchRegistrationConfirmation(event));
  dialog.addCancelListener(
      event -> showCancelConfirmationDialog(event.getSource()));
  dialog.setEscAction(
      () -> showCancelConfirmationDialog(dialog));
}

private void handleBatchRegistrationConfirmation(
    RegisterSampleBatchDialog.RegisterSampleBatchEvent event) {
  event.getSource().close();
  
  UI ui = UI.getCurrent();
  var pendingToast = createPendingToast(ui, event.batchName());
  ui.access(pendingToast::open);

  CompletableFuture<Void> registrationTask = createRegistrationTask(event);
      
  registrationTask
      .whenCompleteAsync((result, exception) -> 
          handleRegistrationOutcome(ui, pendingToast, event.batchName(), exception))
      .thenRun(() -> ui.access(this::setBatchAndSampleInformation))
      .thenRun(() -> ui.access(() -> {
        pendingToast.close();
        displayRegistrationSuccess(event.batchName());
      }));
}

private life.qbic.datamanager.views.general.Toast createPendingToast(UI ui, String batchName) {
  return notificationFactory.pendingTaskToast("task.in-progress",
      new Object[]{"Sample registration for batch %s".formatted(batchName)},
      getLocale());
}

private CompletableFuture<Void> createRegistrationTask(
    RegisterSampleBatchDialog.RegisterSampleBatchEvent event) {
  ProjectId projectId = context.projectId().orElseThrow();
  ExperimentId experimentId = context.experimentId().orElseThrow();
  
  return sampleRegistrationServiceV2
      .registerSamples(
          new ArrayList<>(event.validatedSampleMetadata()), 
          projectId, 
          event.batchName(),
          new ExperimentReference(experimentId.value()))
      .orTimeout(5, TimeUnit.MINUTES);
}

private void handleRegistrationOutcome(UI ui, 
    life.qbic.datamanager.views.general.Toast pendingToast, 
    String batchName, Throwable exception) {
  if (exception != null) {
    handleRegistrationFailure(ui, pendingToast, batchName, exception);
  }
}

private void handleRegistrationFailure(UI ui, 
    life.qbic.datamanager.views.general.Toast pendingToast, 
    String batchName, Throwable exception) {
  ui.access(() -> {
    pendingToast.close();
    notificationFactory.toast("task.failed",
        new Object[]{"Registration of batch '%s'".formatted(batchName)},
        getLocale()).open();
  });
  log.error("Batch registration failed", exception);
}