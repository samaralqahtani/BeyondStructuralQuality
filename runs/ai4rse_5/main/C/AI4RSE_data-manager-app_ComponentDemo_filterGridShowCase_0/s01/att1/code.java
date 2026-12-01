private Div filterGridShowCase() {
  var personDataBackend = createPersonDataBackend();
  var fetchCallback = createFetchCallback(personDataBackend);
  var countCallback = createCountCallback(personDataBackend);
  var lazyConfiguration = FilterGridConfigurations.lazy(fetchCallback, countCallback);

  var personsGrid = FilterGrid.create(
      Person.class,
      SimplePersonFilter.class,
      lazyConfiguration.applyConfiguration(createPersonGrid()),
      this::emptyPersonFilter,
      this::createPersonFilter);

  personsGrid.addFilterUpdateListener(
      event -> log.info("Changed filter to " + event.getUpdatedFilter()));
  personsGrid.setSecondaryActionGroup(new Button("Edit"), new Button("Delete"));
  personsGrid.itemDisplayLabel("person");

  var contactsGrid = FilterGrid.create(
      Person.class,
      SimplePersonFilter.class,
      lazyConfiguration.applyConfiguration(createPersonGrid()),
      this::emptyPersonFilter,
      this::createPersonFilter);

  var inMemoryConfiguration = FilterGridConfigurations.inMemory(
      examples,
      (FilterTester<Person, SimplePersonFilter>) (person, filter) -> filter.test(person));

  var inMemoryPersonsGrid = FilterGrid.create(
      Person.class,
      SimplePersonFilter.class,
      inMemoryConfiguration.applyConfiguration(createPersonGrid()),
      this::emptyPersonFilter,
      this::createPersonFilter);

  var personsTab = new FilterGridTab<>("Persons", personsGrid);
  var contactsTab = new FilterGridTab<>("Contacts", contactsGrid);
  var inMemoryPersonsTab = new FilterGridTab<>("In Memory Persons", inMemoryPersonsGrid);

  return new Div(createTabSheet(personsTab, contactsTab, inMemoryPersonsTab));
}

private PseudoDataBackend<Person, SimplePersonFilter> createPersonDataBackend() {
  return new PseudoDataBackend<>(examples, filter -> filter::test);
}

private FetchCallback<Person, SimplePersonFilter> createFetchCallback(
    PseudoDataBackend<Person, SimplePersonFilter> backend) {
  return query -> backend.fetch(
      query.getOffset(),
      query.getLimit(),
      query.getFilter().orElseGet(this::emptyPersonFilter));
}

private CountCallback<Person, SimplePersonFilter> createCountCallback(
    PseudoDataBackend<Person, SimplePersonFilter> backend) {
  return query -> backend.count(
      query.getFilter().orElseGet(this::emptyPersonFilter));
}

private Grid<Person> createPersonGrid() {
  var grid = new Grid<Person>();
  grid.addColumn(Person::firstName).setHeader("First Name").setKey("firstName");
  grid.addColumn(Person::lastName).setHeader("Last Name").setKey("lastName");
  grid.addColumn(Person::age).setHeader("Age").setKey("age");
  return grid;
}

private SimplePersonFilter emptyPersonFilter() {
  return new SimplePersonFilter("");
}

private SimplePersonFilter createPersonFilter(
    String searchTerm,
    SimplePersonFilter currentFilter) {
  return new SimplePersonFilter(searchTerm);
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
      tab -> log.info("feature for tab: " + tab);
  TabAction<FilterGridTab<Person>, Person> primaryAction =
      tab -> log.info("primary action for tab: " + tab);

  registerActions(
      tabSheet,
      personsTab,
      inMemoryPersonsTab,
      featureAction,
      primaryAction);

  return tabSheet;
}

private void registerActions(
    FilterGridTabSheet tabSheet,
    FilterGridTab<Person> personsTab,
    FilterGridTab<Person> inMemoryPersonsTab,
    TabAction<FilterGridTab<Person>, Person> featureAction,
    TabAction<FilterGridTab<Person>, Person> primaryAction) {
  tabSheet.addFeatureAction(personsTab, featureAction);
  tabSheet.addFeatureAction(inMemoryPersonsTab, featureAction);
  tabSheet.addFeatureAction(personsTab, featureAction);

  tabSheet.addPrimaryAction(personsTab, primaryAction);
  tabSheet.addPrimaryAction(inMemoryPersonsTab, primaryAction);
  tabSheet.addPrimaryAction(personsTab, primaryAction);
}