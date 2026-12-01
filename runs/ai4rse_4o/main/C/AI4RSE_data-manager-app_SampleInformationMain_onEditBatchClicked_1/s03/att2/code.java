private void onEditBatchClicked(EditBatchEvent editBatchEvent) {
    try {
        ProjectId projectId = getProjectIdFromContext();
        ExperimentId experimentId = getExperimentIdFromContext();
        Experiment experiment = fetchExperiment(projectId, experimentId);

        if (experiment.getExperimentalGroups().isEmpty()) {
            return;
        }

        ProjectOverview projectOverview = fetchProjectOverview(projectId);
        BatchId batchId = editBatchEvent.batchPreview().batchId();
        String batchLabel = editBatchEvent.batchPreview().batchLabel();

        EditSampleBatchDialog editSampleBatchDialog = createEditSampleBatchDialog(
            projectId, experimentId, projectOverview, batchId, batchLabel);

        configureDialogListeners(editSampleBatchDialog, projectId, batchId, experimentId);
        editSampleBatchDialog.open();
    } catch (HandledException e) {
        log.error(e.getMessage(), e);
    }
}

private ProjectId getProjectIdFromContext() {
    return context.projectId().orElseThrow();
}

private ExperimentId getExperimentIdFromContext() {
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
    ProjectId projectId, ExperimentId experimentId, ProjectOverview projectOverview,
    BatchId batchId, String batchLabel) {

    return new EditSampleBatchDialog(
        asyncProjectService, messageFactory, batchId, batchLabel,
        experimentId.value(), projectId.value(),
        projectOverview.projectCode(), sampleValidationService, uploadConfiguration);
}

private void configureDialogListeners(EditSampleBatchDialog dialog, ProjectId projectId, BatchId batchId, ExperimentId experimentId) {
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
    ui.access(() -> pendingToast.getElement().callJsFunction("open"));

    CompletableFuture<Void> editTask = sampleRegistrationServiceV2.updateSamples(
            sampleMetadata, projectId, batchId, event.batchName(), false,
            new ExperimentReference(experimentId.value()))
        .orTimeout(5, TimeUnit.MINUTES);

    handleEditTask(editTask, ui, pendingToast, event.batchName());
}

private void handleEditTask(CompletableFuture<Void> editTask, UI ui, Component pendingToast, String batchName) {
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
                getLocale())
            .open();
    });
    throw new HandledException(e);
}