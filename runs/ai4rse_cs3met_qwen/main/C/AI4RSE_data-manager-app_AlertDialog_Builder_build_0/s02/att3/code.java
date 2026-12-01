public AlertDialog build() {
  validateRequiredFields();
  var dialog = AppDialog.small();
  
  createDialogHeader(dialog);
  createDialogBody(dialog);
  createDialogFooter(dialog);
  registerDialogActions(dialog);
  
  return new AlertDialog(dialog);
}

private void validateRequiredFields() {
  Objects.requireNonNull(confirmLabel,
      "confirmButton(label, action) must be set before building");
  Objects.requireNonNull(confirmAction,
      "confirmButton(label, action) must be set before building");
}

private void createDialogHeader(var dialog) {
  var icon = resolveIcon();
  DialogHeader.withIcon(dialog, title, icon);
}

private void createDialogBody(var dialog) {
  var messageDiv = new Div();
  messageDiv.add(new Span(message));
  DialogBody.withoutUserInput(dialog, messageDiv);
}

private void createDialogFooter(var dialog) {
  if (shouldShowCancelButton()) {
    if (isDangerousIntent()) {
      DialogFooter.withDangerousConfirm(dialog, cancelLabel, confirmLabel);
    } else {
      DialogFooter.with(dialog, cancelLabel, confirmLabel);
    }
  } else {
    DialogFooter.withConfirmOnly(dialog, confirmLabel);
  }
}

private boolean shouldShowCancelButton() {
  return cancelLabel != null && cancelAction != null;
}

private boolean isDangerousIntent() {
  return intent == Intent.DANGER || intent == Intent.WARNING;
}

private void registerDialogActions(var dialog) {
  dialog.registerConfirmAction(() -> {
    dialog.close();
    confirmAction.execute();
  });
  
  if (cancelAction != null) {
    dialog.registerCancelAction(() -> {
      dialog.close();
      cancelAction.execute();
    });
  }
}