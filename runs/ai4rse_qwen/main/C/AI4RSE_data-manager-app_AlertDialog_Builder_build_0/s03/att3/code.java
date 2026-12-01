public AlertDialog build() {
    Objects.requireNonNull(confirmLabel,
        "confirmButton(label, action) must be set before building");
    Objects.requireNonNull(confirmAction,
        "confirmButton(label, action) must be set before building");

    var dialog = AppDialog.small();
    
    setupDialogHeader(dialog);
    setupDialogBody(dialog);
    setupDialogFooter(dialog);
    setupDialogActions(dialog);
    
    return new AlertDialog(dialog);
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
    boolean hasCancel = cancelLabel != null && cancelAction != null;
    
    if ((intent == Intent.DANGER || intent == Intent.WARNING) && hasCancel) {
        DialogFooter.withDangerousConfirm(dialog, cancelLabel, confirmLabel);
    } else if (hasCancel) {
        DialogFooter.with(dialog, cancelLabel, confirmLabel);
    } else {
        DialogFooter.withConfirmOnly(dialog, confirmLabel);
    }
}

private void setupDialogActions(AppDialog dialog) {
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