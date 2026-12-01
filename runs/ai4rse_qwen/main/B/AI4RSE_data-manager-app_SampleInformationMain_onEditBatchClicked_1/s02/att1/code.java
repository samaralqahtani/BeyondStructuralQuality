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
    
    var editSampleBatchDialog = createEditSampleBatchDialog(batchId, batchLabel, experimentId, projectId, projectOverview);
    
    configureEditSampleBatchDialog(editSampleBatchDialog, projectId, batchId);
    
    editSampleBatchDialog.open();
}

private EditSampleBatchDialog createEditSampleBatchDialog(BatchId batchId, String batchLabel, 
        ExperimentId experimentId, ProjectId projectId, ProjectOverview projectOverview) {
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

private void configureEditSampleBatchDialog(EditSampleBatchDialog dialog, ProjectId projectId, BatchId batchId) {
    UI ui = UI.getCurrent();
    
    dialog.addConfirmListener(event -> handleEditConfirmation(event, ui, projectId, batchId));
    dialog.addCancelListener(event -> showCancelConfirmationDialog(event.getSource()));
    dialog.setEscAction(() -> showCancelConfirmationDialog(dialog));
}

private void handleEditConfirmation(EditSampleBatchDialog.EditEvent event, UI ui, ProjectId projectId, BatchId batchId) {
    var sampleMetadata = new ArrayList<>(event.validatedSampleMetadata());
    event.getSource().close();
    
    var pendingToast = notificationFactory.pendingTaskToast("task.in-progress",
        new Object[]{"Update for batch %s".formatted(event.batchName())},
        getLocale());
    ui.access(pendingToast::open);

    CompletableFuture<Void> editTask = sampleRegistrationServiceV2.updateSamples(
            sampleMetadata,
            projectId,
            batchId,
            event.batchName(),
            false,
            new ExperimentReference(context.experimentId().orElseThrow().value()))
        .orTimeout(5, TimeUnit.MINUTES);
        
    processEditTask(editTask, ui, pendingToast, event.batchName());
}

private void processEditTask(CompletableFuture<Void> editTask, UI ui, 
        AlertDialog pendingToast, String batchName) {
    try {
        editTask
            .exceptionally(e -> handleEditException(e, ui, pendingToast, batchName))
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

private Void handleEditException(Throwable e, UI ui, AlertDialog pendingToast, String batchName) {
    ui.access(() -> {
        pendingToast.close();
        notificationFactory.toast("task.failed",
                new String[]{"Update of batch '%s'".formatted(batchName)}, getLocale())
            .open();
    });
    throw new HandledException(e);
}

private static class HandledException extends RuntimeException {
    public HandledException(Throwable cause) {
        super(cause);
    }
}