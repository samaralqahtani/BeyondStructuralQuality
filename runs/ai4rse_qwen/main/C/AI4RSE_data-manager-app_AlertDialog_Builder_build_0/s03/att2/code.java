public AlertDialog build() {
    validateConfirmButtonRequirements();
    
    com.example.AppDialog dialog = com.example.AppDialog.small();
    
    setupDialogHeader(dialog);
    setupDialogBody(dialog);
    setupDialogFooter(dialog);
    setupDialogActions(dialog);
    
    return new AlertDialog(dialog);
}

private void validateConfirmButtonRequirements() {
    Objects.requireNonNull(confirmLabel,
        "confirmButton(label, action) must be set before building");
    Objects.requireNonNull(confirmAction,
        "confirmButton(label, action) must be set before building");
}

private void setupDialogHeader(com.example.AppDialog dialog) {
    com.example.Icon icon = resolveIcon();
    com.example.DialogHeader.withIcon(dialog, title, icon);
}

private void setupDialogBody(com.example.AppDialog dialog) {
    com.vaadin.flow.component.html.Div messageDiv = new com.vaadin.flow.component.html.Div();
    messageDiv.add(new com.vaadin.flow.component.html.Span(message));
    com.example.DialogBody.withoutUserInput(dialog, messageDiv);
}

private void setupDialogFooter(com.example.AppDialog dialog) {
    boolean hasCancel = cancelLabel != null && cancelAction != null;
    
    if (isDangerousIntent() && hasCancel) {
        com.example.DialogFooter.withDangerousConfirm(dialog, cancelLabel, confirmLabel);
    } else if (hasCancel) {
        com.example.DialogFooter.with(dialog, cancelLabel, confirmLabel);
    } else {
        com.example.DialogFooter.withConfirmOnly(dialog, confirmLabel);
    }
}

private boolean isDangerousIntent() {
    return intent == com.example.Intent.DANGER || intent == com.example.Intent.WARNING;
}

private void setupDialogActions(com.example.AppDialog dialog) {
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