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
    
    configureDialogEventHandlers(registerSampleBatchDialog);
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

private void configureDialogEventHandlers(RegisterSampleBatchDialog dialog) {
    dialog.addConfirmListener(event -> handleBatchRegistrationConfirmation(event, dialog));
    dialog.addCancelListener(event -> showCancelConfirmationDialog(event.getSource()));
    dialog.setEscAction(() -> showCancelConfirmationDialog(dialog));
}

private void handleBatchRegistrationConfirmation(
        RegisterSampleBatchDialog.RegisterSampleBatchDialogConfirmEvent event, 
        RegisterSampleBatchDialog dialog) {
    ProjectId projectId = context.projectId().orElseThrow();
    ExperimentId experimentId = context.experimentId().orElseThrow();
    
    var sampleMetadata = new ArrayList<>(event.validatedSampleMetadata());
    dialog.close();
    
    UI ui = UI.getCurrent();
    var pendingToast = notificationFactory.pendingTaskToast("task.in-progress",
        new Object[]{"Sample registration for batch %s".formatted(event.batchName())},
        getLocale());
    ui.access(pendingToast::open);

    executeRegistrationTask(ui, pendingToast, sampleMetadata, projectId, experimentId, event.batchName());
}

private void executeRegistrationTask(UI ui, var pendingToast, ArrayList<?> sampleMetadata, 
        ProjectId projectId, ExperimentId experimentId, String batchName) {
    CompletableFuture<Void> registrationTask = sampleRegistrationServiceV2
        .registerSamples(sampleMetadata, projectId, batchName,
            new ExperimentReference(experimentId.value()))
        .orTimeout(5, TimeUnit.MINUTES);
        
    registrationTask
        .whenCompleteAsync((result, throwable) -> handleRegistrationCompletion(
            ui, pendingToast, batchName, throwable), ui)
        .thenRunAsync(() -> ui.access(this::setBatchAndSampleInformation), ui)
        .thenRunAsync(() -> ui.access(() -> {
            pendingToast.close();
            displayRegistrationSuccess(batchName);
        }), ui)
        .exceptionally(throwable -> {
            log.error(throwable.getMessage(), throwable);
            return null;
        });
}

private void handleRegistrationCompletion(UI ui, var pendingToast, String batchName, Throwable throwable) {
    if (throwable != null) {
        ui.access(() -> {
            pendingToast.close();
            notificationFactory.toast("task.failed",
                new Object[]{"Registration of batch '%s'".formatted(batchName)},
                getLocale()).open();
        });
    }
}