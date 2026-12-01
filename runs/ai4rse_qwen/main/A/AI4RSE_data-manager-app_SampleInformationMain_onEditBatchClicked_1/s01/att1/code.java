private void onEditBatchClicked(EditBatchEvent editBatchEvent) {
    try {
        ProjectId projectId = context.projectId().orElseThrow();
        ExperimentId experimentId = context.experimentId().orElseThrow();
        BatchId batchId = editBatchEvent.batchPreview().batchId();
        String batchLabel = editBatchEvent.batchPreview().batchLabel();

        validateExperimentHasGroups(projectId, experimentId);
        
        ProjectOverview projectOverview = projectInformationService.findOverview(projectId)
            .orElseThrow();
            
        showEditBatchDialog(projectId, experimentId, batchId, batchLabel, projectOverview);
    } catch (Exception e) {
        log.error("Error initializing batch edit", e);
        throw e;
    }
}

private void validateExperimentHasGroups(ProjectId projectId, ExperimentId experimentId) {
    Experiment experiment = experimentInformationService.find(projectId.value(), experimentId)
        .orElseThrow();
    if (experiment.getExperimentalGroups().isEmpty()) {
        throw new IllegalStateException("Experiment has no groups");
    }
}

private void showEditBatchDialog(ProjectId projectId, ExperimentId experimentId, 
        BatchId batchId, String batchLabel, ProjectOverview projectOverview) {
    
    var editSampleBatchDialog = new EditSampleBatchDialog(
        asyncProjectService, messageFactory, batchId, batchLabel,
        experimentId.value(),
        projectId.value(),
        projectOverview.projectCode(),
        sampleValidationService,
        uploadConfiguration);
        
    setupDialogListeners(editSampleBatchDialog, projectId, batchId);
    editSampleBatchDialog.open();
}

private void setupDialogListeners(EditSampleBatchDialog dialog, ProjectId projectId, BatchId batchId) {
    dialog.addConfirmListener(event -> handleBatchUpdate(event, projectId, batchId));
    dialog.addCancelListener(event -> showCancelConfirmationDialog(event.getSource()));
    dialog.setEscAction(() -> showCancelConfirmationDialog(dialog));
}

private void handleBatchUpdate(EditSampleBatchDialog.ConfirmEvent event, 
        ProjectId projectId, BatchId batchId) {
    UI ui = UI.getCurrent();
    event.getSource().close();
    
    var pendingToast = notificationFactory.pendingTaskToast("task.in-progress",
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
        
    processEditResult(editTask, ui, pendingToast, event.batchName());
}

private void processEditResult(CompletableFuture<Void> editTask, UI ui, 
        Toast pendingToast, String batchName) {
    try {
        editTask
            .exceptionally(e -> handleEditFailure(ui, pendingToast, batchName, e))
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

private Void handleEditFailure(UI ui, Toast pendingToast, String batchName, Throwable e) {
    ui.access(() -> {
        pendingToast.close();
        notificationFactory.toast("task.failed",
                new String[]{"Update of batch '%s'".formatted(batchName)}, getLocale())
            .open();
    });
    throw new HandledException(e);
}