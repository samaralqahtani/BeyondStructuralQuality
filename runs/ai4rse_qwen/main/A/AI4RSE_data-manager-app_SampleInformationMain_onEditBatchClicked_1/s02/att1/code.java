private void onEditBatchClicked(EditBatchEvent editBatchEvent) {
  ProjectId projectId = context.projectId().orElseThrow();
  ExperimentId experimentId = context.experimentId().orElseThrow();
  
  if (shouldSkipBatchEdit(projectId, experimentId)) {
    return;
  }
  
  ProjectOverview projectOverview = projectInformationService.findOverview(projectId).orElseThrow();
  showEditBatchDialog(editBatchEvent, projectId, experimentId, projectOverview);
}

private boolean shouldSkipBatchEdit(ProjectId projectId, ExperimentId experimentId) {
  Experiment experiment = experimentInformationService.find(projectId.value(), experimentId).orElseThrow();
  return experiment.getExperimentalGroups().isEmpty();
}

private void showEditBatchDialog(EditBatchEvent editBatchEvent, ProjectId projectId, 
                                ExperimentId experimentId, ProjectOverview projectOverview) {
  BatchId batchId = editBatchEvent.batchPreview().batchId();
  String batchLabel = editBatchEvent.batchPreview().batchLabel();
  
  var editSampleBatchDialog = new EditSampleBatchDialog(
      asyncProjectService, messageFactory, batchId, batchLabel,
      experimentId.value(), projectId.value(),
      projectOverview.projectCode(), sampleValidationService, uploadConfiguration);
      
  configureDialogListeners(editSampleBatchDialog, projectId, batchId);
  editSampleBatchDialog.open();
}

private void configureDialogListeners(EditSampleBatchDialog dialog, ProjectId projectId, BatchId batchId) {
  UI ui = UI.getCurrent();
  
  dialog.addConfirmListener(event -> handleBatchUpdate(event, ui, projectId, batchId));
  dialog.addCancelListener(event -> showCancelConfirmationDialog(event.getSource()));
  dialog.setEscAction(() -> showCancelConfirmationDialog(dialog));
}

private void handleBatchUpdate(EditSampleBatchDialog.ConfirmEvent event, UI ui, 
                              ProjectId projectId, BatchId batchId) {
  event.getSource().close();
  
  var pendingToast = notificationFactory.pendingTaskToast("task.in-progress",
      new Object[]{"Update for batch %s".formatted(event.batchName())}, getLocale());
  ui.access(pendingToast::open);

  CompletableFuture<Void> editTask = sampleRegistrationServiceV2.updateSamples(
      new ArrayList<>(event.validatedSampleMetadata()),
      projectId,
      batchId,
      event.batchName(),
      false,
      new ExperimentReference(context.experimentId().orElseThrow().value()))
      .orTimeout(5, TimeUnit.MINUTES);
      
  processEditTask(editTask, ui, pendingToast, event.batchName());
}

private void processEditTask(CompletableFuture<Void> editTask, UI ui, 
                            Notification pendingToast, String batchName) {
  try {
    editTask
        .exceptionally(e -> handleTaskFailure(ui, pendingToast, batchName, e))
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

private Void handleTaskFailure(UI ui, Notification pendingToast, String batchName, Throwable e) {
  ui.access(() -> {
    pendingToast.close();
    notificationFactory.toast("task.failed",
        new String[]{"Update of batch '%s'".formatted(batchName)}, getLocale()).open();
  });
  throw new HandledException(e);
}