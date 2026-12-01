private void onRegisterBatchClicked() {
    try {
        ProjectId projectId = getProjectIdFromContext();
        ExperimentId experimentId = getExperimentIdFromContext();
        Experiment experiment = getExperiment(projectId, experimentId);

        if (experiment.getExperimentalGroups().isEmpty()) {
            return;
        }

        ProjectOverview projectOverview = getProjectOverview(projectId);
        RegisterSampleBatchDialog registerSampleBatchDialog = createRegisterSampleBatchDialog(projectId, experimentId, projectOverview);

        setupDialogListeners(registerSampleBatchDialog, projectId, experimentId);
        registerSampleBatchDialog.open();
    } catch (HandledException e) {
        log.error(e.getMessage(), e);
    }
}

private ProjectId getProjectIdFromContext() {
    return context.projectId().orElseThrow();
}

private ExperimentId getExperimentIdFromContext() {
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
            asyncProjectService, messageFactory, experimentId.value(),
            projectId.value(), projectOverview.projectCode(),
            uploadConfiguration);
}

private void setupDialogListeners(RegisterSampleBatchDialog dialog, ProjectId projectId, ExperimentId experimentId) {
    UI ui = UI.getCurrent();

    dialog.addConfirmListener(event -> handleConfirmEvent(event, projectId, experimentId, ui));
    dialog.addCancelListener(event -> showCancelConfirmationDialog(event.getSource()));
    dialog.setEscAction(() -> showCancelConfirmationDialog(dialog));
}

private void handleConfirmEvent(RegisterSampleBatchDialog.ConfirmEvent event, ProjectId projectId, ExperimentId experimentId, UI ui) {
    var sampleMetadata = new ArrayList<>(event.validatedSampleMetadata());
    event.getSource().close();

    var pendingToast = notificationFactory.pendingTaskToast("task.in-progress",
            new Object[]{"Sample registration for batch %s".formatted(event.batchName())},
            getLocale());
    ui.access(() -> pendingToast.getElement().callJsFunction("open"));

    CompletableFuture<Void> registrationTask = sampleRegistrationServiceV2
            .registerSamples(sampleMetadata, projectId, event.batchName(),
                    new ExperimentReference(experimentId.value()))
            .orTimeout(5, TimeUnit.MINUTES);

    handleRegistrationTask(registrationTask, event, ui, pendingToast);
}

private void handleRegistrationTask(CompletableFuture<Void> registrationTask, RegisterSampleBatchDialog.ConfirmEvent event, UI ui, Component pendingToast) {
    registrationTask
            .exceptionally(e -> handleRegistrationFailure(e, event, ui, pendingToast))
            .thenRun(() -> ui.access(this::setBatchAndSampleInformation))
            .thenRun(() -> ui.access(() -> {
                pendingToast.getElement().callJsFunction("close");
                displayRegistrationSuccess(event.batchName());
            }))
            .exceptionally(e -> {
                throw new HandledException(e);
            });
}

private Void handleRegistrationFailure(Throwable e, RegisterSampleBatchDialog.ConfirmEvent event, UI ui, Component pendingToast) {
    ui.access(() -> {
        pendingToast.getElement().callJsFunction("close");
        notificationFactory.toast("task.failed",
                new Object[]{"Registration of batch '%s'".formatted(event.batchName())},
                getLocale()).open();
    });
    throw new HandledException(e);
}