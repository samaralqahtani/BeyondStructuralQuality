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

  boolean hasCancelButton = cancelLabel != null && cancelAction != null;
  boolean requiresDangerousConfirm =
      intent == Intent.DANGER || intent == Intent.WARNING;

  if (!hasCancelButton) {
    DialogFooter.withConfirmOnly(dialog, confirmLabel);
  } else if (requiresDangerousConfirm) {
    DialogFooter.withDangerousConfirm(dialog, cancelLabel, confirmLabel);
  } else {
    DialogFooter.with(dialog, cancelLabel, confirmLabel);
  }

  dialog.registerConfirmAction(() -> {
    dialog.close();
    confirmAction.execute();
  });

  java.util.Optional.ofNullable(cancelAction).ifPresent(action ->
      dialog.registerCancelAction(() -> {
        dialog.close();
        action.execute();
      }));

  return new AlertDialog(dialog);
}