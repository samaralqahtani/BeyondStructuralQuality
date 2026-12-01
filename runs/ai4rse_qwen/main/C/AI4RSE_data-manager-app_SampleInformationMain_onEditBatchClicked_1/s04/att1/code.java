private void onEditBatchClicked(EditBatchEvent editBatchEvent) {
    ProjectId projectId = context.projectId().orElseThrow();
    ExperimentId experimentId = context.experimentId().orElseThrow();

    Experiment experiment = experimentInformationService.find(projectId.value(), experimentId)
        .orElseThrow();

    if (experiment.getExperimentalGroups().isEmpty()) {
        return;
    }
    
    ProjectOverview projectOverview = projectInformationService.findOverview(projectId)
        .orElseThrow();
        
    BatchId batchId = editBatchEvent.batchPreview().batchId();
    String batchLabel = editBatchEvent.batchPreview().batchLabel();
    
    EditSampleBatchDialog editSampleBatchDialog = createEditSampleBatchDialog(
        projectId, experimentId, projectOverview, batchId, batchLabel);
        
    setupEditSampleBatchDialogListeners(editSampleBatchDialog, projectId, batchId);
    editSampleBatchDialog.open();
}

private EditSampleBatchDialog createEditSampleBatchDialog(
        ProjectId projectId, 
        ExperimentId experimentId, 
        ProjectOverview projectOverview, 
        BatchId batchId, 
        String batchLabel) {
    
    return new EditSampleBatchDialog(
        asyncProjectService, 
        messageFactory, 
        batchId, 
        batchLabel,
        experimentId.value(),
        projectId.value(),
        projectOverview.projectCode(),
        sampleValidationService,
        uploadConfiguration);
}

private void setupEditSampleBatchDialogListeners(
        EditSampleBatchDialog dialog, 
        ProjectId projectId, 
        BatchId batchId) {
    
    dialog.addConfirmListener(event -> handleEditConfirmation(event, projectId, batchId));
    dialog.addCancelListener(event -> showCancelConfirmationDialog(event.getSource()));
    dialog.setEscAction(() -> showCancelConfirmationDialog(dialog));
}

private void handleEditConfirmation(
        EditSampleBatchDialog.EditSampleBatchConfirmEvent event, 
        ProjectId projectId, 
        BatchId batchId) {
    
    event.getSource().close();
    UI ui = UI.getCurrent();
    
    var pendingToast = notificationFactory.pendingTaskToast(
        "task.in-progress",
        new Object[]{"Update for batch %s".formatted(event.batchName())},
        getLocale());
    ui.access(pendingToast::open);

    CompletableFuture<Void> editTask = sampleRegistrationServiceV2.updateSamples(
            new ArrayList<>(event.validatedSampleMetadata()),
            projectId,
            batchId,
            event.batchName(),
            false,
            new ExperimentReference(context.experimentId().orElseThrow().value()))
        .orTimeout(5, TimeUnit.MINUTES);
        
    handleEditTaskCompletion(editTask, ui, pendingToast, event.batchName());
}

private void handleEditTaskCompletion(
        CompletableFuture<Void> editTask, 
        UI ui, 
        AlertDialog pendingToast, 
        String batchName) {
    
    try {
        editTask
            .exceptionally(e -> handleEditTaskException(ui, pendingToast, batchName, e))
            .thenRun(() -> ui.access(this::setBatchAndSampleInformation))
            .thenRun(() -> ui.access(() -> {
                pendingToast.close();
                displayUpdateSuccess(batchName);
            }))
            .exceptionally(e -> {
                throw new HandledException(e);
            });
    } catch (HandledException e) {
        log.error(e.getMessage(), e);
    }
}

private Void handleEditTaskException(UI ui, AlertDialog pendingToast, String batchName, Throwable e) {
    ui.access(() -> {
        pendingToast.close();
        notificationFactory.toast(
            "task.failed",
            new String[]{"Update of batch '%s'".formatted(batchName)}, 
            getLocale())
        .open();
    });
    throw new HandledException(e);
}

private static class HandledException extends RuntimeException {
    public HandledException(Throwable cause) {
        super(cause);
    }
}