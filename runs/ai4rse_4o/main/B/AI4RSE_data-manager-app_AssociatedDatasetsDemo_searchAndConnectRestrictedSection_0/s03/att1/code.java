private Section searchAndConnectRestrictedSection() {
    var section = new Section.SectionBuilder().build();
    setupRestrictedConnectButton();
    section.setHeader(createRestrictedSectionHeader());
    section.setContent(createRestrictedSectionContent());
    return section;
}

private void setupRestrictedConnectButton() {
    connectRestrictedButton = new Button("Connect", VaadinIcon.PLUS_CIRCLE.create());
    connectRestrictedButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
    connectRestrictedButton.addClickListener(e -> connectSelectedRestrictedDatasets());
    connectRestrictedButton.setEnabled(false);
}

private SectionHeader createRestrictedSectionHeader() {
    var connectActionBar = new ActionBar();
    connectActionBar.addButton(connectRestrictedButton);

    return new SectionHeader(
        new SectionTitle("Search and Connect"),
        connectActionBar,
        new SectionNote(
            "Search for access-restricted datasets on InvenioRDM repositories. Requires an authorization token configured in your account.")
    ).enableControls();
}

private SectionContent createRestrictedSectionContent() {
    var content = new SectionContent();
    content.add(createTokenWarning());
    content.add(createRestrictedSearchBar());
    content.add(createRestrictedSearchResultsGrid());
    content.add(createRestrictedInfoNote());
    return content;
}

private Div createTokenWarning() {
    var tokenWarning = new Div();
    tokenWarning.addClassNames("flex-horizontal", "gap-03", "border", "padding-03", "rounded-02");
    tokenWarning.getStyle().set("background-color", "var(--lumo-contrast-5pct)");

    var warningIcon = VaadinIcon.EXCLAMATION_CIRCLE.create();
    warningIcon.addClassName("icon-color-warning");

    var warningText = new Span("No InvenioRDM authorization token configured. ");
    warningText.addClassName("normal-body-text");

    var configureLink = new Anchor("#/account/tokens", "Configure your token");
    configureLink.addClassName("normal-body-text");

    tokenWarning.add(warningIcon, warningText, configureLink);
    tokenWarning.getChildren().forEach(child -> {
        child.addClassName("margin-top-auto");
        child.addClassName("margin-bottom-auto");
    });

    return tokenWarning;
}

private Div createRestrictedSearchBar() {
    var searchBar = new Div();
    searchBar.addClassNames("flex-horizontal", "gap-03", "width-full");

    restrictedInstanceSelector.setItems(INVENIO_INSTANCES);
    restrictedInstanceSelector.setPlaceholder("Select repository…");
    restrictedInstanceSelector.setValue(INVENIO_INSTANCES.get(0));
    restrictedInstanceSelector.setWidth("280px");
    restrictedInstanceSelector.setLabel("Repository");

    restrictedSearchField.setPlaceholder("Search by title, DOI, or author…");
    restrictedSearchField.setWidthFull();
    restrictedSearchField.setLabel("Search Term");
    restrictedSearchField.setClearButtonVisible(true);

    var searchButton = new Button("Search", VaadinIcon.SEARCH.create());
    searchButton.addClassName("margin-top-auto");
    searchButton.addClickListener(e -> performRestrictedSearch());

    searchBar.add(restrictedInstanceSelector, restrictedSearchField, searchButton);
    return searchBar;
}

private Grid<SearchableDataset> createRestrictedSearchResultsGrid() {
    restrictedSearchResultsGrid = createSearchResultsGrid();
    populateRestrictedSearchResults("");

    restrictedSearchResultsGrid.addSelectionListener(event -> {
        int count = event.getAllSelectedItems().size();
        connectRestrictedButton.setEnabled(count > 0);
        connectRestrictedButton.setText(count == 0 ? "Connect" : "Connect (" + count + ")");
    });

    return restrictedSearchResultsGrid;
}

private InfoBox createRestrictedInfoNote() {
    return new InfoBox().setInfoText(
        "Restricted datasets require a valid authorization token. Connected project members can access them via the provided access link.");
}