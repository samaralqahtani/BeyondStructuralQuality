private void onEditBatchClicked(EditBatchEvent editBatchEvent) {
    ProjectId projectId = getProjectIdFromContext();
    ExperimentId experimentId = getExperimentIdFromContext();

    Experiment experiment = getExperiment(projectId, experimentId);
    if (experiment.getExperimentalGroups().isEmpty()) {
        return;
    }

    ProjectOverview projectOverview = getProjectOverview(projectId);
    BatchId batchId = editBatchEvent.batchPreview().batchId();
    String batchLabel = editBatchEvent.batchPreview().batchLabel();

    EditSampleBatchDialog editSampleBatchDialog = createEditSampleBatchDialog(
        batchId, batchLabel, experimentId, projectId, projectOverview);

    setupDialogListeners(editSampleBatchDialog, projectId, experimentId, batchId);

    editSampleBatchDialog.open();
}

private ProjectId getProjectIdFromContext() {
    return context.projectId().orElseThrow();
}

private ExperimentId getExperimentIdFromContext() {
    return context.experimentId().orElseThrow();
}

private Experiment getExperiment(ProjectId projectId, ExperimentId experimentId) {
    return experimentInformationService.find(projectId.value(), experimentId)
        .orElseThrow();
}

private ProjectOverview getProjectOverview(ProjectId projectId) {
    return projectInformationService.findOverview(projectId)
        .orElseThrow();
}

private EditSampleBatchDialog createEditSampleBatchDialog(
    BatchId batchId, String batchLabel, ExperimentId experimentId, 
    ProjectId projectId, ProjectOverview projectOverview) {

    return new EditSampleBatchDialog(
        asyncProjectService, messageFactory, batchId, batchLabel,
        experimentId.value(), projectId.value(), projectOverview.projectCode(),
        sampleValidationService, uploadConfiguration);
}

private void setupDialogListeners(EditSampleBatchDialog dialog, 
                                  ProjectId projectId, ExperimentId experimentId, BatchId batchId) {
    UI ui = UI.getCurrent();

    dialog.addConfirmListener(event -> handleConfirmEvent(event, ui, projectId, experimentId, batchId));
    dialog.addCancelListener(event -> showCancelConfirmationDialog(event.getSource()));
    dialog.setEscAction(() -> showCancelConfirmationDialog(dialog));
}

private void handleConfirmEvent(EditSampleBatchDialog.ConfirmEvent event, UI ui, 
                                ProjectId projectId, ExperimentId experimentId, BatchId batchId) {
    var sampleMetadata = new ArrayList<>(event.validatedSampleMetadata());
    event.getSource().close();

    var pendingToast = notificationFactory.pendingTaskToast(
        "task.in-progress",
        new Object[]{"Update for batch %s".formatted(event.batchName())},
        getLocale());
    ui.access(() -> pendingToast.getElement().callJsFunction("open"));

    CompletableFuture<Void> editTask = sampleRegistrationServiceV2.updateSamples(
            sampleMetadata, projectId, batchId, event.batchName(), false,
            new ExperimentReference(experimentId.value()))
        .orTimeout(5, TimeUnit.MINUTES);

    handleEditTask(editTask, ui, pendingToast, event.batchName());
}

private void handleEditTask(CompletableFuture<Void> editTask, UI ui, 
                            Component pendingToast, String batchName) {
    editTask
        .exceptionally(e -> handleTaskFailure(ui, pendingToast, batchName, e))
        .thenRun(() -> ui.access(this::setBatchAndSampleInformation))
        .thenRun(() -> ui.access(() -> {
            pendingToast.getElement().callJsFunction("close");
            displayUpdateSuccess(batchName);
        }))
        .exceptionally(e -> {
            throw new HandledException(e);
        });
}

private Void handleTaskFailure(UI ui, Component pendingToast, String batchName, Throwable e) {
    ui.access(() -> {
        pendingToast.getElement().callJsFunction("close");
        notificationFactory.toast(
            "task.failed",
            new String[]{"Update of batch '%s'".formatted(batchName)},
            getLocale()).open();
    });
    throw new HandledException(e);
}