private Div buildDetailTier(ConnectedDatasetView view) {
  var row = createDetailTierRow();

  addCreators(row, view.creators());
  addCommunity(row, view.community());
  addLinkedExperiment(row, view);
  addAttribution(row, view.connectedByDisplayName(), view.connectedOn());

  return row;
}

private Div createDetailTierRow() {
  var row = new Div();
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
  String experimentId = view.experimentId();
  if (experimentId == null) {
    return;
  }

  String experimentName = view.experimentName() != null
      ? view.experimentName()
      : experimentId;

  addDetailCellComponent(
      row,
      "Linked Experiment",
      createExperimentComponent(experimentId, experimentName));
}

private Component createExperimentComponent(
    String experimentId, String experimentName) {
  Component component;

  if (context.projectId().isPresent()) {
    String href = AppRoutes.ProjectRoutes.EXPERIMENT.formatted(
        context.projectId().get().value(), experimentId);
    var anchor = new Anchor(href, experimentName);
    anchor.setTarget(AnchorTarget.BLANK);
    anchor.getStyle().set("color", "var(--lumo-primary-text-color)");
    component = anchor;
  } else {
    component = new Span(experimentName);
  }

  component.addClassName("extra-small-body-text");
  return component;
}

private void addAttribution(Div row, String connectedBy, Instant connectedAt) {
  LocalDate connectedOn = connectedAt == null
      ? null
      : LocalDate.ofInstant(connectedAt, ZoneOffset.UTC);

  String attribution = buildAttributionText(connectedBy, connectedOn);
  if (attribution == null) {
    return;
  }

  var attributionCell = new Div();
  attributionCell.addClassName("extra-small-body-text");
  attributionCell.getStyle()
      .set("color", SECONDARY_COLOR)
      .set("font-style", "italic");
  attributionCell.setText(attribution);
  row.add(attributionCell);
}

private String buildAttributionText(String connectedBy, LocalDate connectedOn) {
  var details = new ArrayList<String>();

  if (connectedOn != null) {
    details.add("on " + connectedOn.format(DATE_FMT));
  }
  if (hasText(connectedBy)) {
    details.add("by " + connectedBy);
  }

  return details.isEmpty() ? null : "connected " + String.join(" ", details);
}

private boolean hasText(String value) {
  return value != null && !value.isBlank();
}