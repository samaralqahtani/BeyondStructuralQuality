private Component buildCard(ConnectedDatasetView view) {
    var card = createCardContainer();
    card.add(buildHeaderRow(view));
    card.add(buildTitleBlock(view));
    card.add(buildMetaRow(view));
    card.add(buildDetailTier(view));
    return card;
}

private Div createCardContainer() {
    var card = new Div();
    card.addClassNames("rounded-02");
    card.getStyle().set("display", "flex");
    card.getStyle().set("flex-direction", "column");
    card.getStyle().set("padding", "0");
    card.getStyle().set("overflow", "hidden");
    card.getStyle().set("background-color", "var(--lumo-base-color)");
    card.getStyle().set("border", "1px solid var(--lumo-contrast-20pct)");
    return card;
}

private Div buildHeaderRow(ConnectedDatasetView view) {
    var headerRow = createHeaderRowContainer();
    addProviderTag(view, headerRow);
    addAccessBadge(view, headerRow);
    addResourceTypeBadge(view, headerRow);
    addAccessDetail(view, headerRow);
    addSpacer(headerRow);
    addPublicationDate(view, headerRow);
    addRemoveButton(view, headerRow);
    return headerRow;
}

private Div createHeaderRowContainer() {
    var headerRow = new Div();
    headerRow.addClassNames("flex-horizontal", "items-center", "gap-03");
    headerRow.getStyle().set("padding", "var(--lumo-space-m) var(--lumo-space-m) var(--lumo-space-s) var(--lumo-space-m)");
    headerRow.getStyle().set("flex-wrap", "wrap");
    return headerRow;
}

private void addProviderTag(ConnectedDatasetView view, Div headerRow) {
    String provider = view.resourceProvider();
    if (isNonEmpty(provider)) {
        headerRow.add(DataSetTagFactory.create(TagType.PROVIDER, provider));
    }
}

private void addAccessBadge(ConnectedDatasetView view, Div headerRow) {
    headerRow.add(DataSetTagFactory.create(TagType.ACCESS_TYPE, view.isPublic()));
}

private void addResourceTypeBadge(ConnectedDatasetView view, Div headerRow) {
    String resourceType = view.resourceType();
    if (isNonEmpty(resourceType)) {
        headerRow.add(DataSetTagFactory.create(TagType.DATA_SET_TYPE, resourceType));
    }
}

private void addAccessDetail(ConnectedDatasetView view, Div headerRow) {
    String accessDetail = view.accessDetail();
    if (isNonEmpty(accessDetail)) {
        var detailNote = new Span(accessDetail);
        detailNote.addClassName("extra-small-body-text");
        detailNote.getStyle().set("color", SECONDARY_COLOR);
        detailNote.getStyle().set("font-style", "italic");
        headerRow.add(detailNote);
    }
}

private void addSpacer(Div headerRow) {
    var spacer = new Div();
    spacer.getStyle().set("flex-grow", "1");
    headerRow.add(spacer);
}

private void addPublicationDate(ConnectedDatasetView view, Div headerRow) {
    LocalDate pubDate = view.publicationDate();
    if (pubDate != null) {
        var dateSpan = new Span("Published: " + pubDate.format(DATE_FMT));
        dateSpan.addClassName("extra-small-body-text");
        dateSpan.getStyle().set("color", SECONDARY_COLOR);
        headerRow.add(dateSpan);
    }
}

private void addRemoveButton(ConnectedDatasetView view, Div headerRow) {
    if (writeAllowed) {
        var removeButton = new Button(VaadinIcon.TRASH.create());
        removeButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE, ButtonVariant.LUMO_ERROR);
        removeButton.getElement().setAttribute("title", "Remove dataset connection");
        removeButton.getElement().setAttribute("aria-label", "Remove dataset connection");
        removeButton.addClickListener(e -> fireRemoveDatasetClick(view.id()));
        headerRow.add(removeButton);
    }
}

private Div buildTitleBlock(ConnectedDatasetView view) {
    var titleBlock = new Div();
    titleBlock.getStyle().set("padding", "0 var(--lumo-space-m) var(--lumo-space-m) var(--lumo-space-m)");
    titleBlock.getStyle().set("min-width", "0");

    var titleSpan = new Span(view.title());
    titleSpan.addClassNames("normal-body-text");
    titleSpan.getStyle().set("font-weight", "600");
    titleSpan.getStyle().set("line-height", "1.4");
    titleBlock.add(titleSpan);

    return titleBlock;
}

private Div buildMetaRow(ConnectedDatasetView view) {
    var metaRow = createMetaRowContainer();
    addPidLink(view, metaRow);
    addVersion(view, metaRow);
    addAccessLink(view, metaRow);
    return metaRow;
}

private Div createMetaRowContainer() {
    var metaRow = new Div();
    metaRow.addClassNames("flex-horizontal", "items-center", "gap-03");
    metaRow.getStyle().set("padding", "0 var(--lumo-space-m) var(--lumo-space-m) var(--lumo-space-m)");
    metaRow.getStyle().set("flex-wrap", "wrap");
    return metaRow;
}

private void addPidLink(ConnectedDatasetView view, Div metaRow) {
    String pidHref = view.pid().startsWith("http") ? view.pid() : "https://doi.org/" + view.pid();
    var pidLink = new Anchor(pidHref, view.pid());
    pidLink.setTarget(AnchorTarget.BLANK);
    pidLink.addClassName("extra-small-body-text");
    metaRow.add(pidLink);
}

private void addVersion(ConnectedDatasetView view, Div metaRow) {
    String version = view.version();
    if (isNonEmpty(version)) {
        String display = "v" + version.replaceFirst("^v", "");
        var versionSpan = new Span(display);
        versionSpan.addClassName("extra-small-body-text");
        versionSpan.getStyle().set("color", SECONDARY_COLOR);
        addMetaSeparator(metaRow);
        metaRow.add(versionSpan);
    }
}

private void addAccessLink(ConnectedDatasetView view, Div metaRow) {
    String accessLink = view.accessLink();
    if (isNonEmpty(accessLink)) {
        addMetaSeparator(metaRow);
        var accessAnchor = new Anchor(accessLink, "Access ↗");
        accessAnchor.setTarget(AnchorTarget.BLANK);
        accessAnchor.addClassName("extra-small-body-text");
        accessAnchor.getElement().setAttribute("title", accessLink);
        metaRow.add(accessAnchor);
    }
}

private boolean isNonEmpty(String value) {
    return value != null && !value.isBlank();
}