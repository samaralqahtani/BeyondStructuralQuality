private void onRegisterBatchClicked() {
  var projectId = context.projectId().orElseThrow();
  var experimentId = context.experimentId().orElseThrow();
  var experiment = experimentInformationService.find(projectId.value(), experimentId)
      .orElseThrow();

  if (noExperimentGroupsInExperiment(experiment)) {
    return;
  }

  var projectOverview = projectInformationService.findOverview(projectId).orElseThrow();
  var dialog = new RegisterSampleBatchDialog(
      asyncProjectService,
      messageFactory,
      experimentId.value(),
      projectId.value(),
      projectOverview.projectCode(),
      uploadConfiguration);
  var ui = UI.getCurrent();

  dialog.addConfirmListener(event -> {
    var batchName = event.batchName();
    var sampleMetadata = new ArrayList<>(event.validatedSampleMetadata());
    var pendingToast = notificationFactory.pendingTaskToast(
        "task.in-progress",
        new Object[]{"Sample registration for batch %s".formatted(batchName)},
        getLocale());

    event.getSource().close();
    ui.access(pendingToast::open);

    sampleRegistrationServiceV2.registerSamples(
            sampleMetadata,
            projectId,
            batchName,
            new ExperimentReference(experimentId.value()))
        .orTimeout(5, TimeUnit.MINUTES)
        .whenComplete((ignored, failure) -> ui.access(() -> {
          pendingToast.close();

          if (failure != null) {
            log.error("Sample registration failed for batch '%s'".formatted(batchName), failure);
            notificationFactory.toast(
                "task.failed",
                new Object[]{"Registration of batch '%s'".formatted(batchName)},
                getLocale()).open();
            return;
          }

          setBatchAndSampleInformation();
          displayRegistrationSuccess(batchName);
        }));
  });

  dialog.addCancelListener(event -> showCancelConfirmationDialog(event.getSource()));
  dialog.setEscAction(() -> showCancelConfirmationDialog(dialog));
  dialog.open();
}