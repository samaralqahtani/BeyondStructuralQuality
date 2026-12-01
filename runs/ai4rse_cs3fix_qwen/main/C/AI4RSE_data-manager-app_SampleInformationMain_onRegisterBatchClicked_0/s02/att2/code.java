private void onRegisterBatchClicked() {
  ProjectId projectId = context.projectId().orElseThrow();
  ExperimentId experimentId = context.experimentId().orElseThrow();

  Experiment experiment = experimentInformationService.find(projectId.value(), experimentId)
      .orElseThrow();

  if (experiment.getExperimentalGroups().isEmpty()) {
    return;
  }
  
  RegisterSampleBatchDialog dialog = createRegisterSampleBatchDialog(projectId, experimentId);
  setupDialogListeners(dialog, projectId, experimentId);
  dialog.open();
}

private RegisterSampleBatchDialog createRegisterSampleBatchDialog(ProjectId projectId, ExperimentId experimentId) {
  Experiment experiment = experimentInformationService.find(projectId.value(), experimentId)
      .orElseThrow();
  ProjectOverview projectOverview = projectInformationService.findOverview(projectId)
      .orElseThrow();
      
  return new RegisterSampleBatchDialog(
      asyncProjectService, 
      messageFactory, 
      experimentId.value(),
      projectId.value(), 
      projectOverview.projectCode(),
      uploadConfiguration);
}

private void setupDialogListeners(RegisterSampleBatchDialog dialog, ProjectId projectId, ExperimentId experimentId) {
  UI ui = UI.getCurrent();
  
  dialog.addConfirmListener(event -> {
    handleBatchRegistration(event, dialog, ui, projectId, experimentId);
  });
  
  dialog.addCancelListener(event -> showCancelConfirmationDialog(event.getSource()));
  dialog.setEscAction(() -> showCancelConfirmationDialog(dialog));
}

private void handleBatchRegistration(RegisterSampleBatchDialog.ConfirmEvent event, 
                                    RegisterSampleBatchDialog dialog, 
                                    UI ui, 
                                    ProjectId projectId, 
                                    ExperimentId experimentId) {
  event.getSource().close();
  
  var pendingToast = notificationFactory.pendingTaskToast("task.in-progress",
      new Object[]{"Sample registration for batch %s".formatted(event.batchName())},
      getLocale());
  ui.access(pendingToast::open);

  CompletableFuture<Void> registrationTask = sampleRegistrationServiceV2
      .registerSamples(new ArrayList<>(event.validatedSampleMetadata()), 
                       projectId, 
                       event.batchName(),
                       new ExperimentReference(experimentId.value()))
      .orTimeout(5, TimeUnit.MINUTES);
      
  handleRegistrationCompletion(registrationTask, ui, pendingToast, event.batchName());
}

private void handleRegistrationCompletion(CompletableFuture<Void> registrationTask, 
                                        UI ui, 
                                        com.vaadin.flow.component.notification.Notification pendingToast, 
                                        String batchName) {
  try {
    registrationTask
        .exceptionally(e -> handleRegistrationException(e, ui, pendingToast, batchName))
        .thenRun(() -> ui.access(this::setBatchAndSampleInformation))
        .thenRun(() -> ui.access(() -> {
          pendingToast.close();
          displayRegistrationSuccess(batchName);
        }))
        .exceptionally(e -> {
          throw new RuntimeException(e); // Use standard exception instead of undefined HandledException
        });
  } catch (RuntimeException e) {
    log.error(e.getMessage(), e);
  }
}

private Void handleRegistrationException(Throwable e, UI ui, com.vaadin.flow.component.notification.Notification pendingToast, String batchName) {
  ui.access(() -> {
    pendingToast.close();
    notificationFactory.toast("task.failed",
        new Object[]{"Registration of batch '%s'".formatted(batchName)},
        getLocale()).open();
  });
  throw new RuntimeException(e); // Use standard exception instead of undefined HandledException
}