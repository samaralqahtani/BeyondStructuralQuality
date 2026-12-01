private Section searchAndConnectRestrictedSection() {
  var section = new Section.SectionBuilder().build();
  var content = new SectionContent();

  initializeConnectRestrictedButton();
  section.setHeader(createRestrictedSectionHeader());

  content.add(
      createTokenWarning(),
      createRestrictedSearchBar(),
      createRestrictedSearchResultsGrid(),
      createRestrictedDatasetInfo());

  section.setContent(content);
  return section;
}

private void initializeConnectRestrictedButton() {
  connectRestrictedButton = new Button("Connect", VaadinIcon.PLUS_CIRCLE.create());
  connectRestrictedButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
  connectRestrictedButton.addClickListener(event -> connectSelectedRestrictedDatasets());
  connectRestrictedButton.setEnabled(false);
}

private SectionHeader createRestrictedSectionHeader() {
  var actionBar = new ActionBar();
  actionBar.addButton(connectRestrictedButton);

  var header = new SectionHeader(
      new SectionTitle("Search and Connect"),
      actionBar,
      new SectionNote(
          "Search for access-restricted datasets on InvenioRDM repositories. "
              + "Requires an authorization token configured in your account."));

  header.enableControls();
  return header;
}

private Div createTokenWarning() {
  var warning = new Div();
  warning.addClassNames(
      "flex-horizontal",
      "gap-03",
      "border",
      "padding-03",
      "rounded-02");
  warning.getStyle().set("background-color", "var(--lumo-contrast-5pct)");

  var icon = VaadinIcon.EXCLAMATION_CIRCLE.create();
  icon.addClassName("icon-color-warning");

  var message = new Span("No InvenioRDM authorization token configured. ");
  message.addClassName("normal-body-text");

  var configureLink = new Anchor("#/account/tokens", "Configure your token");
  configureLink.addClassName("normal-body-text");

  warning.add(icon, message, configureLink);
  warning.getChildren().forEach(this::verticallyCenter);

  return warning;
}

private void verticallyCenter(Component component) {
  component.addClassNames("margin-top-auto", "margin-bottom-auto");
}

private Div createRestrictedSearchBar() {
  configureRestrictedInstanceSelector();
  configureRestrictedSearchField();

  var searchButton = new Button("Search", VaadinIcon.SEARCH.create());
  searchButton.addClassName("margin-top-auto");
  searchButton.addClickListener(event -> performRestrictedSearch());

  var searchBar = new Div(
      restrictedInstanceSelector,
      restrictedSearchField,
      searchButton);
  searchBar.addClassNames("flex-horizontal", "gap-03", "width-full");

  return searchBar;
}

private void configureRestrictedInstanceSelector() {
  restrictedInstanceSelector.setItems(INVENIO_INSTANCES);
  restrictedInstanceSelector.setPlaceholder("Select repository…");
  restrictedInstanceSelector.setValue(INVENIO_INSTANCES.get(0));
  restrictedInstanceSelector.setWidth("280px");
  restrictedInstanceSelector.setLabel("Repository");
}

private void configureRestrictedSearchField() {
  restrictedSearchField.setPlaceholder("Search by title, DOI, or author…");
  restrictedSearchField.setWidthFull();
  restrictedSearchField.setLabel("Search Term");
  restrictedSearchField.setClearButtonVisible(true);
}

private Component createRestrictedSearchResultsGrid() {
  restrictedSearchResultsGrid = createSearchResultsGrid();
  restrictedSearchResultsGrid.addSelectionListener(
      event -> updateConnectRestrictedButton(event.getAllSelectedItems().size()));

  populateRestrictedSearchResults("");
  return restrictedSearchResultsGrid;
}

private void updateConnectRestrictedButton(int selectedItemCount) {
  connectRestrictedButton.setEnabled(selectedItemCount > 0);
  connectRestrictedButton.setText(
      selectedItemCount == 0
          ? "Connect"
          : "Connect (" + selectedItemCount + ")");
}

private InfoBox createRestrictedDatasetInfo() {
  return new InfoBox().setInfoText(
      "Restricted datasets require a valid authorization token. "
          + "Connected project members can access them via the provided access link.");
}