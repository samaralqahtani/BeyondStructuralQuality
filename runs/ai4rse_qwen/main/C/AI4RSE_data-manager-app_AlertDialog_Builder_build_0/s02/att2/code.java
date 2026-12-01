public AlertDialog build() {
    validateRequiredFields();
    
    Dialog dialog = AppDialog.small();
    setupDialogHeader(dialog);
    setupDialogBody(dialog);
    setupDialogFooter(dialog);
    setupDialogActions(dialog);
    
    return new AlertDialog(dialog);
}

private void validateRequiredFields() {
    Objects.requireNonNull(confirmLabel,
        "confirmButton(label, action) must be set before building");
    Objects.requireNonNull(confirmAction,
        "confirmButton(label, action) must be set before building");
}

private void setupDialogHeader(Dialog dialog) {
    Icon icon = resolveIcon();
    DialogHeader.withIcon(dialog, title, icon);
}

private void setupDialogBody(Dialog dialog) {
    Div messageDiv = new Div();
    messageDiv.add(new Span(message));
    DialogBody.withoutUserInput(dialog, messageDiv);
}

private void setupDialogFooter(Dialog dialog) {
    boolean hasCancel = (cancelLabel != null && cancelAction != null);
    
    if (isDangerousIntent() && hasCancel) {
        DialogFooter.withDangerousConfirm(dialog, cancelLabel, confirmLabel);
    } else if (hasCancel) {
        DialogFooter.with(dialog, cancelLabel, confirmLabel);
    } else {
        DialogFooter.withConfirmOnly(dialog, confirmLabel);
    }
}

private boolean isDangerousIntent() {
    return (intent == Intent.DANGER || intent == Intent.WARNING);
}

private void setupDialogActions(Dialog dialog) {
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