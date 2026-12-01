private Div buildDetailTier(ConnectedDatasetView view) {
  var row = createDetailTierRow();

  addCreators(row, view.creators());
  addCommunity(row, view.community());
  addLinkedExperiment(row, view);
  addAttribution(row, view);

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
  if (view.experimentId() == null) {
    return;
  }

  var experimentName = view.experimentName() != null
      ? view.experimentName()
      : view.experimentId();

  addDetailCellComponent(
      row,
      "Linked Experiment",
      createExperimentComponent(view.experimentId(), experimentName));
}

private Component createExperimentComponent(
    String experimentId,
    String experimentName) {

  Component component;

  if (context.projectId().isPresent()) {
    var projectId = context.projectId().orElseThrow().value();
    var href = AppRoutes.ProjectRoutes.EXPERIMENT.formatted(
        projectId, experimentId);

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

private void addAttribution(Div row, ConnectedDatasetView view) {
  var attribution = buildAttribution(view);
  if (attribution == null) {
    return;
  }

  var attributionCell = new Div(attribution);
  attributionCell.addClassName("extra-small-body-text");
  attributionCell.getStyle()
      .set("color", SECONDARY_COLOR)
      .set("font-style", "italic");
  row.add(attributionCell);
}

private String buildAttribution(ConnectedDatasetView view) {
  var connectedOn = view.connectedOn() == null
      ? null
      : LocalDate.ofInstant(view.connectedOn(), ZoneOffset.UTC);
  var connectedBy = view.connectedByDisplayName();

  var details = new ArrayList<String>(2);

  if (connectedOn != null) {
    details.add("on " + connectedOn.format(DATE_FMT));
  }
  if (hasText(connectedBy)) {
    details.add("by " + connectedBy);
  }

  return details.isEmpty()
      ? null
      : "connected " + String.join(" ", details);
}

private boolean hasText(String value) {
  return value != null && !value.isBlank();
}