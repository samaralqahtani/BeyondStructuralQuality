private Component buildCard(ConnectedDatasetView view) {
    var card = createBaseCard();
    
    // Header section
    var headerRow = new Div();
    configureHeaderLayout(headerRow);
    addHeaderContent(headerRow, view);
    card.add(headerRow);
    
    // Title section
    card.add(createTitleBlock(view));
    
    // Metadata section
    card.add(createMetaRow(view));
    
    // Detail section
    card.add(buildDetailTier(view));
    
    return card;
}

private Div createBaseCard() {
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

private void configureHeaderLayout(Div headerRow) {
    headerRow.addClassNames("flex-horizontal", "items-center", "gap-03");
    headerRow.getStyle()
        .set("padding", "var(--lumo-space-m) var(--lumo-space-m) var(--lumo-space-s) var(--lumo-space-m)")
        .set("flex-wrap", "wrap");
}

private void addHeaderContent(Div headerRow, ConnectedDatasetView view) {
    addProviderTag(headerRow, view);
    addAccessBadge(headerRow, view);
    addResourceTypeTag(headerRow, view);
    addAccessDetailNote(headerRow, view);
    addSpacer(headerRow);
    addPublicationDate(headerRow, view);
    addRemoveButton(headerRow, view);
}

private void addProviderTag(Div headerRow, ConnectedDatasetView view) {
    String provider = view.resourceProvider();
    if (provider != null && !provider.isBlank()) {
        headerRow.add(DataSetTagFactory.create(TagType.PROVIDER, provider));
    }
}

private void addAccessBadge(Div headerRow, ConnectedDatasetView view) {
    headerRow.add(DataSetTagFactory.create(TagType.ACCESS_TYPE, view.isPublic()));
}

private void addResourceTypeTag(Div headerRow, ConnectedDatasetView view) {
    String resourceType = view.resourceType();
    if (resourceType != null && !resourceType.isBlank()) {
        headerRow.add(DataSetTagFactory.create(TagType.DATA_SET_TYPE, resourceType));
    }
}

private void addAccessDetailNote(Div headerRow, ConnectedDatasetView view) {
    String accessDetail = view.accessDetail();
    if (accessDetail != null && !accessDetail.isBlank()) {
        var detailNote = new Span(accessDetail);
        detailNote.addClassName("extra-small-body-text");
        detailNote.getStyle()
            .set("color", SECONDARY_COLOR)
            .set("font-style", "italic");
        headerRow.add(detailNote);
    }
}

private void addSpacer(Div headerRow) {
    var spacer = new Div();
    spacer.getStyle().set("flex-grow", "1");
    headerRow.add(spacer);
}

private void addPublicationDate(Div headerRow, ConnectedDatasetView view) {
    LocalDate pubDate = view.publicationDate();
    if (pubDate != null) {
        var dateSpan = new Span("Published: " + pubDate.format(DATE_FMT));
        dateSpan.addClassName("extra-small-body-text");
        dateSpan.getStyle().set("color", SECONDARY_COLOR);
        headerRow.add(dateSpan);
    }
}

private void addRemoveButton(Div headerRow, ConnectedDatasetView view) {
    if (writeAllowed) {
        var removeButton = new Button(VaadinIcon.TRASH.create());
        removeButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE, ButtonVariant.LUMO_ERROR);
        removeButton.getElement()
            .setAttribute("title", "Remove dataset connection")
            .setAttribute("aria-label", "Remove dataset connection");
        removeButton.addClickListener(e -> fireRemoveDatasetClick(view.id()));
        headerRow.add(removeButton);
    }
}

private Div createTitleBlock(ConnectedDatasetView view) {
    var titleBlock = new Div();
    titleBlock.getStyle()
        .set("padding", "0 var(--lumo-space-m) var(--lumo-space-m) var(--lumo-space-m)")
        .set("min-width", "0");

    var titleSpan = new Span(view.title());
    titleSpan.addClassNames("normal-body-text");
    titleSpan.getStyle()
        .set("font-weight", "600")
        .set("line-height", "1.4");
    titleBlock.add(titleSpan);
    
    return titleBlock;
}

private Div createMetaRow(ConnectedDatasetView view) {
    var metaRow = new Div();
    metaRow.addClassNames("flex-horizontal", "items-center", "gap-03");
    metaRow.getStyle()
        .set("padding", "0 var(--lumo-space-m) var(--lumo-space-m) var(--lumo-space-m)")
        .set("flex-wrap", "wrap");

    // PID (linked to DOI resolver)
    String pidHref = view.pid().startsWith("http") 
        ? view.pid() : "https://doi.org/" + view.pid();
    var pidLink = new Anchor(pidHref, view.pid());
    pidLink.setTarget(AnchorTarget.BLANK);
    pidLink.addClassName("extra-small-body-text");
    metaRow.add(pidLink);

    // Version
    addVersionInfo(metaRow, view);
    
    // Access link
    addAccessLink(metaRow, view);
    
    return metaRow;
}

private void addVersionInfo(Div metaRow, ConnectedDatasetView view) {
    String vNorm = view.version();
    if (vNorm != null && !vNorm.isBlank()) {
        String display = "v" + vNorm.replaceFirst("^v", "");
        var versionSpan = new Span(display);
        versionSpan.addClassName("extra-small-body-text");
        versionSpan.getStyle().set("color", SECONDARY_COLOR);
        addMetaSeparator(metaRow);
        metaRow.add(versionSpan);
    }
}

private void addAccessLink(Div metaRow, ConnectedDatasetView view) {
    String accessLink = view.accessLink();
    if (accessLink != null && !accessLink.isBlank()) {
        addMetaSeparator(metaRow);
        var accessAnchor = new Anchor(accessLink, "Access ↗");
        accessAnchor.setTarget(AnchorTarget.BLANK);
        accessAnchor.addClassName("extra-small-body-text");
        accessAnchor.getElement().setAttribute("title", accessLink);
        metaRow.add(accessAnchor);
    }
}