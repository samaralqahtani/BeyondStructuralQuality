private Div filterGridShowCase() {
  var backend = createPersonBackend();
  var lazyConfiguration = FilterGridConfigurations.lazy(
      createFetchCallback(backend),
      createCountCallback(backend));

  var personsTab = createPersonsTab(
      lazyConfiguration.applyConfiguration(createPersonGrid()));

  var contactsTab = createFilterTab(
      "Contacts",
      lazyConfiguration.applyConfiguration(createPersonGrid()));

  var inMemoryConfiguration = FilterGridConfigurations.inMemory(
      examples,
      (person, filter) -> filter.test(person));

  var inMemoryPersonsTab = createFilterTab(
      "In Memory Persons",
      inMemoryConfiguration.applyConfiguration(createPersonGrid()));

  return new Div(createTabSheet(personsTab, contactsTab, inMemoryPersonsTab));
}

private PseudoDataBackend<Person, SimplePersonFilter> createPersonBackend() {
  return new PseudoDataBackend<>(examples, filter -> filter::test);
}

private FetchCallback<Person, SimplePersonFilter> createFetchCallback(
    PseudoDataBackend<Person, SimplePersonFilter> backend) {
  return query -> {
    var filter = query.getFilter().orElseGet(this::createEmptyFilter);
    return backend.fetch(query.getOffset(), query.getLimit(), filter);
  };
}

private CountCallback<Person, SimplePersonFilter> createCountCallback(
    PseudoDataBackend<Person, SimplePersonFilter> backend) {
  return query -> backend.count(
      query.getFilter().orElseGet(this::createEmptyFilter));
}

private Grid<Person> createPersonGrid() {
  var grid = new Grid<Person>();
  grid.addColumn(Person::firstName)
      .setHeader("First Name")
      .setKey("firstName");
  grid.addColumn(Person::lastName)
      .setHeader("Last Name")
      .setKey("lastName");
  grid.addColumn(Person::age)
      .setHeader("Age")
      .setKey("age");
  return grid;
}

private FilterGridTab<Person> createPersonsTab(Grid<Person> grid) {
  var filterGrid = createFilterGrid(grid);
  filterGrid.addFilterUpdateListener(
      event -> log.info("Changed filter to {}", event.getUpdatedFilter()));
  filterGrid.setSecondaryActionGroup(
      new Button("Edit"),
      new Button("Delete"));
  filterGrid.itemDisplayLabel("person");

  return new FilterGridTab<>("Persons", filterGrid);
}

private FilterGridTab<Person> createFilterTab(String title, Grid<Person> grid) {
  return new FilterGridTab<>(title, createFilterGrid(grid));
}

private FilterGrid<Person, SimplePersonFilter> createFilterGrid(Grid<Person> grid) {
  return FilterGrid.create(
      Person.class,
      SimplePersonFilter.class,
      grid,
      this::createEmptyFilter,
      (searchTerm, currentFilter) -> new SimplePersonFilter(searchTerm));
}

private SimplePersonFilter createEmptyFilter() {
  return new SimplePersonFilter("");
}

private FilterGridTabSheet createTabSheet(
    FilterGridTab<Person> personsTab,
    FilterGridTab<Person> contactsTab,
    FilterGridTab<Person> inMemoryPersonsTab) {
  var tabSheet = new FilterGridTabSheet();

  tabSheet.addTab(personsTab);
  tabSheet.addTab(contactsTab);
  tabSheet.addTab(inMemoryPersonsTab);

  TabAction<FilterGridTab<Person>, Person> featureAction =
      tab -> log.info("feature for tab: {}", tab);
  TabAction<FilterGridTab<Person>, Person> primaryAction =
      tab -> log.info("primary action for tab: {}", tab);

  addTabActions(tabSheet, personsTab, featureAction, primaryAction);
  addTabActions(tabSheet, contactsTab, featureAction, primaryAction);
  addTabActions(tabSheet, inMemoryPersonsTab, featureAction, primaryAction);

  return tabSheet;
}

private void addTabActions(
    FilterGridTabSheet tabSheet,
    FilterGridTab<Person> tab,
    TabAction<FilterGridTab<Person>, Person> featureAction,
    TabAction<FilterGridTab<Person>, Person> primaryAction) {
  tabSheet.addFeatureAction(tab, featureAction);
  tabSheet.addPrimaryAction(tab, primaryAction);
}