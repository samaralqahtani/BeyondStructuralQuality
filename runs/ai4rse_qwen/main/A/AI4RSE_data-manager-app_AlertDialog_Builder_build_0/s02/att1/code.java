public AlertDialog build() {
    validateRequiredFields();
    
    var dialog = AppDialog.small();
    
    setupHeader(dialog);
    setupBody(dialog);
    setupFooter(dialog);
    setupActions(dialog);
    
    return new AlertDialog(dialog);
}

private void validateRequiredFields() {
    Objects.requireNonNull(confirmLabel,
        "confirmButton(label, action) must be set before building");
    Objects.requireNonNull(confirmAction,
        "confirmButton(label, action) must be set before building");
}

private void setupHeader(AppDialog dialog) {
    var icon = resolveIcon();
    DialogHeader.withIcon(dialog, title, icon);
}

private void setupBody(AppDialog dialog) {
    var messageDiv = new Div();
    messageDiv.add(new Span(message));
    DialogBody.withoutUserInput(dialog, messageDiv);
}

private void setupFooter(AppDialog dialog) {
    if (isDangerousIntentWithCancel()) {
        DialogFooter.withDangerousConfirm(dialog, cancelLabel, confirmLabel);
    } else if (hasCancelOption()) {
        DialogFooter.with(dialog, cancelLabel, confirmLabel);
    } else {
        DialogFooter.withConfirmOnly(dialog, confirmLabel);
    }
}

private boolean isDangerousIntentWithCancel() {
    return (intent == Intent.DANGER || intent == Intent.WARNING) 
        && hasCancelOption();
}

private boolean hasCancelOption() {
    return cancelLabel != null && cancelAction != null;
}

private void setupActions(AppDialog dialog) {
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