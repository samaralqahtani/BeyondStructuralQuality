private void onRegisterBatchClicked() {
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
  UI ui = UI.getCurrent();

  RegisterSampleBatchDialog dialog = new RegisterSampleBatchDialog(
      asyncProjectService,
      messageFactory,
      experimentId.value(),
      projectId.value(),
      projectOverview.projectCode(),
      uploadConfiguration);

  dialog.addConfirmListener(event -> {
    String batchName = event.batchName();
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
        .whenComplete((result, error) -> ui.access(() -> {
          pendingToast.close();

          if (error != null) {
            log.error("Sample registration for batch '%s' failed".formatted(batchName), error);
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