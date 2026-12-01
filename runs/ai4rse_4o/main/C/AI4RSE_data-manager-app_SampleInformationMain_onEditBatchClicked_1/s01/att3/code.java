private void onEditBatchClicked(EditBatchEvent editBatchEvent) {
    ProjectId projectId = getProjectId();
    ExperimentId experimentId = getExperimentId();

    Experiment experiment = fetchExperiment(projectId, experimentId);
    if (experiment.getExperimentalGroups().isEmpty()) {
        return;
    }

    ProjectOverview projectOverview = fetchProjectOverview(projectId);
    BatchId batchId = editBatchEvent.batchPreview().batchId();
    String batchLabel = editBatchEvent.batchPreview().batchLabel();

    EditSampleBatchDialog editSampleBatchDialog = createEditSampleBatchDialog(
        batchId, batchLabel, experimentId, projectId, projectOverview);

    setupDialogListeners(editSampleBatchDialog, projectId, batchId, experimentId);
    editSampleBatchDialog.open();
}

private ProjectId getProjectId() {
    return context.projectId().orElseThrow();
}

private ExperimentId getExperimentId() {
    return context.experimentId().orElseThrow();
}

private Experiment fetchExperiment(ProjectId projectId, ExperimentId experimentId) {
    return experimentInformationService.find(projectId.value(), experimentId)
        .orElseThrow();
}

private ProjectOverview fetchProjectOverview(ProjectId projectId) {
    return projectInformationService.findOverview(projectId)
        .orElseThrow();
}

private EditSampleBatchDialog createEditSampleBatchDialog(
    BatchId batchId, String batchLabel, ExperimentId experimentId, ProjectId projectId, ProjectOverview projectOverview) {
    return new EditSampleBatchDialog(
        asyncProjectService, messageFactory, batchId, batchLabel,
        experimentId.value(), projectId.value(), projectOverview.projectCode(),
        sampleValidationService, uploadConfiguration);
}

private void setupDialogListeners(EditSampleBatchDialog dialog, ProjectId projectId, BatchId batchId, ExperimentId experimentId) {
    UI ui = UI.getCurrent();

    dialog.addConfirmListener(event -> handleConfirmEvent(event, ui, projectId, batchId, experimentId));
    dialog.addCancelListener(event -> showCancelConfirmationDialog(event.getSource()));
    dialog.setEscAction(() -> showCancelConfirmationDialog(dialog));
}

private void handleConfirmEvent(EditSampleBatchDialog.ConfirmEvent event, UI ui, ProjectId projectId, BatchId batchId, ExperimentId experimentId) {
    var sampleMetadata = new ArrayList<>(event.validatedSampleMetadata());
    event.getSource().close();

    var pendingToast = notificationFactory.pendingTaskToast(
        "task.in-progress",
        new Object[]{"Update for batch %s".formatted(event.batchName())},
        getLocale());
    ui.access(() -> pendingToast.open());

    CompletableFuture<Void> editTask = executeEditTask(sampleMetadata, projectId, batchId, event.batchName(), experimentId);
    handleEditTaskCompletion(editTask, ui, pendingToast, event.batchName());
}

private CompletableFuture<Void> executeEditTask(
    ArrayList<?> sampleMetadata, ProjectId projectId, BatchId batchId, String batchName, ExperimentId experimentId) {
    return sampleRegistrationServiceV2.updateSamples(
            sampleMetadata, projectId, batchId, batchName, false,
            new ExperimentReference(experimentId.value()))
        .orTimeout(5, TimeUnit.MINUTES);
}

private void handleEditTaskCompletion(
    CompletableFuture<Void> editTask, UI ui, Component pendingToast, String batchName) {
    editTask
        .exceptionally(e -> handleTaskException(e, ui, pendingToast, batchName))
        .thenRun(() -> ui.access(this::setBatchAndSampleInformation))
        .thenRun(() -> ui.access(() -> {
            closePendingToast(pendingToast);
            displayUpdateSuccess(batchName);
        }))
        .exceptionally(e -> {
            throw new HandledException(e);
        });
}

private Void handleTaskException(Throwable e, UI ui, Component pendingToast, String batchName) {
    ui.access(() -> {
        closePendingToast(pendingToast);
        notificationFactory.toast(
                "task.failed",
                new String[]{"Update of batch '%s'".formatted(batchName)},
                getLocale())
            .open();
    });
    throw new HandledException(e);
}

private void closePendingToast(Component pendingToast) {
    if (pendingToast instanceof Div) {
        ((Div) pendingToast).removeAll();
    }
}