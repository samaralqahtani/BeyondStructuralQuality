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
    var gridPerson = createStandardGrid();
    
    var lazyConfiguration = FilterGridConfigurations.lazy(
        createFetchCallback(), 
        createCountCallback()
    );
    
    var personGrid = FilterGrid.create(
        Person.class,
        SimplePersonFilter.class,
        lazyConfiguration.applyConfiguration(gridPerson),
        () -> new SimplePersonFilter(""),
        (searchTerm, filter) -> new SimplePersonFilter(searchTerm)
    );
    
    personGrid.addFilterUpdateListener(
        event -> log.info("Changed filter to " + event.getUpdatedFilter()));
    
    personGrid.setSecondaryActionGroup(new Button("Edit"), new Button("Delete"));
    personGrid.itemDisplayLabel("person");
    
    return personGrid;
}

private FilterGrid<Person, SimplePersonFilter> createContactsGrid() {
    var gridContact = createStandardGrid();
    
    var lazyConfiguration = FilterGridConfigurations.lazy(
        createFetchCallback(), 
        createCountCallback()
    );
    
    return FilterGrid.create(
        Person.class,
        SimplePersonFilter.class,
        lazyConfiguration.applyConfiguration(gridContact),
        () -> new SimplePersonFilter(""),
        (searchTerm, filter) -> new SimplePersonFilter(searchTerm)
    );
}

private FilterGrid<Person, SimplePersonFilter> createInMemoryPersonGrid() {
    FilterTester<Person, SimplePersonFilter> nameContainsFilterTerm = (person, filter) ->
        filter.test(person);
        
    var gridMemoryPerson = createStandardGrid();
    
    var contactInMemoryConfiguration = FilterGridConfigurations.inMemory(
        examples,
        nameContainsFilterTerm
    );
    
    return FilterGrid.create(
        Person.class,
        SimplePersonFilter.class,
        contactInMemoryConfiguration.applyConfiguration(gridMemoryPerson),
        () -> new SimplePersonFilter(""),
        (searchTerm, filter) -> new SimplePersonFilter(searchTerm)
    );
}

private Grid<Person> createStandardGrid() {
    var grid = new Grid<Person>();
    grid.addColumn(Person::firstName).setHeader("First Name").setKey("firstName");
    grid.addColumn(Person::lastName).setHeader("Last Name").setKey("lastName");
    grid.addColumn(Person::age).setHeader("Age").setKey("age");
    return grid;
}

private FetchCallback<Person, SimplePersonFilter> createFetchCallback() {
    PseudoDataBackend<Person, SimplePersonFilter> personDataBackend = new PseudoDataBackend<>(
        examples,
        personFilter -> (personFilter::test));
        
    return query -> {
        var filter = query.getFilter().orElse(new SimplePersonFilter(""));
        var offset = query.getOffset();
        var limit = query.getLimit();
        return personDataBackend.fetch(offset, limit, filter);
    };
}

private CountCallback<Person, SimplePersonFilter> createCountCallback() {
    PseudoDataBackend<Person, SimplePersonFilter> personDataBackend = new PseudoDataBackend<>(
        examples,
        personFilter -> (personFilter::test));
        
    return query -> {
        var filter = query.getFilter().orElse(new SimplePersonFilter(""));
        return personDataBackend.count(filter);
    };
}

private void addTabActions(FilterGridTabSheet tabSheet, 
                          FilterGridTab<Person> filterTab, 
                          FilterGridTab<Person> filterTabInMemoryPerson) {
    TabAction<FilterGridTab<Person>, Person> featureAction = tab -> log.info(
        "feature for tab: " + tab);
    TabAction<FilterGridTab<Person>, Person> primaryAction = tab -> log.info(
        "primary action for tab: " + tab);

    tabSheet.addFeatureAction(filterTab, featureAction);
    tabSheet.addFeatureAction(filterTabInMemoryPerson, featureAction);
    tabSheet.addFeatureAction(filterTab, featureAction);

    tabSheet.addPrimaryAction(filterTab, primaryAction);
    tabSheet.addPrimaryAction(filterTabInMemoryPerson, primaryAction);
    tabSheet.addPrimaryAction(filterTab, primaryAction);
}