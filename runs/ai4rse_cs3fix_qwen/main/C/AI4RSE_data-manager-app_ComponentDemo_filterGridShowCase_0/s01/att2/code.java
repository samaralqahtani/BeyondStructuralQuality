private Div filterGridShowCase() {
    var personDataBackend = createPersonDataBackend();
    
    var lazyConfiguration = createLazyConfiguration(personDataBackend);
    var inMemoryConfiguration = createInMemoryConfiguration();
    
    var personGrid = createPersonGrid(lazyConfiguration);
    var contactGrid = createContactGrid(lazyConfiguration);
    var inMemoryPersonGrid = createInMemoryPersonGrid(inMemoryConfiguration);
    
    var tabSheet = createTabSheet(personGrid, contactGrid, inMemoryPersonGrid);
    
    return new Div(tabSheet);
}

private PseudoDataBackend<Person, SimplePersonFilter> createPersonDataBackend() {
    FilterTester<Person, SimplePersonFilter> nameContainsFilterTerm = (person, filter) -> filter.test(person);
    return new PseudoDataBackend<>(examples, personFilter -> (personFilter::test));
}

private FilterGridConfiguration<Person, SimplePersonFilter> createLazyConfiguration(
        PseudoDataBackend<Person, SimplePersonFilter> personDataBackend) {
    
    FetchCallback<Person, SimplePersonFilter> contactFetchCallback = query -> {
        var filter = query.getFilter().orElse(new SimplePersonFilter(""));
        var offset = query.getOffset();
        var limit = query.getLimit();
        return personDataBackend.fetch(offset, limit, filter);
    };

    CountCallback<Person, SimplePersonFilter> contactCountCallback = query -> {
        var filter = query.getFilter().orElse(new SimplePersonFilter(""));
        return personDataBackend.count(filter);
    };

    return FilterGridConfigurations.lazy(contactFetchCallback, contactCountCallback);
}

private FilterGridConfiguration<Person, SimplePersonFilter> createInMemoryConfiguration() {
    FilterTester<Person, SimplePersonFilter> nameContainsFilterTerm = (person, filter) -> filter.test(person);
    return FilterGridConfigurations.inMemory(examples, nameContainsFilterTerm);
}

private FilterGrid<Person, SimplePersonFilter> createConfiguredGrid(
        FilterGridConfiguration<Person, SimplePersonFilter> configuration) {
    
    var grid = new Grid<Person>();
    grid.addColumn(Person::firstName).setHeader("First Name").setKey("firstName");
    grid.addColumn(Person::lastName).setHeader("Last Name").setKey("lastName");
    grid.addColumn(Person::age).setHeader("Age").setKey("age");

    var filterGrid = FilterGrid.create(
        Person.class,
        SimplePersonFilter.class,
        configuration.applyConfiguration(grid),
        () -> new SimplePersonFilter(""),
        (searchTerm, filter) -> new SimplePersonFilter(searchTerm)
    );

    filterGrid.addFilterUpdateListener(
        event -> log.info("Changed filter to " + event.getUpdatedFilter()));
    
    filterGrid.setSecondaryActionGroup(new Button("Edit"), new Button("Delete"));
    filterGrid.itemDisplayLabel("person");
    
    return filterGrid;
}

private FilterGrid<Person, SimplePersonFilter> createPersonGrid(
        FilterGridConfiguration<Person, SimplePersonFilter> configuration) {
    return createConfiguredGrid(configuration);
}

private FilterGrid<Person, SimplePersonFilter> createContactGrid(
        FilterGridConfiguration<Person, SimplePersonFilter> configuration) {
    return createConfiguredGrid(configuration);
}

private FilterGrid<Person, SimplePersonFilter> createInMemoryPersonGrid(
        FilterGridConfiguration<Person, SimplePersonFilter> configuration) {
    return createConfiguredGrid(configuration);
}

private FilterGridTabSheet createTabSheet(
        FilterGrid<Person, SimplePersonFilter> personGrid,
        FilterGrid<Person, SimplePersonFilter> contactGrid,
        FilterGrid<Person, SimplePersonFilter> inMemoryPersonGrid) {
    
    var filterTab = new FilterGridTab<>("Persons", personGrid);
    var filterTabContacts = new FilterGridTab<>("Contacts", contactGrid);
    var filterTabInMemoryPerson = new FilterGridTab<>("In Memory Persons", inMemoryPersonGrid);
    
    var tabSheet = new FilterGridTabSheet();
    tabSheet.addTab(filterTab);
    tabSheet.addTab(filterTabContacts);
    tabSheet.addTab(filterTabInMemoryPerson);
    
    TabAction<FilterGridTab<Person>, Person> featureAction = tab -> 
        log.info("feature for tab: " + tab);
    TabAction<FilterGridTab<Person>, Person> primaryAction = tab -> 
        log.info("primary action for tab: " + tab);

    tabSheet.addFeatureAction(filterTab, featureAction);
    tabSheet.addFeatureAction(filterTabInMemoryPerson, featureAction);
    tabSheet.addFeatureAction(filterTab, featureAction);

    tabSheet.addPrimaryAction(filterTab, primaryAction);
    tabSheet.addPrimaryAction(filterTabInMemoryPerson, primaryAction);
    tabSheet.addPrimaryAction(filterTab, primaryAction);
    
    return tabSheet;
}