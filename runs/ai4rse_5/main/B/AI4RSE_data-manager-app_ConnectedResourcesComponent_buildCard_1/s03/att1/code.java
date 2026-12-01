private Component buildCard(ConnectedDatasetView view) {
  var card = createCard();
  card.add(
      buildHeaderRow(view),
      buildTitleBlock(view),
      buildMetaRow(view),
      buildDetailTier(view));
  return card;
}

private Div createCard() {
  var card = new Div();
  card.addClassNames("rounded-02");
  card.getStyle()
      .set("display", "flex")
      .set("flex-direction", "column")
      .set("padding", "0")
      .set("overflow", "hidden")
      .set("background-color", "var(--lumo-base-color)")
      .set("border", "1px solid var(--lumo-contrast-20pct)");
  return card;
}

private Div buildHeaderRow(ConnectedDatasetView view) {
  var headerRow = new Div();
  headerRow.addClassNames("flex-horizontal", "items-center", "gap-03");
  headerRow.getStyle()
      .set("padding",
          "var(--lumo-space-m) var(--lumo-space-m) var(--lumo-space-s) var(--lumo-space-m)")
      .set("flex-wrap", "wrap");

  addProviderTag(headerRow, view.resourceProvider());
  headerRow.add(DataSetTagFactory.create(TagType.ACCESS_TYPE, view.isPublic()));
  addResourceTypeTag(headerRow, view.resourceType());
  addAccessDetail(headerRow, view.accessDetail());
  headerRow.add(createHeaderSpacer());
  addPublicationDate(headerRow, view.publicationDate());
  addRemoveButton(headerRow, view.id());

  return headerRow;
}

private void addProviderTag(Div headerRow, String provider) {
  if (hasText(provider)) {
    headerRow.add(DataSetTagFactory.create(TagType.PROVIDER, provider));
  }
}

private void addResourceTypeTag(Div headerRow, String resourceType) {
  if (hasText(resourceType)) {
    headerRow.add(DataSetTagFactory.create(TagType.DATA_SET_TYPE, resourceType));
  }
}

private void addAccessDetail(Div headerRow, String accessDetail) {
  if (!hasText(accessDetail)) {
    return;
  }

  var detailNote = new Span(accessDetail);
  detailNote.addClassName("extra-small-body-text");
  detailNote.getStyle()
      .set("color", SECONDARY_COLOR)
      .set("font-style", "italic");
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

  var dateSpan = new Span("Published: " + publicationDate.format(DATE_FMT));
  dateSpan.addClassName("extra-small-body-text");
  dateSpan.getStyle().set("color", SECONDARY_COLOR);
  headerRow.add(dateSpan);
}

private void addRemoveButton(Div headerRow, String datasetId) {
  if (!writeAllowed) {
    return;
  }

  var removeButton = new Button(VaadinIcon.TRASH.create());
  removeButton.addThemeVariants(
      ButtonVariant.LUMO_TERTIARY_INLINE,
      ButtonVariant.LUMO_ERROR);
  removeButton.getElement()
      .setAttribute("title", "Remove dataset connection")
      .setAttribute("aria-label", "Remove dataset connection");
  removeButton.addClickListener(event -> fireRemoveDatasetClick(datasetId));
  headerRow.add(removeButton);
}

private Div buildTitleBlock(ConnectedDatasetView view) {
  var titleBlock = new Div();
  titleBlock.getStyle()
      .set("padding",
          "0 var(--lumo-space-m) var(--lumo-space-m) var(--lumo-space-m)")
      .set("min-width", "0");

  var titleSpan = new Span(view.title());
  titleSpan.addClassNames("normal-body-text");
  titleSpan.getStyle()
      .set("font-weight", "600")
      .set("line-height", "1.4");

  titleBlock.add(titleSpan);
  return titleBlock;
}

private Div buildMetaRow(ConnectedDatasetView view) {
  var metaRow = new Div();
  metaRow.addClassNames("flex-horizontal", "items-center", "gap-03");
  metaRow.getStyle()
      .set("padding",
          "0 var(--lumo-space-m) var(--lumo-space-m) var(--lumo-space-m)")
      .set("flex-wrap", "wrap");

  metaRow.add(createPidLink(view.pid()));
  addVersion(metaRow, view.version());
  addAccessLink(metaRow, view.accessLink());

  return metaRow;
}

private Anchor createPidLink(String pid) {
  String href = pid.startsWith("http") ? pid : "https://doi.org/" + pid;
  var pidLink = new Anchor(href, pid);
  pidLink.setTarget(AnchorTarget.BLANK);
  pidLink.addClassName("extra-small-body-text");
  return pidLink;
}

private void addVersion(Div metaRow, String version) {
  if (!hasText(version)) {
    return;
  }

  var versionSpan = new Span("v" + version.replaceFirst("^v", ""));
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