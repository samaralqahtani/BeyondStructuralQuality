private Div filterGridShowCase() {
    var tabSheet = new FilterGridTabSheet();
    
    // Create Persons tab
    var personsTab = createPersonsTab();
    tabSheet.addTab(personsTab);
    
    // Create Contacts tab
    var contactsTab = createContactsTab();
    tabSheet.addTab(contactsTab);
    
    // Create In Memory Persons tab
    var inMemoryTab = createInMemoryPersonsTab();
    tabSheet.addTab(inMemoryTab);
    
    // Add actions
    addTabActions(tabSheet, personsTab, inMemoryTab);
    
    return new Div(tabSheet);
}

private FilterGridTab<Person> createPersonsTab() {
    var gridPerson = createBasicGrid();
    var lazyConfiguration = FilterGridConfigurations.lazy(createFetchCallback(), createCountCallback());
    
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
    
    return new FilterGridTab<>("Persons", personGrid);
}

private FilterGridTab<Person> createContactsTab() {
    var gridContact = createBasicGrid();
    var lazyConfiguration = FilterGridConfigurations.lazy(createFetchCallback(), createCountCallback());
    
    var contactGrid = FilterGrid.create(
        Person.class,
        SimplePersonFilter.class,
        lazyConfiguration.applyConfiguration(gridContact),
        () -> new SimplePersonFilter(""),
        (searchTerm, filter) -> new SimplePersonFilter(searchTerm)
    );
    
    return new FilterGridTab<>("Contacts", contactGrid);
}

private FilterGridTab<Person> createInMemoryPersonsTab() {
    FilterTester<Person, SimplePersonFilter> nameContainsFilterTerm = (person, filter) ->
        filter.test(person);
        
    var gridMemoryPerson = createBasicGrid();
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
    
    return new FilterGridTab<>("In Memory Persons", inMemoryPersonGrid);
}

private Grid<Person> createBasicGrid() {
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
                          FilterGridTab<Person> personsTab, 
                          FilterGridTab<Person> inMemoryTab) {
    TabAction<FilterGridTab<Person>, Person> featureAction = tab -> 
        log.info("feature for tab: " + tab);
    TabAction<FilterGridTab<Person>, Person> primaryAction = tab -> 
        log.info("primary action for tab: " + tab);

    tabSheet.addFeatureAction(personsTab, featureAction);
    tabSheet.addFeatureAction(inMemoryTab, featureAction);
    tabSheet.addFeatureAction(personsTab, featureAction);

    tabSheet.addPrimaryAction(personsTab, primaryAction);
    tabSheet.addPrimaryAction(inMemoryTab, primaryAction);
    tabSheet.addPrimaryAction(personsTab, primaryAction);
}