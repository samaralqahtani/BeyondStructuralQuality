private Section searchAndConnectRestrictedSection() {
  var section = new Section.SectionBuilder().build();

  connectRestrictedButton = new Button("Connect", VaadinIcon.PLUS_CIRCLE.create());
  connectRestrictedButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
  connectRestrictedButton.addClickListener(event -> connectSelectedRestrictedDatasets());
  connectRestrictedButton.setEnabled(false);

  var actionBar = new ActionBar();
  actionBar.addButton(connectRestrictedButton);

  var header = new SectionHeader(
      new SectionTitle("Search and Connect"),
      actionBar,
      new SectionNote(
          "Search for access-restricted datasets on InvenioRDM repositories. "
              + "Requires an authorization token configured in your account."));
  header.enableControls();
  section.setHeader(header);

  var warningIcon = VaadinIcon.EXCLAMATION_CIRCLE.create();
  warningIcon.addClassName("icon-color-warning");

  var warningText = new Span("No InvenioRDM authorization token configured. ");
  warningText.addClassName("normal-body-text");

  var configureLink = new Anchor("#/account/tokens", "Configure your token");
  configureLink.addClassName("normal-body-text");

  var tokenWarning = new Div();
  tokenWarning.addClassNames(
      "flex-horizontal", "gap-03", "border", "padding-03", "rounded-02");
  tokenWarning.getStyle().set("background-color", "var(--lumo-contrast-5pct)");
  tokenWarning.add(warningIcon, warningText, configureLink);
  tokenWarning.getChildren()
      .forEach(child ->
          child.addClassNames("margin-top-auto", "margin-bottom-auto"));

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
  searchButton.addClickListener(event -> performRestrictedSearch());

  var searchBar = new Div();
  searchBar.addClassNames("flex-horizontal", "gap-03", "width-full");
  searchBar.add(restrictedInstanceSelector, restrictedSearchField, searchButton);

  restrictedSearchResultsGrid = createSearchResultsGrid();
  restrictedSearchResultsGrid.addSelectionListener(event -> {
    var selectedCount = event.getAllSelectedItems().size();
    connectRestrictedButton.setEnabled(selectedCount > 0);
    connectRestrictedButton.setText(
        "Connect" + (selectedCount == 0 ? "" : " (" + selectedCount + ")"));
  });
  populateRestrictedSearchResults("");

  var infoNote = new InfoBox().setInfoText(
      "Restricted datasets require a valid authorization token. "
          + "Connected project members can access them via the provided access link.");

  var content = new SectionContent();
  content.add(tokenWarning, searchBar, restrictedSearchResultsGrid, infoNote);
  section.setContent(content);

  return section;
}