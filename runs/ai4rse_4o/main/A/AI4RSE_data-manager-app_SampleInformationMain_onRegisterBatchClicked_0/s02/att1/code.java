private void onRegisterBatchClicked() {
    ProjectId projectId = getProjectId();
    ExperimentId experimentId = getExperimentId();
    Experiment experiment = getExperiment(projectId, experimentId);

    if (experiment.getExperimentalGroups().isEmpty()) {
        return;
    }

    ProjectOverview projectOverview = getProjectOverview(projectId);
    RegisterSampleBatchDialog registerSampleBatchDialog = createRegisterSampleBatchDialog(projectId, experimentId, projectOverview);

    UI ui = UI.getCurrent();
    registerSampleBatchDialog.addConfirmListener(event -> handleConfirmEvent(event, projectId, experimentId, ui));
    registerSampleBatchDialog.addCancelListener(event -> showCancelConfirmationDialog(event.getSource()));
    registerSampleBatchDialog.setEscAction(() -> showCancelConfirmationDialog(registerSampleBatchDialog));
    registerSampleBatchDialog.open();
}

private ProjectId getProjectId() {
    return context.projectId().orElseThrow();
}

private ExperimentId getExperimentId() {
    return context.experimentId().orElseThrow();
}

private Experiment getExperiment(ProjectId projectId, ExperimentId experimentId) {
    return experimentInformationService.find(projectId.value(), experimentId).orElseThrow();
}

private ProjectOverview getProjectOverview(ProjectId projectId) {
    return projectInformationService.findOverview(projectId).orElseThrow();
}

private RegisterSampleBatchDialog createRegisterSampleBatchDialog(ProjectId projectId, ExperimentId experimentId, ProjectOverview projectOverview) {
    return new RegisterSampleBatchDialog(
        asyncProjectService,
        messageFactory,
        experimentId.value(),
        projectId.value(),
        projectOverview.projectCode(),
        uploadConfiguration
    );
}

private void handleConfirmEvent(RegisterSampleBatchDialog.ConfirmEvent event, ProjectId projectId, ExperimentId experimentId, UI ui) {
    var sampleMetadata = new ArrayList<>(event.validatedSampleMetadata());
    event.getSource().close();

    var pendingToast = notificationFactory.pendingTaskToast(
        "task.in-progress",
        new Object[]{"Sample registration for batch %s".formatted(event.batchName())},
        getLocale()
    );
    ui.access(pendingToast::open);

    CompletableFuture<Void> registrationTask = sampleRegistrationServiceV2
        .registerSamples(sampleMetadata, projectId, event.batchName(), new ExperimentReference(experimentId.value()))
        .orTimeout(5, TimeUnit.MINUTES);

    handleRegistrationTask(registrationTask, event, ui, pendingToast);
}

private void handleRegistrationTask(CompletableFuture<Void> registrationTask, RegisterSampleBatchDialog.ConfirmEvent event, UI ui, Notification pendingToast) {
    registrationTask
        .exceptionally(e -> handleRegistrationException(e, ui, pendingToast, event.batchName()))
        .thenRun(() -> ui.access(this::setBatchAndSampleInformation))
        .thenRun(() -> ui.access(() -> handleRegistrationSuccess(event.batchName(), pendingToast)))
        .exceptionally(e -> {
            throw new HandledException(e);
        });
}

private Void handleRegistrationException(Throwable e, UI ui, Notification pendingToast, String batchName) {
    ui.access(() -> {
        pendingToast.close();
        notificationFactory.toast(
            "task.failed",
            new Object[]{"Registration of batch '%s'".formatted(batchName)},
            getLocale()
        ).open();
    });
    throw new HandledException(e);
}

private void handleRegistrationSuccess(String batchName, Notification pendingToast) {
    pendingToast.close();
    displayRegistrationSuccess(batchName);
}