private void onRegisterBatchClicked() {
  ProjectId projectId = context.projectId().orElseThrow();
  ExperimentId experimentId = context.experimentId().orElseThrow();

  Experiment experiment = experimentInformationService
      .find(projectId.value(), experimentId)
      .orElseThrow();

  if (experiment.getExperimentalGroups().isEmpty()) {
    return;
  }

  ProjectOverview projectOverview = projectInformationService
      .findOverview(projectId)
      .orElseThrow();

  RegisterSampleBatchDialog dialog = new RegisterSampleBatchDialog(
      asyncProjectService,
      messageFactory,
      experimentId.value(),
      projectId.value(),
      projectOverview.projectCode(),
      uploadConfiguration);

  UI ui = UI.getCurrent();

  dialog.addConfirmListener(event -> {
    String batchName = event.batchName();
    var sampleMetadata = new ArrayList<>(event.validatedSampleMetadata());
    var pendingToast = notificationFactory.pendingTaskToast(
        "task.in-progress",
        new Object[]{"Sample registration for batch %s".formatted(batchName)},
        getLocale());

    event.getSource().close();
    ui.access(pendingToast::open);

    CompletableFuture<Void> registrationTask = sampleRegistrationServiceV2
        .registerSamples(
            sampleMetadata,
            projectId,
            batchName,
            new ExperimentReference(experimentId.value()))
        .orTimeout(5, TimeUnit.MINUTES);

    observeRegistration(
        registrationTask,
        () -> ui.access(() -> {
          setBatchAndSampleInformation();
          pendingToast.close();
          displayRegistrationSuccess(batchName);
        }),
        error -> {
          log.error("Registration of batch '{}' failed", batchName, error);
          ui.access(() -> {
            pendingToast.close();
            notificationFactory.toast(
                "task.failed",
                new Object[]{"Registration of batch '%s'".formatted(batchName)},
                getLocale()).open();
          });
        });
  });

  dialog.addCancelListener(event ->
      showCancelConfirmationDialog(event.getSource()));
  dialog.setEscAction(() -> showCancelConfirmationDialog(dialog));
  dialog.open();
}

private void observeRegistration(
    CompletableFuture<Void> registrationTask,
    Runnable onSuccess,
    java.util.function.Consumer<Throwable> onFailure) {

  registrationTask
      .thenRun(onSuccess)
      .whenComplete((ignored, error) -> {
        if (error != null) {
          onFailure.accept(error);
        }
      });
}