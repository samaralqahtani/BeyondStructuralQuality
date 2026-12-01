public AlertDialog build() {
    Objects.requireNonNull(confirmLabel,
        "confirmButton(label, action) must be set before building");
    Objects.requireNonNull(confirmAction,
        "confirmButton(label, action) must be set before building");

    var dialog = AppDialog.small();
    
    // Setup header with icon
    var icon = resolveIcon();
    DialogHeader.withIcon(dialog, title, icon);
    
    // Setup body with message
    var messageDiv = new Div();
    messageDiv.add(new Span(message));
    DialogBody.withoutUserInput(dialog, messageDiv);
    
    // Setup footer based on intent and available actions
    setupDialogFooter(dialog);
    
    // Register action callbacks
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

private void setupDialogFooter(com.vaadin.flow.component.dialog.Dialog dialog) {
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