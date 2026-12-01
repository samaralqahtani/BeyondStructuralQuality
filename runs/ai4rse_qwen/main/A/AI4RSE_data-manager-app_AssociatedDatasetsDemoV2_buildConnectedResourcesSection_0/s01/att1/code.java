private Section buildConnectedResourcesSection() {
    var section = new Section.SectionBuilder().build();
    
    section.setHeader(createSectionHeader());
    section.setContent(createSectionContent());
    
    return section;
}

private SectionHeader createSectionHeader() {
    var actionBar = createActionBar();
    var sectionNote = new SectionNote("Datasets connected from InvenioRDM repositories. "
        + "High-priority properties are shown below. Expand a row for details.");
    
    var header = new SectionHeader(new SectionTitle("Connected Resources"), actionBar, sectionNote);
    header.enableControls();
    return header;
}

private ActionBar createActionBar() {
    connectButton = new Button("Connect Datasets", VaadinIcon.PLUS_CIRCLE.create());
    connectButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
    connectButton.addClickListener(e -> openConnectSidebar());

    var syncAllButton = new Button("Sync All", VaadinIcon.REFRESH.create());
    syncAllButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
    syncAllButton.addClickListener(e -> syncAllResources());

    var actionBar = new ActionBar();
    actionBar.addButton(connectButton);
    actionBar.addButton(syncAllButton);
    return actionBar;
}

private SectionContent createSectionContent() {
    var content = new SectionContent();
    content.add(createFilterBar());
    content.add(createResourcesGrid());
    return content;
}

private Div createFilterBar() {
    var filterBar = new Div();
    filterBar.addClassNames("flex-horizontal", "gap-03", "items-center");
    filterBar.getStyle().set("margin-bottom", "var(--lumo-space-m)");

    var filterLabel = new Span("Show:");
    filterLabel.addClassName("normal-body-text");
    filterLabel.getStyle().set("font-weight", "500");

    accessFilter = new RadioButtonGroup<>();
    accessFilter.setItems("All", "Public", "Restricted");
    accessFilter.setValue("All");
    accessFilter.addThemeVariants();
    accessFilter.addValueChangeListener(e -> refreshResourcesGrid());

    var countBadge = new Span();
    countBadge.addClassName("extra-small-body-text");
    countBadge.addClassName("color-secondary");
    countBadge.getStyle().set("margin-left", "auto");
    updateResourceCount(countBadge);

    filterBar.add(filterLabel, accessFilter, countBadge);
    return filterBar;
}

private Grid<ConnectedResource> createResourcesGrid() {
    resourcesGrid = new Grid<>();
    resourcesGrid.addThemeVariants(GridVariant.LUMO_COMPACT, GridVariant.LUMO_ROW_STRIPES);
    resourcesGrid.setSelectionMode(SelectionMode.NONE);
    resourcesGrid.setWidthFull();
    
    resourcesGrid.setItemDetailsRenderer(createDetailRenderer());
    configureGridColumns();
    
    refreshResourcesGrid();
    return resourcesGrid;
}

private ComponentRenderer<Div, ConnectedResource> createDetailRenderer() {
    return new ComponentRenderer<>(resource -> {
        var detailPanel = new Div();
        detailPanel.addClassNames("flex-vertical", "gap-03");
        detailPanel.getStyle().set("padding", "var(--lumo-space-s) var(--lumo-space-m)");
        detailPanel.getStyle().set("background-color", "var(--lumo-contrast-5pct)");
        detailPanel.getStyle().set("border-radius", "var(--lumo-border-radius-m)");

        var detailTitle = new Span("Additional Information");
        detailTitle.getStyle().set("font-weight", "600");
        detailTitle.addClassName("normal-body-text");
        detailPanel.add(detailTitle);

        var detailsGrid = new Div();
        detailsGrid.addClassNames("flex-vertical", "gap-02");

        addDetailRow(detailsGrid, "Connected By", resource.connectedBy());
        addDetailRow(detailsGrid, "Resource Provider", resource.resourceProvider());
        addDetailRow(detailsGrid, "Creator", resource.creator());
        addDetailRow(detailsGrid, "Resource Type", resource.resourceType());
        addDetailRow(detailsGrid, "Community",
            resource.community() != null ? resource.community() : "—");
        addDetailRow(detailsGrid, "Linked Experiment",
            resource.linkedExperiment() != null ? resource.linkedExperiment() : "—");

        detailPanel.add(detailsGrid);
        return detailPanel;
    });
}

private void configureGridColumns() {
    addTitleColumn();
    addPidColumn();
    addAccessStatusColumn();
    addVersionColumn();
    addAccessLinkColumn();
    addPublicationDateColumn();
    addActionsColumn();
}

