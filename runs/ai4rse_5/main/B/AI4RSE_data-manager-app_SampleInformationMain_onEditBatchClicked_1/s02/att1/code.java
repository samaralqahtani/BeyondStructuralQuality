private void onEditBatchClicked(EditBatchEvent event) {
  ProjectId projectId = context.projectId().orElseThrow();
  ExperimentId experimentId = context.experimentId().orElseThrow();

  if (hasNoExperimentalGroups(projectId, experimentId)) {
    return;
  }

  ProjectOverview projectOverview = projectInformationService.findOverview(projectId)
      .orElseThrow();
  BatchId batchId = event.batchPreview().batchId();

  var dialog = new EditSampleBatchDialog(
      asyncProjectService,
      messageFactory,
      batchId,
      event.batchPreview().batchLabel(),
      experimentId.value(),
      projectId.value(),
      projectOverview.projectCode(),
      sampleValidationService,
      uploadConfiguration);

  UI ui = UI.getCurrent();
  dialog.addConfirmListener(confirmEvent -> {
    String batchName = confirmEvent.batchName();
    var pendingToast = notificationFactory.pendingTaskToast(
        "task.in-progress",
        new Object[]{"Update for batch %s".formatted(batchName)},
        getLocale());

    confirmEvent.getSource().close();
    pendingToast.open();

    sampleRegistrationServiceV2.updateSamples(
            new ArrayList<>(confirmEvent.validatedSampleMetadata()),
            projectId,
            batchId,
            batchName,
            false,
            new ExperimentReference(experimentId.value()))
        .orTimeout(5, TimeUnit.MINUTES)
        .whenComplete((ignored, failure) -> ui.access(() -> {
          pendingToast.close();
          if (failure == null) {
            setBatchAndSampleInformation();
            displayUpdateSuccess(batchName);
          } else {
            notificationFactory.toast(
                    "task.failed",
                    new String[]{"Update of batch '%s'".formatted(batchName)},
                    getLocale())
                .open();
            log.error("Updating batch '%s' failed".formatted(batchName), failure);
          }
        }));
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