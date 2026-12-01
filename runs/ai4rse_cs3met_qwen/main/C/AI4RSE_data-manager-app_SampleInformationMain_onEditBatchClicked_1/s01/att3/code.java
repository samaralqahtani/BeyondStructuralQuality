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
      
  setupEditDialogListeners(editSampleBatchDialog);
  editSampleBatchDialog.open();
}

private EditSampleBatchDialog createEditSampleBatchDialog(
    BatchId batchId, String batchLabel, ExperimentId experimentId, 
    ProjectId projectId, ProjectOverview projectOverview) {
    
  return new EditSampleBatchDialog(
      asyncProjectService, messageFactory, batchId, batchLabel,
      experimentId.value(), projectId.value(),
      projectOverview.projectCode(), sampleValidationService,
      uploadConfiguration);
}

private void setupEditDialogListeners(EditSampleBatchDialog dialog) {
  dialog.addConfirmListener(this::handleEditConfirmation);
  dialog.addCancelListener(event -> showCancelConfirmationDialog(event.getSource()));
  dialog.setEscAction(() -> showCancelConfirmationDialog(dialog));
}

private void handleEditConfirmation(EditSampleBatchDialog.EditEvent event) {
  event.getSource().close();
  UI ui = UI.getCurrent();
  
  var pendingToast = createPendingToast(event, ui);
  ui.access(pendingToast::open);

  CompletableFuture<Void> editTask = createEditTask(event);
      
  executeEditTask(editTask, event, ui, pendingToast);
}

private var createPendingToast(EditSampleBatchDialog.EditEvent event, UI ui) {
  return notificationFactory.pendingTaskToast("task.in-progress",
      new Object[]{"Update for batch %s".formatted(event.batchName())}, getLocale());
}

private CompletableFuture<Void> createEditTask(EditSampleBatchDialog.EditEvent event) {
  return sampleRegistrationServiceV2.updateSamples(
      new ArrayList<>(event.validatedSampleMetadata()),
      context.projectId().orElseThrow(),
      event.batchId(),
      event.batchName(),
      false,
      new ExperimentReference(context.experimentId().orElseThrow().value()))
      .orTimeout(5, TimeUnit.MINUTES);
}

private void executeEditTask(CompletableFuture<Void> editTask, 
    EditSampleBatchDialog.EditEvent event, UI ui, var pendingToast) {
  try {
    editTask
        .exceptionally(e -> handleEditException(e, ui, pendingToast, event))
        .thenRun(() -> ui.access(this::setBatchAndSampleInformation))
        .thenRun(() -> ui.access(() -> {
          pendingToast.close();
          displayUpdateSuccess(event.batchName());
        }))
        .exceptionally(e -> rethrowException(e));
  } catch (HandledException e) {
    logError(e);
  }
}

private Void handleEditException(Throwable e, UI ui, var pendingToast, EditSampleBatchDialog.EditEvent event) {
  ui.access(() -> {
    pendingToast.close();
    notificationFactory.toast("task.failed",
        new String[]{"Update of batch '%s'".formatted(event.batchName())}, getLocale())
        .open();
  });
  throw new HandledException(e);
}

private Void rethrowException(Throwable e) {
  throw new HandledException(e);
}

private void logError(HandledException e) {
  log.error(e.getMessage(), e);
}