private void addTitleColumn() {
    resourcesGrid.addComponentColumn(resource -> {
        var wrapper = new Div();
        wrapper.addClassNames("flex-vertical", "gap-01");
        var titleSpan = new Span(resource.title());
        titleSpan.addClassName("normal-body-text");
        titleSpan.getStyle().set("font-weight", "500");
        wrapper.add(titleSpan);
        
        if (resource.updateAvailable()) {
            wrapper.add(createUpdateHint(resource));
        }
        return wrapper;
    }).setHeader("Title").setFlexGrow(3).setKey("title");
}

private Div createUpdateHint(ConnectedResource resource) {
    var updateHint = new Div();
    updateHint.getStyle().set("display", "inline-flex");
    updateHint.getStyle().set("align-items", "center");
    updateHint.getStyle().set("gap", "var(--lumo-space-xs)");
    updateHint.getStyle().set("padding", "var(--lumo-space-xxs) var(--lumo-space-s)");
    updateHint.getStyle().set("border-radius", "var(--lumo-border-radius-m)");
    updateHint.getStyle().set("background-color", "var(--lumo-warning-color-10pct)");
    updateHint.getStyle().set("border", "1px solid var(--lumo-warning-color)");
    updateHint.getStyle().set("cursor", "pointer");

    Icon exclamationIcon = VaadinIcon.EXCLAMATION_CIRCLE_O.create();
    exclamationIcon.getStyle().set("color", "var(--lumo-warning-color)");
    exclamationIcon.getStyle().set("font-size", "var(--lumo-icon-size-s)");

    var hintText = new Span("New version available — sync to update");
    hintText.addClassName("extra-small-body-text");
    hintText.getStyle().set("color", "var(--lumo-warning-color)");
    hintText.getStyle().set("font-weight", "500");

    updateHint.add(exclamationIcon, hintText);
    updateHint.addClickListener(e -> syncSingleResource(resource));
    return updateHint;
}

private void addPidColumn() {
    resourcesGrid.addComponentColumn(resource -> {
        var anchor = new Anchor(
            resource.pid().startsWith("http") ? resource.pid()
                : "https://doi.org/" + resource.pid(),
            resource.pid());
        anchor.setTarget(AnchorTarget.BLANK);
        anchor.addClassName("extra-small-body-text");
        return anchor;
    }).setHeader("PID / DOI").setAutoWidth(true).setFlexGrow(1).setKey("pid");
}

private void addAccessStatusColumn() {
    resourcesGrid.addComponentColumn(resource -> buildAccessStatusBadge(resource))
        .setHeader("Access Status").setAutoWidth(true).setFlexGrow(0).setKey("access");
}

private void addVersionColumn() {
    resourcesGrid.addColumn(ConnectedResource::version)
        .setHeader("Version").setAutoWidth(true).setKey("version");
}

private void addAccessLinkColumn() {
    resourcesGrid.addComponentColumn(resource -> {
        if (resource.accessLink() != null && !resource.accessLink().isBlank()) {
            var link = new Anchor(resource.accessLink(), "Open ↗");
            link.setTarget(AnchorTarget.BLANK);
            link.addClassName("extra-small-body-text");
            return link;
        }
        return new Span("—");
    }).setHeader("Access Link").setAutoWidth(true).setKey("accessLink");
}

private void addPublicationDateColumn() {
    resourcesGrid.addComponentColumn(resource -> new Span(resource.publicationDate().format(
        DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH))))
        .setHeader("Published").setAutoWidth(true).setKey("publicationDate");
}

private void addActionsColumn() {
    resourcesGrid.addComponentColumn(resource -> {
        var syncBtn = createSyncButton(resource);
        var removeBtn = createRemoveButton(resource);

        var wrapper = new Div();
        wrapper.addClassNames("flex-horizontal", "gap-01");
        wrapper.add(syncBtn, removeBtn);
        return wrapper;
    }).setHeader("Actions").setAutoWidth(true).setKey("actions");
}

private Button createSyncButton(ConnectedResource resource) {
    var syncBtn = new Button(VaadinIcon.REFRESH.create());
    if (resource.updateAvailable()) {
        syncBtn.getStyle().set("color", "var(--lumo-warning-color)");
        syncBtn.setTooltipText(
            "New version available on " + resource.resourceProvider()
                + ". Click to update this connection.");
    } else {
        syncBtn.setTooltipText("Check " + resource.resourceProvider()
            + " for updates.");
    }
    syncBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
    syncBtn.getStyle().set("padding", "var(--lumo-space-s)");
    syncBtn.addClickListener(e -> syncSingleResource(resource));
    return syncBtn;
}

private Button createRemoveButton(ConnectedResource resource) {
    var removeBtn = new Button(VaadinIcon.TRASH.create());
    removeBtn.addThemeVariants(ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_TERTIARY);
    removeBtn.setTooltipText("Remove connection");
    removeBtn.getStyle().set("padding", "var(--lumo-space-s)");
    removeBtn.addClickListener(e -> confirmRemoveResource(resource));
    return removeBtn;
}