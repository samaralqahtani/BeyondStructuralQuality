private Component buildCard(ConnectedDatasetView view) {
  var card = createCardContainer();
  card.add(
      buildHeaderRow(view),
      buildTitleBlock(view),
      buildMetaRow(view),
      buildDetailTier(view));
  return card;
}

private Div createCardContainer() {
  var card = new Div();
  card.addClassNames("rounded-02");
  setStyles(card,
      "display", "flex",
      "flex-direction", "column",
      "padding", "0",
      "overflow", "hidden",
      "background-color", "var(--lumo-base-color)",
      "border", "1px solid var(--lumo-contrast-20pct)");
  return card;
}

private Div buildHeaderRow(ConnectedDatasetView view) {
  var headerRow = new Div();
  headerRow.addClassNames("flex-horizontal", "items-center", "gap-03");
  setStyles(headerRow,
      "padding",
      "var(--lumo-space-m) var(--lumo-space-m) var(--lumo-space-s) var(--lumo-space-m)",
      "flex-wrap", "wrap");

  addHeaderTags(headerRow, view);
  addAccessDetail(headerRow, view.accessDetail());
  headerRow.add(createHeaderSpacer());
  addPublicationDate(headerRow, view.publicationDate());
  addRemoveButton(headerRow, view);

  return headerRow;
}

private void addHeaderTags(Div headerRow, ConnectedDatasetView view) {
  if (hasText(view.resourceProvider())) {
    headerRow.add(DataSetTagFactory.create(
        TagType.PROVIDER, view.resourceProvider()));
  }

  headerRow.add(DataSetTagFactory.create(
      TagType.ACCESS_TYPE, view.isPublic()));

  if (hasText(view.resourceType())) {
    headerRow.add(DataSetTagFactory.create(
        TagType.DATA_SET_TYPE, view.resourceType()));
  }
}

private void addAccessDetail(Div headerRow, String accessDetail) {
  if (!hasText(accessDetail)) {
    return;
  }

  var detailNote = new Span(accessDetail);
  detailNote.addClassName("extra-small-body-text");
  setStyles(detailNote,
      "color", SECONDARY_COLOR,
      "font-style", "italic");
  headerRow.add(detailNote);
}

private Div createHeaderSpacer() {
  var spacer = new Div();
  spacer.getStyle().set("flex-grow", "1");
  return spacer;
}

private void addPublicationDate(Div headerRow, LocalDate publicationDate) {
  if (publicationDate == null) {
    return;
  }

  var dateSpan = new Span(
      "Published: " + publicationDate.format(DATE_FMT));
  dateSpan.addClassName("extra-small-body-text");
  dateSpan.getStyle().set("color", SECONDARY_COLOR);
  headerRow.add(dateSpan);
}

private void addRemoveButton(
    Div headerRow, ConnectedDatasetView view) {
  if (!writeAllowed) {
    return;
  }

  var removeButton = new Button(VaadinIcon.TRASH.create());
  removeButton.addThemeVariants(
      ButtonVariant.LUMO_TERTIARY_INLINE,
      ButtonVariant.LUMO_ERROR);
  removeButton.getElement()
      .setAttribute("title", "Remove dataset connection");
  removeButton.getElement()
      .setAttribute("aria-label", "Remove dataset connection");
  removeButton.addClickListener(
      event -> fireRemoveDatasetClick(view.id()));
  headerRow.add(removeButton);
}

private Div buildTitleBlock(ConnectedDatasetView view) {
  var titleBlock = new Div();
  setStyles(titleBlock,
      "padding",
      "0 var(--lumo-space-m) var(--lumo-space-m) var(--lumo-space-m)",
      "min-width", "0");

  var titleSpan = new Span(view.title());
  titleSpan.addClassName("normal-body-text");
  setStyles(titleSpan,
      "font-weight", "600",
      "line-height", "1.4");

  titleBlock.add(titleSpan);
  return titleBlock;
}

private Div buildMetaRow(ConnectedDatasetView view) {
  var metaRow = new Div();
  metaRow.addClassNames("flex-horizontal", "items-center", "gap-03");
  setStyles(metaRow,
      "padding",
      "0 var(--lumo-space-m) var(--lumo-space-m) var(--lumo-space-m)",
      "flex-wrap", "wrap");

  metaRow.add(createPidLink(view.pid()));
  addVersion(metaRow, view.version());
  addAccessLink(metaRow, view.accessLink());

  return metaRow;
}

private Anchor createPidLink(String pid) {
  String href = pid.startsWith("http")
      ? pid
      : "https://doi.org/" + pid;

  var pidLink = new Anchor(href, pid);
  pidLink.setTarget(AnchorTarget.BLANK);
  pidLink.addClassName("extra-small-body-text");
  return pidLink;
}

private void addVersion(Div metaRow, String version) {
  if (!hasText(version)) {
    return;
  }

  var versionSpan = new Span(
      "v" + version.replaceFirst("^v", ""));
  versionSpan.addClassName("extra-small-body-text");
  versionSpan.getStyle().set("color", SECONDARY_COLOR);

  addMetaSeparator(metaRow);
  metaRow.add(versionSpan);
}

private void addAccessLink(Div metaRow, String accessLink) {
  if (!hasText(accessLink)) {
    return;
  }

  var accessAnchor = new Anchor(accessLink, "Access ↗");
  accessAnchor.setTarget(AnchorTarget.BLANK);
  accessAnchor.addClassName("extra-small-body-text");
  accessAnchor.getElement().setAttribute("title", accessLink);

  addMetaSeparator(metaRow);
  metaRow.add(accessAnchor);
}

private boolean hasText(String value) {
  return value != null && !value.isBlank();
}

private void setStyles(Component component, String... declarations) {
  var style = component.getElement().getStyle();
  for (int index = 0; index < declarations.length; index += 2) {
    style.set(declarations[index], declarations[index + 1]);
  }
}