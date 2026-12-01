private Div filterGridShowCase() {
  var personDataBackend = new PseudoDataBackend<Person, SimplePersonFilter>(
      examples,
      filter -> filter::test);

  var lazyConfiguration = FilterGridConfigurations.lazy(
      createFetchCallback(personDataBackend),
      createCountCallback(personDataBackend));

  var personGrid = createPersonFilterGrid(
      lazyConfiguration.applyConfiguration(createPersonGrid()));
  configurePersonGrid(personGrid);

  var contactGrid = createPersonFilterGrid(
      lazyConfiguration.applyConfiguration(createPersonGrid()));

  var inMemoryConfiguration = FilterGridConfigurations.inMemory(
      examples,
      (person, filter) -> filter.test(person));

  var inMemoryPersonGrid = createPersonFilterGrid(
      inMemoryConfiguration.applyConfiguration(createPersonGrid()));

  var personsTab = new FilterGridTab<>("Persons", personGrid);
  var contactsTab = new FilterGridTab<>("Contacts", contactGrid);
  var inMemoryPersonsTab = new FilterGridTab<>("In Memory Persons", inMemoryPersonGrid);

  var tabSheet = new FilterGridTabSheet();
  tabSheet.addTab(personsTab);
  tabSheet.addTab(contactsTab);
  tabSheet.addTab(inMemoryPersonsTab);

  configureTabActions(tabSheet, personsTab, inMemoryPersonsTab);

  return new Div(tabSheet);
}

private FetchCallback<Person, SimplePersonFilter> createFetchCallback(
    PseudoDataBackend<Person, SimplePersonFilter> backend) {
  return query -> backend.fetch(
      query.getOffset(),
      query.getLimit(),
      query.getFilter().orElseGet(this::createEmptyPersonFilter));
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

private FilterGrid<Person, SimplePersonFilter> createPersonFilterGrid(Grid<Person> grid) {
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

private void configurePersonGrid(FilterGrid<Person, SimplePersonFilter> personGrid) {
  personGrid.addFilterUpdateListener(
      event -> log.info("Changed filter to " + event.getUpdatedFilter()));
  personGrid.setSecondaryActionGroup(new Button("Edit"), new Button("Delete"));
  personGrid.itemDisplayLabel("person");
}

private void configureTabActions(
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