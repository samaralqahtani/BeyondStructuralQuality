private Div filterGridShowCase() {
    var tabSheet = new FilterGridTabSheet();
    
    // Create person grid tab
    var personGrid = createPersonGrid();
    var filterTab = new FilterGridTab<>("Persons", personGrid);
    tabSheet.addTab(filterTab);
    
    // Create contacts grid tab
    var contactsGrid = createContactsGrid();
    var filterTabContacts = new FilterGridTab<>("Contacts", contactsGrid);
    tabSheet.addTab(filterTabContacts);
    
    // Create in-memory person grid tab
    var inMemoryGrid = createInMemoryPersonGrid();
    var filterTabInMemoryPerson = new FilterGridTab<>("In Memory Persons", inMemoryGrid);
    tabSheet.addTab(filterTabInMemoryPerson);
    
    // Add actions
    addTabActions(tabSheet, filterTab, filterTabInMemoryPerson);
    
    return new Div(tabSheet);
}

private FilterGrid<Person, SimplePersonFilter> createPersonGrid() {
    var gridPerson = createBasicGrid();
    
    FetchCallback<Person, SimplePersonFilter> contactFetchCallback = query -> {
        var filter = query.getFilter().orElse(new SimplePersonFilter(""));
        var offset = query.getOffset();
        var limit = query.getLimit();
        
        var personDataBackend = createPersonDataBackend();
        return personDataBackend.fetch(offset, limit, filter);
    };

    CountCallback<Person, SimplePersonFilter> contactCountCallback = query -> {
        var filter = query.getFilter().orElse(new SimplePersonFilter(""));
        var personDataBackend = createPersonDataBackend();
        return personDataBackend.count(filter);
    };

    var lazyConfiguration = FilterGridConfigurations.lazy(contactFetchCallback, contactCountCallback);
    
    return createFilterGrid(gridPerson, lazyConfiguration);
}

private FilterGrid<Person, SimplePersonFilter> createContactsGrid() {
    var gridContact = createBasicGrid();
    
    FetchCallback<Person, SimplePersonFilter> contactFetchCallback = query -> {
        var filter = query.getFilter().orElse(new SimplePersonFilter(""));
        var offset = query.getOffset();
        var limit = query.getLimit();
        
        var personDataBackend = createPersonDataBackend();
        return personDataBackend.fetch(offset, limit, filter);
    };

    CountCallback<Person, SimplePersonFilter> contactCountCallback = query -> {
        var filter = query.getFilter().orElse(new SimplePersonFilter(""));
        var personDataBackend = createPersonDataBackend();
        return personDataBackend.count(filter);
    };

    var lazyConfiguration = FilterGridConfigurations.lazy(contactFetchCallback, contactCountCallback);
    
    return createFilterGrid(gridContact, lazyConfiguration);
}

private FilterGrid<Person, SimplePersonFilter> createInMemoryPersonGrid() {
    var gridMemoryPerson = createBasicGrid();
    
    FilterTester<Person, SimplePersonFilter> nameContainsFilterTerm = (person, filter) ->
        filter.test(person);

    var contactInMemoryConfiguration = FilterGridConfigurations.inMemory(
        examples,
        nameContainsFilterTerm
    );
    
    return createFilterGrid(gridMemoryPerson, contactInMemoryConfiguration);
}

private Grid<Person> createBasicGrid() {
    var grid = new Grid<Person>();
    grid.addColumn(Person::firstName).setHeader("First Name").setKey("firstName");
    grid.addColumn(Person::lastName).setHeader("Last Name").setKey("lastName");
    grid.addColumn(Person::age).setHeader("Age").setKey("age");
    return grid;
}

private PseudoDataBackend<Person, SimplePersonFilter> createPersonDataBackend() {
    return new PseudoDataBackend<>(
        examples,
        personFilter -> (personFilter::test));
}

private FilterGrid<Person, SimplePersonFilter> createFilterGrid(
        Grid<Person> grid, 
        FilterGridConfiguration<Person, SimplePersonFilter> configuration) {
    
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

private void addTabActions(FilterGridTabSheet tabSheet, 
                          FilterGridTab<Person> filterTab, 
                          FilterGridTab<Person> filterTabInMemoryPerson) {
    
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
}