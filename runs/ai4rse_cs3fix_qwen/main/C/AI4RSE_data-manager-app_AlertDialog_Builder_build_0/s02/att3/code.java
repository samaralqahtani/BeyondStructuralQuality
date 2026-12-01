public AlertDialog build() {
  Objects.requireNonNull(confirmLabel,
      "confirmButton(label, action) must be set before building");
  Objects.requireNonNull(confirmAction,
      "confirmButton(label, action) must be set before building");

  var dialog = AppDialog.small();
  
  setupDialogContent(dialog);
  setupDialogActions(dialog);
  
  return new AlertDialog(dialog);
}

private void setupDialogContent(AppDialog dialog) {
  // Icon — intent-driven colour via IconFactory for WARNING/DANGER,
  // colour-neutral for ERROR/INFO.
  var icon = resolveIcon();
  DialogHeader.withIcon(dialog, title, icon);

  // Body — message text wrapped in a span so Vaadin does not interpret
  // HTML; the existing dialog styling handles typography.
  var messageDiv = new Div();
  messageDiv.add(new Span(message));
  DialogBody.withoutUserInput(dialog, messageDiv);

  // Footer — DANGER and WARNING intents get a red confirm button via the
  // withDangerousConfirm helper; other intents use the default primary
  // style. If no cancel action is set, the builder skips the cancel
  // button (single-action confirmation).
  setupDialogFooter(dialog);
}

private void setupDialogFooter(AppDialog dialog) {
  boolean hasCancel = cancelLabel != null && cancelAction != null;
  boolean isDangerous = intent == Intent.DANGER || intent == Intent.WARNING;
  
  if (isDangerous && hasCancel) {
    DialogFooter.withDangerousConfirm(dialog, cancelLabel, confirmLabel);
  } else if (hasCancel) {
    DialogFooter.with(dialog, cancelLabel, confirmLabel);
  } else {
    DialogFooter.withConfirmOnly(dialog, confirmLabel);
  }
}

private void setupDialogActions(AppDialog dialog) {
  // Actions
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