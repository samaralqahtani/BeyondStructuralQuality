private void onRegisterBatchClicked() {
    ProjectId projectId = context.projectId().orElseThrow();
    ExperimentId experimentId = context.experimentId().orElseThrow();
    Experiment experiment = experimentInformationService.find(projectId.value(), experimentId).orElseThrow();
    
    if (experiment.getExperimentalGroups().isEmpty()) {
      return;
    }
    
    ProjectOverview projectOverview = projectInformationService.findOverview(projectId).orElseThrow();
    RegisterSampleBatchDialog registerSampleBatchDialog = createRegisterSampleBatchDialog(
        projectId, experimentId, projectOverview);
    
    setupDialogEventHandlers(registerSampleBatchDialog, projectId, experimentId);
    registerSampleBatchDialog.open();
}

private RegisterSampleBatchDialog createRegisterSampleBatchDialog(ProjectId projectId, 
                                                                   ExperimentId experimentId, 
                                                                   ProjectOverview projectOverview) {
    return new RegisterSampleBatchDialog(
        asyncProjectService, 
        messageFactory, 
        experimentId.value(),
        projectId.value(), 
        projectOverview.projectCode(),
        uploadConfiguration);
}

private void setupDialogEventHandlers(RegisterSampleBatchDialog dialog, 
                                    ProjectId projectId, 
                                    ExperimentId experimentId) {
    UI ui = UI.getCurrent();
    
    dialog.addConfirmListener(event -> handleConfirmRegistration(event, ui, projectId, experimentId));
    dialog.addCancelListener(event -> showCancelConfirmationDialog(event.getSource()));
    dialog.setEscAction(() -> showCancelConfirmationDialog(dialog));
}

private void handleConfirmRegistration(DialogConfirmEvent event, 
                                     UI ui, 
                                     ProjectId projectId, 
                                     ExperimentId experimentId) {
    event.getSource().close();
    
    var pendingToast = notificationFactory.pendingTaskToast("task.in-progress",
        new Object[]{"Sample registration for batch %s".formatted(event.batchName())},
        getLocale());
    ui.access(pendingToast::open);
    
    var sampleMetadata = new ArrayList<>(event.validatedSampleMetadata());
    
    CompletableFuture<Void> registrationTask = sampleRegistrationServiceV2
        .registerSamples(sampleMetadata, projectId, event.batchName(),
            new ExperimentReference(experimentId.value()))
        .orTimeout(5, TimeUnit.MINUTES);
        
    handleRegistrationCompletion(registrationTask, ui, pendingToast, event.batchName());
}

private void handleRegistrationCompletion(CompletableFuture<Void> registrationTask,
                                        UI ui,
                                        PendingToast pendingToast,
                                        String batchName) {
    try {
        registrationTask
            .exceptionally(e -> handleRegistrationError(e, ui, pendingToast, batchName))
            .thenRun(() -> ui.access(this::setBatchAndSampleInformation))
            .thenRun(() -> ui.access(() -> finalizeRegistrationSuccess(pendingToast, batchName)))
            .exceptionally(e -> rethrowAsHandledException(e));
    } catch (HandledException e) {
        log.error(e.getMessage(), e);
    }
}

private Void handleRegistrationError(Throwable e, UI ui, PendingToast pendingToast, String batchName) {
    ui.access(() -> {
        pendingToast.close();
        notificationFactory.toast("task.failed",
            new Object[]{"Registration of batch '%s'".formatted(batchName)},
            getLocale()).open();
    });
    return rethrowAsHandledException(e);
}

private void finalizeRegistrationSuccess(PendingToast pendingToast, String batchName) {
    pendingToast.close();
    displayRegistrationSuccess(batchName);
}

private Void rethrowAsHandledException(Throwable e) {
    throw new HandledException(e);
}