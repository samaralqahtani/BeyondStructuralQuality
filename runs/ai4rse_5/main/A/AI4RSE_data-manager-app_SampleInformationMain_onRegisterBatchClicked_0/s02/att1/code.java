private void onRegisterBatchClicked() {
  ProjectId projectId = context.projectId().orElseThrow();
  ExperimentId experimentId = context.experimentId().orElseThrow();

  if (!hasExperimentalGroups(projectId, experimentId)) {
    return;
  }

  RegisterSampleBatchDialog dialog = createRegisterSampleBatchDialog(projectId, experimentId);
  configureDialogListeners(dialog, projectId, experimentId, UI.getCurrent());
  dialog.open();
}

private boolean hasExperimentalGroups(ProjectId projectId, ExperimentId experimentId) {
  return experimentInformationService.find(projectId.value(), experimentId)
      .orElseThrow()
      .getExperimentalGroups()
      .isEmpty() == false;
}

private RegisterSampleBatchDialog createRegisterSampleBatchDialog(
    ProjectId projectId,
    ExperimentId experimentId) {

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

private void configureDialogListeners(
    RegisterSampleBatchDialog dialog,
    ProjectId projectId,
    ExperimentId experimentId,
    UI ui) {

  dialog.addConfirmListener(event -> {
    String batchName = event.batchName();
    var sampleMetadata = new ArrayList<>(event.validatedSampleMetadata());

    event.getSource().close();

    var pendingToast = notificationFactory.pendingTaskToast(
        "task.in-progress",
        new Object[]{"Sample registration for batch %s".formatted(batchName)},
        getLocale());

    ui.access(pendingToast::open);

    CompletableFuture<Void> registrationTask = sampleRegistrationServiceV2
        .registerSamples(
            sampleMetadata,
            projectId,
            batchName,
            new ExperimentReference(experimentId.value()))
        .orTimeout(5, TimeUnit.MINUTES);

    registrationTask.whenComplete((ignored, failure) ->
        ui.access(() -> {
          pendingToast.close();

          if (failure != null) {
            displayRegistrationFailure(batchName, failure);
            return;
          }

          setBatchAndSampleInformation();
          displayRegistrationSuccess(batchName);
        }));
  });

  dialog.addCancelListener(event ->
      showCancelConfirmationDialog(event.getSource()));
  dialog.setEscAction(() -> showCancelConfirmationDialog(dialog));
}

private void displayRegistrationFailure(String batchName, Throwable failure) {
  notificationFactory.toast(
      "task.failed",
      new Object[]{"Registration of batch '%s'".formatted(batchName)},
      getLocale())
      .open();

  log.error("Sample registration failed for batch '{}'", batchName, failure);
}