private Div filterGridShowCase() {
  var personDataBackend = createPersonDataBackend();
  var lazyConfiguration = FilterGridConfigurations.lazy(
      createFetchCallback(personDataBackend),
      createCountCallback(personDataBackend));

  var personsTab = new FilterGridTab<>(
      "Persons",
      createFilterGrid(lazyConfiguration.applyConfiguration(createPersonGrid())));
  personsTab.getFilterGrid().addFilterUpdateListener(
      event -> log.info("Changed filter to " + event.getUpdatedFilter()));
  personsTab.getFilterGrid().setSecondaryActionGroup(
      new Button("Edit"),
      new Button("Delete"));
  personsTab.getFilterGrid().itemDisplayLabel("person");

  var contactsTab = new FilterGridTab<>(
      "Contacts",
      createFilterGrid(lazyConfiguration.applyConfiguration(createPersonGrid())));

  var inMemoryConfiguration = FilterGridConfigurations.inMemory(
      examples,
      (Person person, SimplePersonFilter filter) -> filter.test(person));
  var inMemoryPersonsTab = new FilterGridTab<>(
      "In Memory Persons",
      createFilterGrid(inMemoryConfiguration.applyConfiguration(createPersonGrid())));

  var tabSheet = new FilterGridTabSheet();
  tabSheet.addTab(personsTab);
  tabSheet.addTab(contactsTab);
  tabSheet.addTab(inMemoryPersonsTab);

  addTabActions(tabSheet, personsTab, inMemoryPersonsTab);

  return new Div(tabSheet);
}

private PseudoDataBackend<Person, SimplePersonFilter> createPersonDataBackend() {
  return new PseudoDataBackend<>(examples, filter -> filter::test);
}

private FetchCallback<Person, SimplePersonFilter> createFetchCallback(
    PseudoDataBackend<Person, SimplePersonFilter> backend) {
  return query -> {
    var filter = query.getFilter().orElseGet(this::createEmptyPersonFilter);
    return backend.fetch(query.getOffset(), query.getLimit(), filter);
  };
}

private CountCallback<Person, SimplePersonFilter> createCountCallback(
    PseudoDataBackend<Person, SimplePersonFilter> backend) {
  return query -> backend.count(
      query.getFilter().orElseGet(this::createEmptyPersonFilter));
}

private Grid<Person> createPersonGrid() {
  var grid = new Grid<Person>();
  grid.addColumn(Person::firstName).setHeader("First Name").setKey("firstName");
  grid.addColumn(Person::lastName).setHeader("Last Name").setKey("lastName");
  grid.addColumn(Person::age).setHeader("Age").setKey("age");
  return grid;
}

private FilterGrid<Person, SimplePersonFilter> createFilterGrid(Grid<Person> grid) {
  return FilterGrid.create(
      Person.class,
      SimplePersonFilter.class,
      grid,
      this::createEmptyPersonFilter,
      (searchTerm, currentFilter) -> new SimplePersonFilter(searchTerm));
}

private SimplePersonFilter createEmptyPersonFilter() {
  return new SimplePersonFilter("");
}

private void addTabActions(
    FilterGridTabSheet tabSheet,
    FilterGridTab<Person> personsTab,
    FilterGridTab<Person> inMemoryPersonsTab) {
  TabAction<FilterGridTab<Person>, Person> featureAction =
      tab -> log.info("feature for tab: " + tab);
  TabAction<FilterGridTab<Person>, Person> primaryAction =
      tab -> log.info("primary action for tab: " + tab);

  tabSheet.addFeatureAction(personsTab, featureAction);
  tabSheet.addFeatureAction(inMemoryPersonsTab, featureAction);
  tabSheet.addFeatureAction(personsTab, featureAction);

  tabSheet.addPrimaryAction(personsTab, primaryAction);
  tabSheet.addPrimaryAction(inMemoryPersonsTab, primaryAction);
  tabSheet.addPrimaryAction(personsTab, primaryAction);
}