private Div buildDetailTier(ConnectedDatasetView view) {
  Div row = createDetailRow();

  addCreators(row, view.creators());
  addCommunity(row, view.community());
  addLinkedExperiment(row, view);
  addAttribution(row, view.connectedByDisplayName(), view.connectedOn());

  return row;
}

private Div createDetailRow() {
  Div row = new Div();
  row.addClassNames("flex-horizontal", "items-start");
  row.getStyle()
      .set("padding", "var(--lumo-space-m) var(--lumo-space-m)")
      .set("flex-wrap", "wrap")
      .set("gap", "var(--lumo-space-m) var(--lumo-space-xl)")
      .set("background-color", "var(--lumo-contrast-5pct)")
      .set("border-top", "2px solid var(--lumo-contrast-10pct)");
  return row;
}

private void addCreators(Div row, List<String> creators) {
  if (creators != null && !creators.isEmpty()) {
    addDetailCellCreator(row, creators);
  }
}

private void addCommunity(Div row, String community) {
  if (hasText(community)) {
    addDetailCell(row, "Community", community);
  }
}

private void addLinkedExperiment(Div row, ConnectedDatasetView view) {
  if (view.experimentId() == null) {
    return;
  }

  String experimentName = hasText(view.experimentName())
      ? view.experimentName()
      : view.experimentId();

  addDetailCellComponent(
      row,
      "Linked Experiment",
      createExperimentComponent(view.experimentId(), experimentName));
}

private Component createExperimentComponent(String experimentId, String experimentName) {
  if (context.projectId().isEmpty()) {
    Span experiment = new Span(experimentName);
    experiment.addClassName("extra-small-body-text");
    return experiment;
  }

  String href = AppRoutes.ProjectRoutes.EXPERIMENT.formatted(
      context.projectId().get().value(),
      experimentId);

  Anchor experiment = new Anchor(href, experimentName);
  experiment.setTarget(AnchorTarget.BLANK);
  experiment.addClassName("extra-small-body-text");
  experiment.getStyle().set("color", "var(--lumo-primary-text-color)");
  return experiment;
}

private void addAttribution(Div row, String connectedBy, Instant connectedAt) {
  String attribution = buildAttribution(connectedBy, connectedAt);
  if (attribution == null) {
    return;
  }

  Div attributionCell = new Div();
  attributionCell.addClassName("extra-small-body-text");
  attributionCell.getStyle()
      .set("color", SECONDARY_COLOR)
      .set("font-style", "italic");
  attributionCell.setText(attribution);
  row.add(attributionCell);
}

private String buildAttribution(String connectedBy, Instant connectedAt) {
  LocalDate connectedOn = connectedAt == null
      ? null
      : LocalDate.ofInstant(connectedAt, ZoneOffset.UTC);

  if (connectedOn == null && !hasText(connectedBy)) {
    return null;
  }

  StringBuilder attribution = new StringBuilder("connected");
  if (connectedOn != null) {
    attribution.append(" on ").append(connectedOn.format(DATE_FMT));
  }
  if (hasText(connectedBy)) {
    attribution.append(" by ").append(connectedBy);
  }
  return attribution.toString();
}

private boolean hasText(String value) {
  return value != null && !value.isBlank();
}