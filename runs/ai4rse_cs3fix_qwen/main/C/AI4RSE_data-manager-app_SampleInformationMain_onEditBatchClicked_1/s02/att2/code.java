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
    
    var editSampleBatchDialog = createEditSampleBatchDialog(
        batchId, batchLabel, experimentId, projectId, projectOverview);
    
    setupEditDialogListeners(editSampleBatchDialog, batchId, projectId, experimentId);
    editSampleBatchDialog.open();
}

private EditSampleBatchDialog createEditSampleBatchDialog(
    BatchId batchId, String batchLabel, ExperimentId experimentId, 
    ProjectId projectId, ProjectOverview projectOverview) {
    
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

private void setupEditDialogListeners(
    EditSampleBatchDialog dialog, 
    BatchId batchId, 
    ProjectId projectId, 
    ExperimentId experimentId) {
    
    dialog.addConfirmListener(event -> handleEditConfirmation(
        event, dialog, batchId, projectId, experimentId));
    dialog.addCancelListener(event -> showCancelConfirmationDialog(event.getSource()));
    dialog.setEscAction(() -> showCancelConfirmationDialog(dialog));
}

private void handleEditConfirmation(
    life.qbic.datamanager.views.projects.project.samples.registration.batch.EditSampleBatchDialog.EditSampleBatchEvent event,
    EditSampleBatchDialog dialog,
    BatchId batchId,
    ProjectId projectId,
    ExperimentId experimentId) {
    
    var sampleMetadata = new ArrayList<>(event.validatedSampleMetadata());
    dialog.close();
    
    UI ui = UI.getCurrent();
    var pendingToast = notificationFactory.pendingTaskToast(
        "task.in-progress",
        new Object[]{"Update for batch %s".formatted(event.batchName())},
        getLocale());
    ui.access(pendingToast::open);

    CompletableFuture<Void> editTask = sampleRegistrationServiceV2.updateSamples(
            sampleMetadata,
            projectId,
            batchId,
            event.batchName(),
            false,
            new ExperimentReference(experimentId.value()))
        .orTimeout(5, TimeUnit.MINUTES);
        
    executeEditTask(editTask, ui, pendingToast, event.batchName());
}

private void executeEditTask(
    CompletableFuture<Void> editTask, 
    UI ui, 
    AlertDialog pendingToast, 
    String batchName) {
    
    try {
        editTask
            .exceptionally(e -> handleEditException(ui, pendingToast, batchName, e))
            .thenRun(() -> ui.access(this::setBatchAndSampleInformation))
            .thenRun(() -> ui.access(() -> {
                pendingToast.close();
                displayUpdateSuccess(batchName);
            }))
            .exceptionally(e -> {
                throw new RuntimeException(e); // Use RuntimeException instead of inner class
            });
    } catch (RuntimeException e) {
        log.error(e.getMessage(), e);
    }
}

private Void handleEditException(UI ui, AlertDialog pendingToast, String batchName, Throwable e) {
    ui.access(() -> {
        pendingToast.close();
        notificationFactory.toast("task.failed",
                new String[]{"Update of batch '%s'".formatted(batchName)}, getLocale())
            .open();
    });
    throw new RuntimeException(e); // Use RuntimeException instead of inner class
}