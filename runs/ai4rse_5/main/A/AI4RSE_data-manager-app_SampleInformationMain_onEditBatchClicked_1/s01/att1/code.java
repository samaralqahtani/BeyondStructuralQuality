private void onEditBatchClicked(EditBatchEvent event) {
  ProjectId projectId = context.projectId().orElseThrow();
  ExperimentId experimentId = context.experimentId().orElseThrow();

  if (hasNoExperimentalGroups(projectId, experimentId)) {
    return;
  }

  BatchId batchId = event.batchPreview().batchId();
  EditSampleBatchDialog dialog = createEditBatchDialog(
      projectId,
      experimentId,
      batchId,
      event.batchPreview().batchLabel());

  UI ui = UI.getCurrent();
  ExperimentReference experimentReference = new ExperimentReference(experimentId.value());

  dialog.addConfirmListener(confirmEvent -> {
    String batchName = confirmEvent.batchName();
    var sampleMetadata = new ArrayList<>(confirmEvent.validatedSampleMetadata());

    confirmEvent.getSource().close();

    var pendingToast = notificationFactory.pendingTaskToast(
        "task.in-progress",
        new Object[]{"Update for batch %s".formatted(batchName)},
        getLocale());

    ui.access(pendingToast::open);

    CompletableFuture<Void> editTask = sampleRegistrationServiceV2.updateSamples(
            sampleMetadata,
            projectId,
            batchId,
            batchName,
            false,
            experimentReference)
        .orTimeout(5, TimeUnit.MINUTES);

    handleEditCompletion(
        editTask,
        ui,
        () -> {
          setBatchAndSampleInformation();
          pendingToast.close();
          displayUpdateSuccess(batchName);
        },
        () -> {
          pendingToast.close();
          notificationFactory.toast(
                  "task.failed",
                  new String[]{"Update of batch '%s'".formatted(batchName)},
                  getLocale())
              .open();
        });
  });

  dialog.addCancelListener(cancelEvent ->
      showCancelConfirmationDialog(cancelEvent.getSource()));
  dialog.setEscAction(() -> showCancelConfirmationDialog(dialog));
  dialog.open();
}

private boolean hasNoExperimentalGroups(ProjectId projectId, ExperimentId experimentId) {
  return experimentInformationService.find(projectId.value(), experimentId)
      .orElseThrow()
      .getExperimentalGroups()
      .isEmpty();
}

private EditSampleBatchDialog createEditBatchDialog(
    ProjectId projectId,
    ExperimentId experimentId,
    BatchId batchId,
    String batchLabel) {

  ProjectOverview projectOverview = projectInformationService.findOverview(projectId)
      .orElseThrow();

  return new EditSampleBatchDialog(
      asyncProjectService,
      messageFactory,
      batchId,
      batchLabel,
      experimentId.value(),
      projectId.value(),
      projectOverview.projectCode(),
      sampleValidationService,
      uploadConfiguration);
}

private void handleEditCompletion(
    CompletableFuture<Void> editTask,
    UI ui,
    Runnable successAction,
    Runnable failureAction) {

  editTask.whenComplete((ignored, failure) -> {
    if (failure == null) {
      ui.access(successAction);
      return;
    }

    log.error("Failed to update sample batch", failure);
    ui.access(failureAction);
  });
}