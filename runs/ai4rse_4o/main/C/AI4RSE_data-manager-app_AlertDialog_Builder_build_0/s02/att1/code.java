public AlertDialog build() {
    validateRequiredFields();

    var dialog = AppDialog.small();

    setupDialogHeader(dialog);
    setupDialogBody(dialog);
    setupDialogFooter(dialog);
    registerDialogActions(dialog);

    return new AlertDialog(dialog);
}

private void validateRequiredFields() {
    Objects.requireNonNull(confirmLabel, "confirmButton(label, action) must be set before building");
    Objects.requireNonNull(confirmAction, "confirmButton(label, action) must be set before building");
}

private void setupDialogHeader(AppDialog dialog) {
    var icon = resolveIcon();
    DialogHeader.withIcon(dialog, title, icon);
}

private void setupDialogBody(AppDialog dialog) {
    var messageDiv = new Div();
    messageDiv.add(new Span(message));
    DialogBody.withoutUserInput(dialog, messageDiv);
}

private void setupDialogFooter(AppDialog dialog) {
    if (isDangerOrWarningIntent() && hasCancelAction()) {
        DialogFooter.withDangerousConfirm(dialog, cancelLabel, confirmLabel);
    } else if (hasCancelAction()) {
        DialogFooter.with(dialog, cancelLabel, confirmLabel);
    } else {
        DialogFooter.withConfirmOnly(dialog, confirmLabel);
    }
}

private boolean isDangerOrWarningIntent() {
    return intent == Intent.DANGER || intent == Intent.WARNING;
}

private boolean hasCancelAction() {
    return cancelLabel != null && cancelAction != null;
}

private void registerDialogActions(AppDialog dialog) {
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