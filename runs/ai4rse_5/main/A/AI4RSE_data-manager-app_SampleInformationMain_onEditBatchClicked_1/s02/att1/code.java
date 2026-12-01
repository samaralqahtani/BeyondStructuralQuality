private void onEditBatchClicked(EditBatchEvent event) {
  ProjectId projectId = context.projectId().orElseThrow();
  ExperimentId experimentId = context.experimentId().orElseThrow();

  if (!hasExperimentalGroups(projectId, experimentId)) {
    return;
  }

  ProjectOverview projectOverview = projectInformationService.findOverview(projectId)
      .orElseThrow();
  BatchId batchId = event.batchPreview().batchId();

  EditSampleBatchDialog dialog = createEditBatchDialog(
      projectId,
      experimentId,
      projectOverview,
      batchId,
      event.batchPreview().batchLabel());

  configureDialogListeners(dialog, projectId, experimentId, batchId);
  dialog.open();
}

private boolean hasExperimentalGroups(ProjectId projectId, ExperimentId experimentId) {
  return experimentInformationService.find(projectId.value(), experimentId)
      .orElseThrow()
      .getExperimentalGroups()
      .isEmpty() == false;
}

private EditSampleBatchDialog createEditBatchDialog(
    ProjectId projectId,
    ExperimentId experimentId,
    ProjectOverview projectOverview,
    BatchId batchId,
    String batchLabel) {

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

private void configureDialogListeners(
    EditSampleBatchDialog dialog,
    ProjectId projectId,
    ExperimentId experimentId,
    BatchId batchId) {

  UI ui = UI.getCurrent();

  dialog.addConfirmListener(event -> {
    String batchName = event.batchName();
    var sampleMetadata = new ArrayList<>(event.validatedSampleMetadata());
    var pendingToast = notificationFactory.pendingTaskToast(
        "task.in-progress",
        new Object[]{"Update for batch %s".formatted(batchName)},
        getLocale());

    event.getSource().close();
    ui.access(pendingToast::open);

    sampleRegistrationServiceV2.updateSamples(
            sampleMetadata,
            projectId,
            batchId,
            batchName,
            false,
            new ExperimentReference(experimentId.value()))
        .orTimeout(5, TimeUnit.MINUTES)
        .whenComplete((ignored, error) -> ui.access(() -> {
          pendingToast.close();

          if (error != null) {
            notificationFactory.toast(
                    "task.failed",
                    new String[]{"Update of batch '%s'".formatted(batchName)},
                    getLocale())
                .open();
            log.error("Failed to update batch '{}'", batchName, error);
            return;
          }

          setBatchAndSampleInformation();
          displayUpdateSuccess(batchName);
        }));
  });

  dialog.addCancelListener(event ->
      showCancelConfirmationDialog(event.getSource()));
  dialog.setEscAction(() ->
      showCancelConfirmationDialog(dialog));
}