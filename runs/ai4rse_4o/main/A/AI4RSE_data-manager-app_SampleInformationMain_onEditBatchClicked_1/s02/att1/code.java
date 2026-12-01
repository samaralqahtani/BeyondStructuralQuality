private void onEditBatchClicked(EditBatchEvent editBatchEvent) {
    ProjectId projectId = getProjectId();
    ExperimentId experimentId = getExperimentId();

    Experiment experiment = getExperiment(projectId, experimentId);
    if (experiment.getExperimentalGroups().isEmpty()) {
        return;
    }

    ProjectOverview projectOverview = getProjectOverview(projectId);
    BatchId batchId = editBatchEvent.batchPreview().batchId();
    String batchLabel = editBatchEvent.batchPreview().batchLabel();

    EditSampleBatchDialog editSampleBatchDialog = createEditSampleBatchDialog(
        projectId, experimentId, projectOverview, batchId, batchLabel);

    setupDialogListeners(editSampleBatchDialog, projectId, experimentId, batchId);
    editSampleBatchDialog.open();
}

private ProjectId getProjectId() {
    return context.projectId().orElseThrow();
}

private ExperimentId getExperimentId() {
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

private EditSampleBatchDialog createEditSampleBatchDialog(ProjectId projectId, ExperimentId experimentId,
                                                          ProjectOverview projectOverview, BatchId batchId, String batchLabel) {
    return new EditSampleBatchDialog(
        asyncProjectService, messageFactory, batchId, batchLabel,
        experimentId.value(),
        projectId.value(),
        projectOverview.projectCode(),
        sampleValidationService,
        uploadConfiguration);
}

private void setupDialogListeners(EditSampleBatchDialog dialog, ProjectId projectId, ExperimentId experimentId, BatchId batchId) {
    UI ui = UI.getCurrent();

    dialog.addConfirmListener(event -> handleConfirm(event, ui, projectId, experimentId, batchId));
    dialog.addCancelListener(event -> showCancelConfirmationDialog(event.getSource()));
    dialog.setEscAction(() -> showCancelConfirmationDialog(dialog));
}

private void handleConfirm(EditSampleBatchDialog.ConfirmEvent event, UI ui, ProjectId projectId, ExperimentId experimentId, BatchId batchId) {
    var sampleMetadata = new ArrayList<>(event.validatedSampleMetadata());
    event.getSource().close();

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

    handleEditTask(editTask, ui, pendingToast, event.batchName());
}

private void handleEditTask(CompletableFuture<Void> editTask, UI ui, Notification pendingToast, String batchName) {
    editTask
        .exceptionally(e -> handleTaskException(e, ui, pendingToast, batchName))
        .thenRun(() -> ui.access(this::setBatchAndSampleInformation))
        .thenRun(() -> ui.access(() -> handleTaskSuccess(ui, pendingToast, batchName)))
        .exceptionally(e -> {
            throw new HandledException(e);
        });
}

private Void handleTaskException(Throwable e, UI ui, Notification pendingToast, String batchName) {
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

private void handleTaskSuccess(UI ui, Notification pendingToast, String batchName) {
    pendingToast.close();
    displayUpdateSuccess(batchName);
}