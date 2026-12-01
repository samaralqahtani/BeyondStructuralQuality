public AlertDialog build() {
  validateRequiredActions();

  var dialog = AppDialog.small();
  DialogHeader.withIcon(dialog, title, resolveIcon());
  DialogBody.withoutUserInput(dialog, createMessageContent());

  configureFooter(dialog);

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

  return new AlertDialog(dialog);
}

private void validateRequiredActions() {
  Objects.requireNonNull(
      confirmLabel,
      "confirmButton(label, action) must be set before building");
  Objects.requireNonNull(
      confirmAction,
      "confirmButton(label, action) must be set before building");
}

private Div createMessageContent() {
  var content = new Div();
  content.add(new Span(message));
  return content;
}

private void configureFooter(com.vaadin.flow.component.dialog.Dialog dialog) {
  if (!hasCancelButton()) {
    DialogFooter.withConfirmOnly(dialog, confirmLabel);
    return;
  }

  if (isDangerousIntent()) {
    DialogFooter.withDangerousConfirm(dialog, cancelLabel, confirmLabel);
    return;
  }

  DialogFooter.with(dialog, cancelLabel, confirmLabel);
}

private boolean hasCancelButton() {
  return cancelLabel != null && cancelAction != null;
}

private boolean isDangerousIntent() {
  return intent == Intent.DANGER || intent == Intent.WARNING;
}