private Div buildDetailTier(ConnectedDatasetView view) {
  var row = createDetailRow();

  addCreators(row, view.creators());
  addTextDetail(row, "Community", view.community());
  addExperimentDetail(row, view);
  addAttribution(row, view);

  return row;
}

private Div createDetailRow() {
  var row = new Div();
  row.addClassNames("flex-horizontal", "items-start");
  row.getStyle()
      .set("padding", "var(--lumo-space-m)")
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

private void addTextDetail(Div row, String label, String value) {
  if (hasText(value)) {
    addDetailCell(row, label, value);
  }
}

private void addExperimentDetail(Div row, ConnectedDatasetView view) {
  String experimentId = view.experimentId();
  if (experimentId == null) {
    return;
  }

  String experimentName = hasText(view.experimentName())
      ? view.experimentName()
      : experimentId;

  addDetailCellComponent(
      row,
      "Linked Experiment",
      createExperimentComponent(experimentId, experimentName));
}

private Component createExperimentComponent(
    String experimentId,
    String experimentName) {

  Component component;
  if (context.projectId().isPresent()) {
    String href = AppRoutes.ProjectRoutes.EXPERIMENT.formatted(
        context.projectId().get().value(),
        experimentId);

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
  String connectedBy = view.connectedByDisplayName();
  LocalDate connectedOn = toUtcDate(view.connectedOn());

  if (!hasText(connectedBy) && connectedOn == null) {
    return;
  }

  var attribution = new StringBuilder("connected");
  if (connectedOn != null) {
    attribution.append(" on ").append(connectedOn.format(DATE_FMT));
  }
  if (hasText(connectedBy)) {
    attribution.append(" by ").append(connectedBy);
  }

  var attributionCell = new Div();
  attributionCell.addClassName("extra-small-body-text");
  attributionCell.getStyle()
      .set("color", SECONDARY_COLOR)
      .set("font-style", "italic");
  attributionCell.setText(attribution.toString());
  row.add(attributionCell);
}

private LocalDate toUtcDate(Instant instant) {
  return instant == null ? null : LocalDate.ofInstant(instant, ZoneOffset.UTC);
}

private boolean hasText(String value) {
  return value != null && !value.isBlank();
}