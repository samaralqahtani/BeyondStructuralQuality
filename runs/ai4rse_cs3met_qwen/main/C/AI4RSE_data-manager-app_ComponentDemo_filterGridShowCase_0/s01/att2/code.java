private Div filterGridShowCase() {
    var personDataBackend = createPersonDataBackend();
    var lazyConfiguration = createLazyConfiguration(personDataBackend);
    var tabSheet = new FilterGridTabSheet();
    
    // Create tabs
    var filterTab = createStandardFilterTab("Persons", lazyConfiguration);
    var filterTabContacts = createStandardFilterTab("Contacts", lazyConfiguration);
    var filterTabInMemoryPerson = createInMemoryFilterTab();
    
    // Add tabs to sheet
    addTabsToSheet(tabSheet, filterTab, filterTabContacts, filterTabInMemoryPerson);
    
    // Configure actions
    configureTabActions(tabSheet, filterTab, filterTabInMemoryPerson);
    
    return new Div(tabSheet);
}

private PseudoDataBackend<Person, SimplePersonFilter> createPersonDataBackend() {
    FilterTester<Person, SimplePersonFilter> nameContainsFilterTerm = (person, filter) -> filter.test(person);
    return new PseudoDataBackend<>(examples, personFilter -> (personFilter::test));
}

private FilterGridConfiguration<Person, SimplePersonFilter> createLazyConfiguration(
        PseudoDataBackend<Person, SimplePersonFilter> personDataBackend) {
    return FilterGridConfigurations.lazy(
        createContactFetchCallback(personDataBackend),
        createContactCountCallback(personDataBackend)
    );
}

private FetchCallback<Person, SimplePersonFilter> createContactFetchCallback(
        PseudoDataBackend<Person, SimplePersonFilter> personDataBackend) {
    return query -> {
        var filter = query.getFilter().orElse(new SimplePersonFilter(""));
        var offset = query.getOffset();
        var limit = query.getLimit();
        return personDataBackend.fetch(offset, limit, filter);
    };
}

private CountCallback<Person, SimplePersonFilter> createContactCountCallback(
        PseudoDataBackend<Person, SimplePersonFilter> personDataBackend) {
    return query -> {
        var filter = query.getFilter().orElse(new SimplePersonFilter(""));
        return personDataBackend.count(filter);
    };
}

private FilterGridTab<Person> createStandardFilterTab(String title, 
        FilterGridConfiguration<Person, SimplePersonFilter> configuration) {
    var grid = new Grid<Person>();
    configureGridColumns(grid);
    
    var filterGrid = createConfiguredFilterGrid(configuration, grid);
    configureStandardFilterGrid(filterGrid);
    
    return new FilterGridTab<>(title, filterGrid);
}

private FilterGridTab<Person> createInMemoryFilterTab() {
    FilterTester<Person, SimplePersonFilter> nameContainsFilterTerm = (person, filter) -> filter.test(person);
    
    var grid = new Grid<Person>();
    configureGridColumns(grid);
    
    var inMemoryConfiguration = FilterGridConfigurations.inMemory(examples, nameContainsFilterTerm);
    var filterGrid = createConfiguredFilterGrid(inMemoryConfiguration, grid);
    
    return new FilterGridTab<>("In Memory Persons", filterGrid);
}

private FilterGrid<Person, SimplePersonFilter> createConfiguredFilterGrid(
        FilterGridConfiguration<Person, SimplePersonFilter> configuration, Grid<Person> grid) {
    return FilterGrid.create(
        Person.class,
        SimplePersonFilter.class,
        configuration.applyConfiguration(grid),
        () -> new SimplePersonFilter(""),
        (searchTerm, filter) -> new SimplePersonFilter(searchTerm)
    );
}

private void configureStandardFilterGrid(FilterGrid<Person, SimplePersonFilter> filterGrid) {
    filterGrid.addFilterUpdateListener(
        event -> log.info("Changed filter to " + event.getUpdatedFilter()));
    filterGrid.setSecondaryActionGroup(new Button("Edit"), new Button("Delete"));
    filterGrid.itemDisplayLabel("person");
}

private void configureGridColumns(Grid<Person> grid) {
    grid.addColumn(Person::firstName).setHeader("First Name").setKey("firstName");
    grid.addColumn(Person::lastName).setHeader("Last Name").setKey("lastName");
    grid.addColumn(Person::age).setHeader("Age").setKey("age");
}

private void addTabsToSheet(FilterGridTabSheet tabSheet, 
                           FilterGridTab<Person>... tabs) {
    for (var tab : tabs) {
        tabSheet.addTab(tab);
    }
}

private void configureTabActions(FilterGridTabSheet tabSheet, 
        FilterGridTab<Person> filterTab, 
        FilterGridTab<Person> filterTabInMemoryPerson) {
    
    TabAction<FilterGridTab<Person>, Person> featureAction = tab -> 
        log.info("feature for tab: " + tab);
    TabAction<FilterGridTab<Person>, Person> primaryAction = tab -> 
        log.info("primary action for tab: " + tab);

    // Feature actions
    tabSheet.addFeatureAction(filterTab, featureAction);
    tabSheet.addFeatureAction(filterTabInMemoryPerson, featureAction);
    tabSheet.addFeatureAction(filterTab, featureAction);

    // Primary actions
    tabSheet.addPrimaryAction(filterTab, primaryAction);
    tabSheet.addPrimaryAction(filterTabInMemoryPerson, primaryAction);
    tabSheet.addPrimaryAction(filterTab, primaryAction);
}