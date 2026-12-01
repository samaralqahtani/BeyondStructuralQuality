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
    
    setupDialogEventHandlers(registerSampleBatchDialog, projectId, experimentId);
    registerSampleBatchDialog.open();
}

private RegisterSampleBatchDialog createRegisterSampleBatchDialog(ProjectId projectId, 
        ExperimentId experimentId, ProjectOverview projectOverview) {
    return new RegisterSampleBatchDialog(
        asyncProjectService, messageFactory, experimentId.value(),
        projectId.value(), projectOverview.projectCode(), uploadConfiguration);
}

private void setupDialogEventHandlers(RegisterSampleBatchDialog dialog, ProjectId projectId, 
        ExperimentId experimentId) {
    UI ui = UI.getCurrent();
    
    dialog.addConfirmListener(event -> handleBatchRegistrationConfirmation(
        event, ui, projectId, experimentId));
    dialog.addCancelListener(event -> showCancelConfirmationDialog(event.getSource()));
    dialog.setEscAction(() -> showCancelConfirmationDialog(dialog));
}

private void handleBatchRegistrationConfirmation(RegisterSampleBatchDialog.ConfirmEvent event, 
        UI ui, ProjectId projectId, ExperimentId experimentId) {
    
    event.getSource().close();
    
    var pendingToast = notificationFactory.pendingTaskToast("task.in-progress",
        new Object[]{"Sample registration for batch %s".formatted(event.batchName())},
        getLocale());
    ui.access(pendingToast::open);

    CompletableFuture<Void> registrationTask = sampleRegistrationServiceV2
        .registerSamples(new ArrayList<>(event.validatedSampleMetadata()), 
                        projectId, event.batchName(),
                        new ExperimentReference(experimentId.value()))
        .orTimeout(5, TimeUnit.MINUTES);
        
    handleRegistrationTaskCompletion(registrationTask, ui, pendingToast, event.batchName());
}

private void handleRegistrationTaskCompletion(CompletableFuture<Void> registrationTask, 
        UI ui, life.qbic.datamanager.views.notifications.Toast pendingToast, String batchName) {
    registrationTask
        .exceptionally(e -> {
            ui.access(() -> {
                pendingToast.close();
                notificationFactory.toast("task.failed",
                    new Object[]{"Registration of batch '%s'".formatted(batchName)},
                    getLocale()).open();
            });
            return null;
        })
        .thenRun(() -> ui.access(this::setBatchAndSampleInformation))
        .thenRun(() -> ui.access(() -> {
            if (pendingToast != null) {
                pendingToast.close();
            }
            displayRegistrationSuccess(batchName);
        }));
}