public AlertDialog build() {
  var confirmedAction = Objects.requireNonNull(
      confirmAction,
      "confirmButton(label, action) must be set before building");
  var confirmedLabel = Objects.requireNonNull(
      confirmLabel,
      "confirmButton(label, action) must be set before building");

  var dialog = AppDialog.small();

  DialogHeader.withIcon(dialog, title, resolveIcon());

  var messageContainer = new Div(new Span(message));
  DialogBody.withoutUserInput(dialog, messageContainer);

  var hasCancelAction = cancelLabel != null && cancelAction != null;
  var requiresDangerousConfirm =
      intent == Intent.DANGER || intent == Intent.WARNING;

  if (!hasCancelAction) {
    DialogFooter.withConfirmOnly(dialog, confirmedLabel);
  } else if (requiresDangerousConfirm) {
    DialogFooter.withDangerousConfirm(dialog, cancelLabel, confirmedLabel);
  } else {
    DialogFooter.with(dialog, cancelLabel, confirmedLabel);
  }

  dialog.registerConfirmAction(() -> {
    dialog.close();
    confirmedAction.execute();
  });

  if (hasCancelAction) {
    var configuredCancelAction = cancelAction;
    dialog.registerCancelAction(() -> {
      dialog.close();
      configuredCancelAction.execute();
    });
  }

  return new AlertDialog(dialog);
}