private void onRegisterBatchClicked() {
    ProjectId projectId = context.projectId().orElseThrow();
    ExperimentId experimentId = context.experimentId().orElseThrow();

    Experiment experiment = experimentInformationService.find(projectId.value(), experimentId)
        .orElseThrow();

    if (experiment.getExperimentalGroups().isEmpty()) {
        return;
    }
    
    ProjectOverview projectOverview = projectInformationService.findOverview(projectId)
        .orElseThrow();
        
    RegisterSampleBatchDialog registerSampleBatchDialog = createRegisterSampleBatchDialog(
        projectId, experimentId, projectOverview);
    
    setupDialogEventHandlers(registerSampleBatchDialog);
    registerSampleBatchDialog.open();
}

private RegisterSampleBatchDialog createRegisterSampleBatchDialog(ProjectId projectId, 
        ExperimentId experimentId, ProjectOverview projectOverview) {
    return new RegisterSampleBatchDialog(
        asyncProjectService, 
        messageFactory, 
        experimentId.value(),
        projectId.value(), 
        projectOverview.projectCode(),
        uploadConfiguration);
}

private void setupDialogEventHandlers(RegisterSampleBatchDialog dialog) {
    dialog.addConfirmListener(event -> handleBatchRegistrationConfirmation(event, dialog));
    dialog.addCancelListener(event -> showCancelConfirmationDialog(event.getSource()));
    dialog.setEscAction(() -> showCancelConfirmationDialog(dialog));
}

private void handleBatchRegistrationConfirmation(
        RegisterSampleBatchDialog.ConfirmEvent event, 
        RegisterSampleBatchDialog dialog) {
    
    ProjectId projectId = context.projectId().orElseThrow();
    ExperimentId experimentId = context.experimentId().orElseThrow();
    
    dialog.close();
    
    UI ui = UI.getCurrent();
    var pendingToast = notificationFactory.pendingTaskToast("task.in-progress",
        new Object[]{"Sample registration for batch %s".formatted(event.batchName())},
        getLocale());
    ui.access(pendingToast::open);

    CompletableFuture<Void> registrationTask = sampleRegistrationServiceV2
        .registerSamples(
            new ArrayList<>(event.validatedSampleMetadata()), 
            projectId, 
            event.batchName(),
            new ExperimentReference(experimentId.value()))
        .orTimeout(5, TimeUnit.MINUTES);
        
    handleRegistrationCompletion(registrationTask, ui, pendingToast, event.batchName());
}

private void handleRegistrationCompletion(CompletableFuture<Void> registrationTask, 
        UI ui, 
        AlertDialog pendingToast, 
        String batchName) {
    
    try {
        registrationTask
            .exceptionally(e -> handleRegistrationError(ui, pendingToast, batchName, e))
            .thenRun(() -> ui.access(this::setBatchAndSampleInformation))
            .thenRun(() -> ui.access(() -> {
                pendingToast.close();
                displayRegistrationSuccess(batchName);
            }))
            .exceptionally(e -> rethrowException(e));
    } catch (HandledException e) {
        log.error(e.getMessage(), e);
    }
}

private Void handleRegistrationError(UI ui, AlertDialog pendingToast, String batchName, Throwable e) {
    ui.access(() -> {
        pendingToast.close();
        notificationFactory.toast("task.failed",
            new Object[]{"Registration of batch '%s'".formatted(batchName)},
            getLocale()).open();
    });
    throw new HandledException(e);
}

private Void rethrowException(Throwable e) {
    throw new HandledException(e);
}