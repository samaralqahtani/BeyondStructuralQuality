public AlertDialog build() {
  validateRequiredProperties();

  var dialog = AppDialog.small();
  DialogHeader.withIcon(dialog, title, resolveIcon());
  DialogBody.withoutUserInput(dialog, createMessageContent());

  configureFooter(dialog);
  registerActions(dialog);

  return new AlertDialog(dialog);
}

private void validateRequiredProperties() {
  Objects.requireNonNull(
      confirmLabel,
      "confirmButton(label, action) must be set before building");
  Objects.requireNonNull(
      confirmAction,
      "confirmButton(label, action) must be set before building");
}

private Div createMessageContent() {
  var messageContent = new Div();
  messageContent.add(new Span(message));
  return messageContent;
}

private void configureFooter(Dialog dialog) {
  if (!hasCancelButton()) {
    DialogFooter.withConfirmOnly(dialog, confirmLabel);
    return;
  }

  if (hasDangerousIntent()) {
    DialogFooter.withDangerousConfirm(dialog, cancelLabel, confirmLabel);
    return;
  }

  DialogFooter.with(dialog, cancelLabel, confirmLabel);
}

private boolean hasCancelButton() {
  return cancelLabel != null && cancelAction != null;
}

private boolean hasDangerousIntent() {
  return intent == Intent.DANGER || intent == Intent.WARNING;
}

private void registerActions(Dialog dialog) {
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