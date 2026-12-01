public AlertDialog build() {
    validateRequiredFields();
    
    var dialog = createDialogWithHeader();
    addMessageBody(dialog);
    configureFooter(dialog);
    registerActions(dialog);
    
    return new AlertDialog(dialog);
}

private void validateRequiredFields() {
    Objects.requireNonNull(confirmLabel,
        "confirmButton(label, action) must be set before building");
    Objects.requireNonNull(confirmAction,
        "confirmButton(label, action) must be set before building");
}

private Dialog createDialogWithHeader() {
    var dialog = AppDialog.small();
    var icon = resolveIcon();
    DialogHeader.withIcon(dialog, title, icon);
    return dialog;
}

private void addMessageBody(Dialog dialog) {
    var messageDiv = new Div();
    messageDiv.add(new Span(message));
    DialogBody.withoutUserInput(dialog, messageDiv);
}

private void configureFooter(Dialog dialog) {
    boolean hasCancel = cancelLabel != null && cancelAction != null;
    
    if (isDangerousIntent() && hasCancel) {
        DialogFooter.withDangerousConfirm(dialog, cancelLabel, confirmLabel);
    } else if (hasCancel) {
        DialogFooter.with(dialog, cancelLabel, confirmLabel);
    } else {
        DialogFooter.withConfirmOnly(dialog, confirmLabel);
    }
}

private boolean isDangerousIntent() {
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