private void onEditBatchClicked(EditBatchEvent editBatchEvent) {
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
  BatchId batchId = editBatchEvent.batchPreview().batchId();

  var dialog = new EditSampleBatchDialog(
      asyncProjectService,
      messageFactory,
      batchId,
      editBatchEvent.batchPreview().batchLabel(),
      experimentId.value(),
      projectId.value(),
      projectOverview.projectCode(),
      sampleValidationService,
      uploadConfiguration);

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
        .whenComplete((ignored, failure) -> ui.access(() -> {
          pendingToast.close();

          if (failure != null) {
            log.error(failure.getMessage(), failure);
            notificationFactory.toast(
                    "task.failed",
                    new String[]{"Update of batch '%s'".formatted(batchName)},
                    getLocale())
                .open();
            return;
          }

          setBatchAndSampleInformation();
          displayUpdateSuccess(batchName);
        }));
  });

  dialog.addCancelListener(event -> showCancelConfirmationDialog(event.getSource()));
  dialog.setEscAction(() -> showCancelConfirmationDialog(dialog));
  dialog.open();
}