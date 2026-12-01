private Div filterGridShowCase() {
    var personDataBackend = createPersonDataBackend();
    var lazyConfiguration = createLazyConfiguration(personDataBackend);
    
    var personGrid = createConfiguredGrid(Person.class, SimplePersonFilter.class, lazyConfiguration);
    setupPersonGrid(personGrid);
    
    var contactGrid = createConfiguredGrid(Person.class, SimplePersonFilter.class, lazyConfiguration);
    
    var inMemoryPersonGrid = createInMemoryGrid();
    
    var tabSheet = createAndConfigureTabSheet(personGrid, contactGrid, inMemoryPersonGrid);
    
    return new Div(tabSheet);
}

private PseudoDataBackend<Person, SimplePersonFilter> createPersonDataBackend() {
    FilterTester<Person, SimplePersonFilter> nameContainsFilterTerm = (person, filter) -> filter.test(person);
    return new PseudoDataBackend<>(examples, personFilter -> personFilter::test);
}

private FilterGridConfiguration<Person, SimplePersonFilter> createLazyConfiguration(
        PseudoDataBackend<Person, SimplePersonFilter> personDataBackend) {
    
    FetchCallback<Person, SimplePersonFilter> contactFetchCallback = query -> {
        var filter = query.getFilter().orElse(new SimplePersonFilter(""));
        return personDataBackend.fetch(query.getOffset(), query.getLimit(), filter);
    };

    CountCallback<Person, SimplePersonFilter> contactCountCallback = query -> {
        var filter = query.getFilter().orElse(new SimplePersonFilter(""));
        return personDataBackend.count(filter);
    };

    return FilterGridConfigurations.lazy(contactFetchCallback, contactCountCallback);
}

private <T, F> FilterGrid<T, F> createConfiguredGrid(
        Class<T> itemClass, 
        Class<F> filterClass, 
        FilterGridConfiguration<T, F> configuration) {
    
    var grid = new Grid<T>();
    configureGridColumns(grid);
    
    return FilterGrid.create(
        itemClass,
        filterClass,
        configuration.applyConfiguration(grid),
        () -> (F) new SimplePersonFilter(""),
        (searchTerm, filter) -> (F) new SimplePersonFilter(searchTerm)
    );
}

private void configureGridColumns(Grid<Person> grid) {
    grid.addColumn(Person::firstName).setHeader("First Name").setKey("firstName");
    grid.addColumn(Person::lastName).setHeader("Last Name").setKey("lastName");
    grid.addColumn(Person::age).setHeader("Age").setKey("age");
}

private void setupPersonGrid(FilterGrid<Person, SimplePersonFilter> personGrid) {
    personGrid.addFilterUpdateListener(
        event -> log.info("Changed filter to " + event.getUpdatedFilter()));
    personGrid.setSecondaryActionGroup(new Button("Edit"), new Button("Delete"));
    personGrid.itemDisplayLabel("person");
}

private FilterGrid<Person, SimplePersonFilter> createInMemoryGrid() {
    FilterTester<Person, SimplePersonFilter> nameContainsFilterTerm = (person, filter) -> filter.test(person);
    
    var gridMemoryPerson = new Grid<Person>();
    configureGridColumns(gridMemoryPerson);
    
    var contactInMemoryConfiguration = FilterGridConfigurations.inMemory(
        examples, 
        nameContainsFilterTerm
    );
    
    var inMemoryPersonGrid = FilterGrid.create(
        Person.class,
        SimplePersonFilter.class,
        contactInMemoryConfiguration.applyConfiguration(gridMemoryPerson),
        () -> new SimplePersonFilter(""),
        (searchTerm, filter) -> new SimplePersonFilter(searchTerm)
    );
    
    return inMemoryPersonGrid;
}

private FilterGridTabSheet createAndConfigureTabSheet(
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
    
    setupTabActions(tabSheet, filterTab, filterTabInMemoryPerson);
    
    return tabSheet;
}

private void setupTabActions(FilterGridTabSheet tabSheet, 
                            FilterGridTab<Person> filterTab, 
                            FilterGridTab<Person> filterTabInMemoryPerson) {
    
    TabAction<FilterGridTab<Person>, Person> featureAction = tab -> 
        log.info("feature for tab: " + tab);
    TabAction<FilterGridTab<Person>, Person> primaryAction = tab -> 
        log.info("primary action for tab: " + tab);

    tabSheet.addFeatureAction(filterTab, featureAction);
    tabSheet.addFeatureAction(filterTabInMemoryPerson, featureAction);

    tabSheet.addPrimaryAction(filterTab, primaryAction);
    tabSheet.addPrimaryAction(filterTabInMemoryPerson, primaryAction);
}