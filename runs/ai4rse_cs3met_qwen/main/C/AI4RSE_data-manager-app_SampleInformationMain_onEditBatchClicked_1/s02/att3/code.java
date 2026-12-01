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
      
  setupEditDialogListeners(editSampleBatchDialog, batchId, projectId, experimentId);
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

private void setupEditDialogListeners(EditSampleBatchDialog dialog, BatchId batchId, ProjectId projectId, ExperimentId experimentId) {
  dialog.addConfirmListener(event -> handleEditConfirmation(event, batchId, projectId, experimentId));
  dialog.addCancelListener(event -> showCancelConfirmationDialog(event.getSource()));
  dialog.setEscAction(() -> showCancelConfirmationDialog(dialog));
}

private void handleEditConfirmation(EditSampleBatchDialog.ConfirmEvent event, BatchId batchId, ProjectId projectId, ExperimentId experimentId) {
  UI ui = UI.getCurrent();
  var sampleMetadata = new ArrayList<>(event.validatedSampleMetadata());
  event.getSource().close();
  
  var pendingToast = notificationFactory.pendingTaskToast("task.in-progress",
      new Object[]{"Update for batch %s".formatted(event.batchName())}, getLocale());
  ui.access(pendingToast::open);

  CompletableFuture<Void> editTask = sampleRegistrationServiceV2.updateSamples(
          sampleMetadata,
          projectId,
          batchId,
          event.batchName(),
          false,
          new ExperimentReference(experimentId.value()))
      .orTimeout(5, TimeUnit.MINUTES);
      
  executeEditTask(editTask, ui, pendingToast, event.batchName(), projectId);
}

private void executeEditTask(CompletableFuture<Void> editTask, UI ui, AlertDialog pendingToast, String batchName, ProjectId projectId) {
  editTask
      .whenComplete((result, throwable) -> {
        ui.access(() -> {
          pendingToast.close();
          if (throwable != null) {
            notificationFactory.toast("task.failed",
                new String[]{"Update of batch '%s'".formatted(batchName)}, getLocale())
                .open();
            log.error("Failed to update batch", throwable);
          } else {
            displayUpdateSuccess(batchName);
          }
        });
      })
      .thenRun(() -> ui.access(this::setBatchAndSampleInformation));
}