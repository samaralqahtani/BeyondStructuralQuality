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
    var sampleMetadata = new ArrayList<>(confirmEvent.validatedSampleMetadata());
    confirmEvent.getSource().close();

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
        .whenComplete((unused, failure) -> ui.access(() -> {
          pendingToast.close();

          if (failure != null) {
            log.error("Updating batch '%s' failed".formatted(batchName), failure);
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

  dialog.addCancelListener(
      cancelEvent -> showCancelConfirmationDialog(cancelEvent.getSource()));
  dialog.setEscAction(() -> showCancelConfirmationDialog(dialog));
  dialog.open();
}