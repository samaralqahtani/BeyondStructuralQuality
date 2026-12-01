private void onEditBatchClicked(EditSampleBatchDialog.EditSampleBatchEvent event) {
    ProjectId projectId = context.projectId().orElseThrow();
    ExperimentId experimentId = context.experimentId().orElseThrow();

    Experiment experiment = experimentInformationService.find(projectId.value(), experimentId)
        .orElseThrow();

    if (experiment.getExperimentalGroups().isEmpty()) {
        return;
    }
    
    ProjectOverview projectOverview = projectInformationService.findOverview(projectId)
        .orElseThrow();
        
    BatchId batchId = event.batchPreview().batchId();
    String batchLabel = event.batchPreview().batchLabel();
    
    EditSampleBatchDialog editSampleBatchDialog = createEditSampleBatchDialog(
        projectId, experimentId, projectOverview, batchId, batchLabel);
        
    setupEditSampleBatchDialogListeners(editSampleBatchDialog, projectId, batchId, event.batchPreview().batchLabel());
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

private void setupEditSampleBatchDialogListeners(EditSampleBatchDialog dialog, ProjectId projectId, BatchId batchId, String batchLabel) {
    UI ui = UI.getCurrent();
    
    dialog.addConfirmListener(event -> handleEditConfirmation(event, ui, projectId, batchId, batchLabel));
    dialog.addCancelListener(event -> showCancelConfirmationDialog(event.getSource()));
    dialog.setEscAction(() -> showCancelConfirmationDialog(dialog));
}

private void handleEditConfirmation(EditSampleBatchDialog.EditSampleBatchEvent event, UI ui, ProjectId projectId, BatchId batchId, String batchLabel) {
    event.getSource().close();
    
    var pendingToast = notificationFactory.pendingTaskToast(
        "task.in-progress",
        new Object[]{"Update for batch %s".formatted(batchLabel)},
        getLocale());
    ui.access(pendingToast::open);

    CompletableFuture<Void> editTask = sampleRegistrationServiceV2.updateSamples(
            new ArrayList<>(event.validatedSampleMetadata()),
            projectId,
            batchId,
            batchLabel,
            false,
            new ExperimentReference(context.experimentId().orElseThrow().value()))
        .orTimeout(5, TimeUnit.MINUTES);
        
    executeEditTask(editTask, ui, pendingToast, batchLabel);
}

private void executeEditTask(CompletableFuture<Void> editTask, UI ui, 
                           AlertDialog pendingToast, String batchName) {
    editTask
        .whenComplete((result, throwable) -> {
            ui.access(() -> {
                pendingToast.close();
                if (throwable != null) {
                    notificationFactory.toast("task.failed",
                            new Object[]{"Update of batch '%s'".formatted(batchName)}, 
                            getLocale())
                        .open();
                    log.error("Failed to update batch", throwable);
                } else {
                    displayUpdateSuccess(batchName);
                }
            });
        })
        .thenRun(() -> ui.access(this::setBatchAndSampleInformation));
}