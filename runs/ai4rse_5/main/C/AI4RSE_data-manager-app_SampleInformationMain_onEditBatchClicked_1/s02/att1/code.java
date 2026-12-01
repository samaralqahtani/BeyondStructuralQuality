private void onEditBatchClicked(EditBatchEvent event) {
  ProjectId projectId = context.projectId().orElseThrow();
  ExperimentId experimentId = context.experimentId().orElseThrow();
  Experiment experiment = experimentInformationService
      .find(projectId.value(), experimentId)
      .orElseThrow();

  if (noExperimentGroupsInExperiment(experiment)) {
    return;
  }

  ProjectOverview projectOverview = projectInformationService.findOverview(projectId)
      .orElseThrow();
  EditSampleBatchDialog dialog = createEditSampleBatchDialog(
      event, projectId, experimentId, projectOverview);

  configureEditBatchDialog(dialog, projectId, experimentId, event.batchPreview().batchId());
  dialog.open();
}

private EditSampleBatchDialog createEditSampleBatchDialog(
    EditBatchEvent event,
    ProjectId projectId,
    ExperimentId experimentId,
    ProjectOverview projectOverview) {
  var batchPreview = event.batchPreview();

  return new EditSampleBatchDialog(
      asyncProjectService,
      messageFactory,
      batchPreview.batchId(),
      batchPreview.batchLabel(),
      experimentId.value(),
      projectId.value(),
      projectOverview.projectCode(),
      sampleValidationService,
      uploadConfiguration);
}

private void configureEditBatchDialog(
    EditSampleBatchDialog dialog,
    ProjectId projectId,
    ExperimentId experimentId,
    BatchId batchId) {
  UI ui = UI.getCurrent();

  dialog.addConfirmListener(event -> {
    String batchName = event.batchName();
    var sampleMetadata = new ArrayList<>(event.validatedSampleMetadata());

    event.getSource().close();

    var pendingToast = notificationFactory.pendingTaskToast(
        "task.in-progress",
        new Object[]{"Update for batch %s".formatted(batchName)},
        getLocale());

    ui.access(pendingToast::open);

    sampleRegistrationServiceV2.updateSamples(
            sampleMetadata,
            projectId,
            batchId,
            batchName,
            false,
            new ExperimentReference(experimentId.value()))
        .orTimeout(5, TimeUnit.MINUTES)
        .thenRun(() -> ui.access(() -> {
          setBatchAndSampleInformation();
          pendingToast.close();
          displayUpdateSuccess(batchName);
        }))
        .exceptionally(error -> {
          log.error("Updating batch '%s' failed.".formatted(batchName), error);
          ui.access(() -> {
            pendingToast.close();
            notificationFactory.toast(
                    "task.failed",
                    new String[]{"Update of batch '%s'".formatted(batchName)},
                    getLocale())
                .open();
          });
          return null;
        });
  });

  dialog.addCancelListener(event -> showCancelConfirmationDialog(event.getSource()));
  dialog.setEscAction(() -> showCancelConfirmationDialog(dialog));
}