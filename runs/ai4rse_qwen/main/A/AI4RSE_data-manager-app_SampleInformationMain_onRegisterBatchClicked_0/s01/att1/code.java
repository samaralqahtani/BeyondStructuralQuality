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
  
  RegisterSampleBatchDialog dialog = createRegisterSampleBatchDialog(projectId, experimentId, projectOverview);
  setupDialogEventHandlers(dialog, projectId, experimentId);
  dialog.open();
}

private RegisterSampleBatchDialog createRegisterSampleBatchDialog(ProjectId projectId, 
    ExperimentId experimentId, ProjectOverview projectOverview) {
  return new RegisterSampleBatchDialog(
      asyncProjectService, 
      messageFactory, 
      experimentId.value(),
      projectId.value(), 
      projectOverview.projectCode(),
      uploadConfiguration);
}

private void setupDialogEventHandlers(RegisterSampleBatchDialog dialog, 
    ProjectId projectId, ExperimentId experimentId) {
  UI ui = UI.getCurrent();
  
  dialog.addConfirmListener(event -> handleConfirmRegistration(event, ui, projectId, experimentId));
  dialog.addCancelListener(event -> showCancelConfirmationDialog(event.getSource()));
  dialog.setEscAction(() -> showCancelConfirmationDialog(dialog));
}

private void handleConfirmRegistration(ConfirmEvent event, UI ui, 
    ProjectId projectId, ExperimentId experimentId) {
  event.getSource().close();
  
  var pendingToast = notificationFactory.pendingTaskToast("task.in-progress",
      new Object[]{"Sample registration for batch %s".formatted(event.batchName())},
      getLocale());
  ui.access(pendingToast::open);

  CompletableFuture<Void> registrationTask = sampleRegistrationServiceV2
      .registerSamples(new ArrayList<>(event.validatedSampleMetadata()), 
          projectId, event.batchName(), new ExperimentReference(experimentId.value()))
      .orTimeout(5, TimeUnit.MINUTES);

  registrationTask
      .exceptionally(e -> handleRegistrationFailure(e, ui, pendingToast, event.batchName()))
      .thenRun(() -> ui.access(this::setBatchAndSampleInformation))
      .thenRun(() -> ui.access(() -> completeRegistrationSuccess(pendingToast, event.batchName())))
      .exceptionally(e -> rethrowException(e));
}

private Void handleRegistrationFailure(Throwable e, UI ui, 
    Notification pendingToast, String batchName) {
  ui.access(() -> {
    pendingToast.close();
    notificationFactory.toast("task.failed",
        new Object[]{"Registration of batch '%s'".formatted(batchName)},
        getLocale()).open();
  });
  throw new HandledException(e);
}

private void completeRegistrationSuccess(Notification pendingToast, String batchName) {
  pendingToast.close();
  displayRegistrationSuccess(batchName);
}

private Void rethrowException(Throwable e) {
  throw new HandledException(e);
}