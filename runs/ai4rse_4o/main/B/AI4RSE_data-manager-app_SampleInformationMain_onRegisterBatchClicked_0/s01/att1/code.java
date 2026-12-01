private void onRegisterBatchClicked() {
    try {
        ProjectId projectId = getProjectIdFromContext();
        ExperimentId experimentId = getExperimentIdFromContext();
        Experiment experiment = fetchExperiment(projectId, experimentId);

        if (experiment.getExperimentalGroups().isEmpty()) {
            return;
        }

        ProjectOverview projectOverview = fetchProjectOverview(projectId);
        RegisterSampleBatchDialog registerSampleBatchDialog = createRegisterSampleBatchDialog(
                projectId, experimentId, projectOverview);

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

private Experiment fetchExperiment(ProjectId projectId, ExperimentId experimentId) {
    return experimentInformationService.find(projectId.value(), experimentId)
            .orElseThrow();
}

private ProjectOverview fetchProjectOverview(ProjectId projectId) {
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
    ui.access(pendingToast::open);

    CompletableFuture<Void> registrationTask = sampleRegistrationServiceV2
            .registerSamples(sampleMetadata, projectId, event.batchName(),
                    new ExperimentReference(experimentId.value()))
            .orTimeout(5, TimeUnit.MINUTES);

    handleRegistrationTask(registrationTask, event.batchName(), ui, pendingToast);
}

private void handleRegistrationTask(CompletableFuture<Void> registrationTask, String batchName, UI ui, Component pendingToast) {
    registrationTask
            .thenRun(() -> ui.access(this::setBatchAndSampleInformation))
            .thenRun(() -> ui.access(() -> {
                pendingToast.close();
                displayRegistrationSuccess(batchName);
            }))
            .exceptionally(e -> handleRegistrationException(e, batchName, ui, pendingToast));
}

private Void handleRegistrationException(Throwable e, String batchName, UI ui, Component pendingToast) {
    ui.access(() -> {
        pendingToast.close();
        notificationFactory.toast("task.failed",
                new Object[]{"Registration of batch '%s'".formatted(batchName)},
                getLocale()).open();
    });
    throw new HandledException(e);
}