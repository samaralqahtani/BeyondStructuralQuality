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
        
    RegisterSampleBatchDialog dialog = createRegisterSampleBatchDialog(projectId, experimentId, projectOverview);
    setupDialogListeners(dialog, projectId, experimentId);
    dialog.open();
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

private void setupDialogListeners(RegisterSampleBatchDialog dialog, ProjectId projectId, ExperimentId experimentId) {
    UI ui = UI.getCurrent();
    
    dialog.addConfirmListener(event -> handleBatchRegistrationConfirmation(event, dialog, ui, projectId, experimentId));
    dialog.addCancelListener(event -> showCancelConfirmationDialog(event.getSource()));
    dialog.setEscAction(() -> showCancelConfirmationDialog(dialog));
}

private void handleBatchRegistrationConfirmation(RegisterSampleBatchDialog.RegisterSampleBatchEvent event,
        RegisterSampleBatchDialog dialog, UI ui, ProjectId projectId, ExperimentId experimentId) {
    
    var sampleMetadata = new ArrayList<>(event.validatedSampleMetadata());
    dialog.close();
    
    var pendingToast = notificationFactory.pendingTaskToast("task.in-progress",
        new Object[]{"Sample registration for batch %s".formatted(event.batchName())},
        getLocale());
    ui.access(pendingToast::open);

    CompletableFuture<Void> registrationTask = sampleRegistrationServiceV2
        .registerSamples(sampleMetadata, projectId, event.batchName(),
            new ExperimentReference(experimentId.value()))
        .orTimeout(5, TimeUnit.MINUTES);
        
    registrationTask
        .whenComplete((result, exception) -> handleRegistrationCompletion(exception, pendingToast, ui, event.batchName()))
        .thenRun(() -> ui.access(this::setBatchAndSampleInformation))
        .thenRun(() -> ui.access(() -> {
            if (!pendingToast.isOpened()) return; // Check if already closed due to error
            pendingToast.close();
            displayRegistrationSuccess(event.batchName());
        }));
}

private void handleRegistrationCompletion(Throwable exception, 
        Object pendingToast, UI ui, String batchName) {
    if (exception != null) {
        ui.access(() -> {
            try {
                // Try to close via reflection or direct method call if available
                pendingToast.getClass().getMethod("close").invoke(pendingToast);
            } catch (Exception ignored) {
                // Fallback: do nothing, toast might already be handled
            }
            notificationFactory.toast("task.failed",
                new Object[]{"Registration of batch '%s'".formatted(batchName)},
                getLocale()).open();
        });
    }
}