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
  card.addClassName("rounded-02");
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

  addTagIfPresent(headerRow, TagType.PROVIDER, view.resourceProvider());
  headerRow.add(DataSetTagFactory.create(TagType.ACCESS_TYPE, view.isPublic()));
  addTagIfPresent(headerRow, TagType.DATA_SET_TYPE, view.resourceType());
  addAccessDetailIfPresent(headerRow, view.accessDetail());

  var spacer = new Div();
  spacer.getStyle().set("flex-grow", "1");
  headerRow.add(spacer);

  addPublicationDateIfPresent(headerRow, view.publicationDate());
  addRemoveButtonIfAllowed(headerRow, view.id());

  return headerRow;
}

private void addTagIfPresent(Div container, TagType type, String value) {
  if (hasText(value)) {
    container.add(DataSetTagFactory.create(type, value));
  }
}

private void addAccessDetailIfPresent(Div headerRow, String accessDetail) {
  if (!hasText(accessDetail)) {
    return;
  }

  var detailNote = secondaryText(accessDetail);
  detailNote.getStyle().set("font-style", "italic");
  headerRow.add(detailNote);
}

private void addPublicationDateIfPresent(Div headerRow, LocalDate publicationDate) {
  if (publicationDate != null) {
    headerRow.add(secondaryText(
        "Published: " + publicationDate.format(DATE_FMT)));
  }
}

private void addRemoveButtonIfAllowed(Div headerRow, Object datasetId) {
  if (!writeAllowed) {
    return;
  }

  var removeButton = new Button(VaadinIcon.TRASH.create());
  removeButton.addThemeVariants(
      ButtonVariant.LUMO_TERTIARY_INLINE,
      ButtonVariant.LUMO_ERROR);
  removeButton.getElement().setAttribute("title", "Remove dataset connection");
  removeButton.getElement().setAttribute("aria-label", "Remove dataset connection");
  removeButton.addClickListener(event -> fireRemoveDatasetClick(datasetId));
  headerRow.add(removeButton);
}

private Div buildTitleBlock(ConnectedDatasetView view) {
  var titleBlock = new Div();
  titleBlock.getStyle()
      .set("padding",
          "0 var(--lumo-space-m) var(--lumo-space-m) var(--lumo-space-m)")
      .set("min-width", "0");

  var title = new Span(view.title());
  title.addClassName("normal-body-text");
  title.getStyle()
      .set("font-weight", "600")
      .set("line-height", "1.4");

  titleBlock.add(title);
  return titleBlock;
}

private Div buildMetaRow(ConnectedDatasetView view) {
  var metaRow = new Div();
  metaRow.addClassNames("flex-horizontal", "items-center", "gap-03");
  metaRow.getStyle()
      .set("padding",
          "0 var(--lumo-space-m) var(--lumo-space-m) var(--lumo-space-m)")
      .set("flex-wrap", "wrap");

  metaRow.add(buildPidLink(view.pid()));
  addVersionIfPresent(metaRow, view.version());
  addAccessLinkIfPresent(metaRow, view.accessLink());

  return metaRow;
}

private Anchor buildPidLink(String pid) {
  String href = pid.startsWith("http") ? pid : "https://doi.org/" + pid;
  var link = new Anchor(href, pid);
  link.setTarget(AnchorTarget.BLANK);
  link.addClassName("extra-small-body-text");
  return link;
}

private void addVersionIfPresent(Div metaRow, String version) {
  if (!hasText(version)) {
    return;
  }

  addMetaSeparator(metaRow);
  metaRow.add(secondaryText("v" + version.replaceFirst("^v", "")));
}

private void addAccessLinkIfPresent(Div metaRow, String accessLink) {
  if (!hasText(accessLink)) {
    return;
  }

  addMetaSeparator(metaRow);

  var link = new Anchor(accessLink, "Access ↗");
  link.setTarget(AnchorTarget.BLANK);
  link.addClassName("extra-small-body-text");
  link.getElement().setAttribute("title", accessLink);
  metaRow.add(link);
}

private Span secondaryText(String text) {
  var span = new Span(text);
  span.addClassName("extra-small-body-text");
  span.getStyle().set("color", SECONDARY_COLOR);
  return span;
}

private boolean hasText(String value) {
  return value != null && !value.isBlank();
}