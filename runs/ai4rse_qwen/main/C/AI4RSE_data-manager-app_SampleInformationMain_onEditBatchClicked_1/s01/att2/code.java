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
        projectId, experimentId, projectOverview, batchId, batchLabel);
        
    setupEditDialogListeners(editSampleBatchDialog, batchId);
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

private void setupEditDialogListeners(EditSampleBatchDialog dialog, BatchId batchId) {
    dialog.addConfirmListener(event -> handleEditConfirmation(event, batchId));
    dialog.addCancelListener(event -> showCancelConfirmationDialog(event.getSource()));
    dialog.setEscAction(() -> showCancelConfirmationDialog(dialog));
}

private void handleEditConfirmation(EditSampleBatchDialog.ConfirmEvent event, BatchId batchId) {
    UI ui = UI.getCurrent();
    var sampleMetadata = event.validatedSampleMetadata();
    event.getSource().close();
    
    var pendingToast = notificationFactory.pendingTaskToast(
        "task.in-progress",
        new Object[]{"Update for batch %s".formatted(event.batchName())},
        getLocale());
    ui.access(pendingToast::open);

    executeEditTask(ui, event, sampleMetadata, batchId, pendingToast);
}

private void executeEditTask(UI ui, EditSampleBatchDialog.ConfirmEvent event, 
                           java.util.Collection<life.qbic.projectmanagement.application.sample.SampleMetadata> sampleMetadata, 
                           BatchId batchId, 
                           life.qbic.datamanager.views.notifications.Toast pendingToast) {
    CompletableFuture<Void> editTask = sampleRegistrationServiceV2.updateSamples(
            sampleMetadata,
            context.projectId().orElseThrow(),
            batchId,
            event.batchName(),
            false,
            new ExperimentReference(context.experimentId().orElseThrow().value()))
        .orTimeout(5, TimeUnit.MINUTES);
        
    editTask
        .exceptionally(e -> {
            ui.access(() -> {
                pendingToast.close();
                notificationFactory.toast("task.failed",
                        new String[]{"Update of batch '%s'".formatted(event.batchName())}, 
                        getLocale())
                    .open();
            });
            return null;
        })
        .thenRun(() -> ui.access(this::setBatchAndSampleInformation))
        .thenRun(() -> ui.access(() -> {
            if (!editTask.isCompletedExceptionally()) {
                pendingToast.close();
                displayUpdateSuccess(event.batchName());
            }
        }));
}