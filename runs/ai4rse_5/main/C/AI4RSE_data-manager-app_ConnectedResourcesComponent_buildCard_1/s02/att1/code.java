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
  addAccessDetail(headerRow, view.accessDetail());
  headerRow.add(createSpacer());
  addPublicationDate(headerRow, view.publicationDate());
  addRemoveButton(headerRow, view);

  return headerRow;
}

private void addTagIfPresent(Div container, TagType tagType, String value) {
  if (isPresent(value)) {
    container.add(DataSetTagFactory.create(tagType, value));
  }
}

private void addAccessDetail(Div headerRow, String accessDetail) {
  if (!isPresent(accessDetail)) {
    return;
  }

  var detailNote = createSecondaryText(accessDetail);
  detailNote.getStyle().set("font-style", "italic");
  headerRow.add(detailNote);
}

private Div createSpacer() {
  var spacer = new Div();
  spacer.getStyle().set("flex-grow", "1");
  return spacer;
}

private void addPublicationDate(Div headerRow, LocalDate publicationDate) {
  if (publicationDate != null) {
    headerRow.add(createSecondaryText(
        "Published: " + publicationDate.format(DATE_FMT)));
  }
}

private void addRemoveButton(Div headerRow, ConnectedDatasetView view) {
  if (!writeAllowed) {
    return;
  }

  var removeButton = new Button(VaadinIcon.TRASH.create());
  removeButton.addThemeVariants(
      ButtonVariant.LUMO_TERTIARY_INLINE,
      ButtonVariant.LUMO_ERROR);
  removeButton.getElement().setAttribute("title", "Remove dataset connection");
  removeButton.getElement().setAttribute("aria-label", "Remove dataset connection");
  removeButton.addClickListener(event -> fireRemoveDatasetClick(view.id()));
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

  metaRow.add(createPidLink(view.pid()));
  addVersion(metaRow, view.version());
  addAccessLink(metaRow, view.accessLink());

  return metaRow;
}

private Anchor createPidLink(String pid) {
  String href = pid.startsWith("http") ? pid : "https://doi.org/" + pid;
  var link = new Anchor(href, pid);
  link.setTarget(AnchorTarget.BLANK);
  link.addClassName("extra-small-body-text");
  return link;
}

private void addVersion(Div metaRow, String version) {
  if (!isPresent(version)) {
    return;
  }

  addMetaSeparator(metaRow);
  metaRow.add(createSecondaryText(
      "v" + version.replaceFirst("^v", "")));
}

private void addAccessLink(Div metaRow, String accessLink) {
  if (!isPresent(accessLink)) {
    return;
  }

  addMetaSeparator(metaRow);

  var link = new Anchor(accessLink, "Access ↗");
  link.setTarget(AnchorTarget.BLANK);
  link.addClassName("extra-small-body-text");
  link.getElement().setAttribute("title", accessLink);
  metaRow.add(link);
}

private Span createSecondaryText(String text) {
  var span = new Span(text);
  span.addClassName("extra-small-body-text");
  span.getStyle().set("color", SECONDARY_COLOR);
  return span;
}

private boolean isPresent(String value) {
  return value != null && !value.isBlank();
}