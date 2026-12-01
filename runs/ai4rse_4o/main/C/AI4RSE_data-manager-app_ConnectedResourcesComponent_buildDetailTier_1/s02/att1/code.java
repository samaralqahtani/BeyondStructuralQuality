private Div buildDetailTier(ConnectedDatasetView view) {
    Div row = createStyledRow();

    addCreatorsCell(row, view.creators());
    addCommunityCell(row, view.community());
    addLinkedExperimentCell(row, view);
    addAttributionCell(row, view.connectedByDisplayName(), view.connectedOn());

    return row;
}

private Div createStyledRow() {
    Div row = new Div();
    row.addClassNames("flex-horizontal", "items-start");
    row.getStyle().set("padding", "var(--lumo-space-m) var(--lumo-space-m)");
    row.getStyle().set("flex-wrap", "wrap");
    row.getStyle().set("gap", "var(--lumo-space-m) var(--lumo-space-xl)");
    row.getStyle().set("background-color", "var(--lumo-contrast-5pct)");
    row.getStyle().set("border-top", "2px solid var(--lumo-contrast-10pct)");
    return row;
}

private void addCreatorsCell(Div row, List<String> creators) {
    if (creators != null && !creators.isEmpty()) {
        addDetailCellCreator(row, creators);
    }
}

private void addCommunityCell(Div row, String community) {
    if (community != null && !community.isBlank()) {
        addDetailCell(row, "Community", community);
    }
}

private void addLinkedExperimentCell(Div row, ConnectedDatasetView view) {
    if (view.experimentId() != null) {
        String expName = view.experimentName() != null ? view.experimentName() : view.experimentId();
        Component experimentComponent = createExperimentComponent(view, expName);
        addDetailCellComponent(row, "Linked Experiment", experimentComponent);
    }
}

private Component createExperimentComponent(ConnectedDatasetView view, String expName) {
    if (context.projectId().isPresent()) {
        String href = AppRoutes.ProjectRoutes.EXPERIMENT.formatted(
            context.projectId().get().value(), view.experimentId());
        Anchor anchor = new Anchor(href, expName);
        anchor.setTarget(AnchorTarget.BLANK);
        anchor.addClassName("extra-small-body-text");
        anchor.getStyle().set("color", "var(--lumo-primary-text-color)");
        return anchor;
    } else {
        Span span = new Span(expName);
        span.addClassName("extra-small-body-text");
        return span;
    }
}

private void addAttributionCell(Div row, String connectedBy, Instant connectedOnInstant) {
    LocalDate connectedOn = connectedOnInstant != null
        ? LocalDate.ofInstant(connectedOnInstant, ZoneOffset.UTC)
        : null;

    if (isNotBlank(connectedBy) && connectedOn != null) {
        addAttributionText(row, "connected on " + connectedOn.format(DATE_FMT) + " by " + connectedBy);
    } else if (isNotBlank(connectedBy)) {
        addAttributionText(row, "connected by " + connectedBy);
    } else if (connectedOn != null) {
        addAttributionText(row, "connected on " + connectedOn.format(DATE_FMT));
    }
}

private boolean isNotBlank(String value) {
    return value != null && !value.isBlank();
}

private void addAttributionText(Div row, String text) {
    Div attribCell = new Div();
    attribCell.addClassName("extra-small-body-text");
    attribCell.getStyle().set("color", SECONDARY_COLOR);
    attribCell.getStyle().set("font-style", "italic");
    attribCell.setText(text);
    row.add(attribCell);
}