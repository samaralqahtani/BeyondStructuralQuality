private void onRegisterBatchClicked() {
    ProjectId projectId = getProjectId();
    ExperimentId experimentId = getExperimentId();

    Experiment experiment = getExperiment(projectId, experimentId);
    if (experiment.getExperimentalGroups().isEmpty()) {
        return;
    }

    ProjectOverview projectOverview = getProjectOverview(projectId);
    RegisterSampleBatchDialog registerSampleBatchDialog = createRegisterSampleBatchDialog(projectId, experimentId, projectOverview);

    registerSampleBatchDialog.addConfirmListener(event -> handleBatchRegistration(event, projectId, experimentId));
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
    return experimentInformationService.find(projectId.value(), experimentId)
            .orElseThrow();
}

private ProjectOverview getProjectOverview(ProjectId projectId) {
    return projectInformationService.findOverview(projectId)
            .orElseThrow();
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

private void handleBatchRegistration(RegisterSampleBatchDialog.ConfirmEvent event, ProjectId projectId, ExperimentId experimentId) {
    var sampleMetadata = new ArrayList<>(event.validatedSampleMetadata());
    event.getSource().close();

    UI ui = UI.getCurrent();
    var pendingToast = createPendingToast(event.batchName());
    ui.access(pendingToast::open);

    CompletableFuture<Void> registrationTask = initiateSampleRegistration(sampleMetadata, projectId, experimentId, event.batchName());
    handleRegistrationTask(registrationTask, ui, pendingToast, event.batchName());
}

private Notification createPendingToast(String batchName) {
    return notificationFactory.pendingTaskToast(
            "task.in-progress",
            new Object[]{"Sample registration for batch %s".formatted(batchName)},
            getLocale()
    );
}

private CompletableFuture<Void> initiateSampleRegistration(List<SampleMetadata> sampleMetadata, ProjectId projectId, ExperimentId experimentId, String batchName) {
    return sampleRegistrationServiceV2.registerSamples(
            sampleMetadata,
            projectId,
            batchName,
            new ExperimentReference(experimentId.value())
    ).orTimeout(5, TimeUnit.MINUTES);
}

private void handleRegistrationTask(CompletableFuture<Void> registrationTask, UI ui, Notification pendingToast, String batchName) {
    registrationTask
            .exceptionally(e -> handleRegistrationException(ui, pendingToast, batchName, e))
            .thenRun(() -> ui.access(this::setBatchAndSampleInformation))
            .thenRun(() -> ui.access(() -> handleRegistrationSuccess(ui, pendingToast, batchName)))
            .exceptionally(e -> propagateException(e));
}

private Void handleRegistrationException(UI ui, Notification pendingToast, String batchName, Throwable e) {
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

private void handleRegistrationSuccess(UI ui, Notification pendingToast, String batchName) {
    pendingToast.close();
    displayRegistrationSuccess(batchName);
}

private Void propagateException(Throwable e) {
    throw new HandledException(e);
}