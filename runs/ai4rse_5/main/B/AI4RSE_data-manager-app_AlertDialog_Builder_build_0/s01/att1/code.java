public AlertDialog build() {
  Objects.requireNonNull(
      confirmLabel,
      "confirmButton(label, action) must be set before building");
  Objects.requireNonNull(
      confirmAction,
      "confirmButton(label, action) must be set before building");

  var dialog = AppDialog.small();

  DialogHeader.withIcon(dialog, title, resolveIcon());

  var messageContainer = new Div(new Span(message));
  DialogBody.withoutUserInput(dialog, messageContainer);

  if (!hasCancelButton()) {
    DialogFooter.withConfirmOnly(dialog, confirmLabel);
  } else if (hasDangerousIntent()) {
    DialogFooter.withDangerousConfirm(dialog, cancelLabel, confirmLabel);
  } else {
    DialogFooter.with(dialog, cancelLabel, confirmLabel);
  }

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

private boolean hasCancelButton() {
  return cancelLabel != null && cancelAction != null;
}

private boolean hasDangerousIntent() {
  return intent == Intent.DANGER || intent == Intent.WARNING;
}