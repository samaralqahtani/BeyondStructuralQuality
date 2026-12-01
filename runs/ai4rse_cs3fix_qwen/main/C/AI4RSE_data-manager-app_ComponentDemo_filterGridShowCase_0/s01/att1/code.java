private Div filterGridShowCase() {
    var personDataBackend = createPersonDataBackend();
    
    var gridConfigurations = createGridConfigurations(personDataBackend);
    
    var personGrid = createConfiguredGrid(Person.class, gridConfigurations.lazy());
    var contactGrid = createConfiguredGrid(Person.class, gridConfigurations.lazy());
    var inMemoryPersonGrid = createConfiguredGrid(Person.class, gridConfigurations.inMemory());
    
    var tabs = createFilterTabs(personGrid, contactGrid, inMemoryPersonGrid);
    
    return new Div(createTabSheet(tabs));
}

private PseudoDataBackend<Person, SimplePersonFilter> createPersonDataBackend() {
    FilterTester<Person, SimplePersonFilter> nameContainsFilterTerm = (person, filter) -> filter.test(person);
    return new PseudoDataBackend<>(examples, personFilter -> (personFilter::test));
}

private GridConfigurations createGridConfigurations(PseudoDataBackend<Person, SimplePersonFilter> personDataBackend) {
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

    FilterTester<Person, SimplePersonFilter> nameContainsFilterTerm = (person, filter) -> filter.test(person);

    return new GridConfigurations(
        FilterGridConfigurations.lazy(contactFetchCallback, contactCountCallback),
        FilterGridConfigurations.inMemory(examples, nameContainsFilterTerm)
    );
}

private <T> FilterGrid<T, SimplePersonFilter> createConfiguredGrid(
        Class<T> clazz, 
        FilterGridConfiguration<T, SimplePersonFilter> configuration) {
    var grid = new Grid<T>();
    grid.addColumn(Person::firstName).setHeader("First Name").setKey("firstName");
    grid.addColumn(Person::lastName).setHeader("Last Name").setKey("lastName");
    grid.addColumn(Person::age).setHeader("Age").setKey("age");

    var filterGrid = FilterGrid.create(
        clazz,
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

private FilterTabs createFilterTabs(
        FilterGrid<Person, SimplePersonFilter> personGrid,
        FilterGrid<Person, SimplePersonFilter> contactGrid,
        FilterGrid<Person, SimplePersonFilter> inMemoryPersonGrid) {
    
    var filterTab = new FilterGridTab<>("Persons", personGrid);
    var filterTabContacts = new FilterGridTab<>("Contacts", contactGrid);
    var filterTabInMemoryPerson = new FilterGridTab<>("In Memory Persons", inMemoryPersonGrid);
    
    return new FilterTabs(filterTab, filterTabContacts, filterTabInMemoryPerson);
}

private FilterGridTabSheet createTabSheet(FilterTabs tabs) {
    var tabSheet = new FilterGridTabSheet();
    tabSheet.addTab(tabs.persons());
    tabSheet.addTab(tabs.contacts());
    tabSheet.addTab(tabs.inMemoryPersons());
    
    TabAction<FilterGridTab<Person>, Person> featureAction = tab -> 
        log.info("feature for tab: " + tab);
    TabAction<FilterGridTab<Person>, Person> primaryAction = tab -> 
        log.info("primary action for tab: " + tab);

    tabSheet.addFeatureAction(tabs.persons(), featureAction);
    tabSheet.addFeatureAction(tabs.inMemoryPersons(), featureAction);
    tabSheet.addFeatureAction(tabs.persons(), featureAction);

    tabSheet.addPrimaryAction(tabs.persons(), primaryAction);
    tabSheet.addPrimaryAction(tabs.inMemoryPersons(), primaryAction);
    tabSheet.addPrimaryAction(tabs.persons(), primaryAction);
    
    return tabSheet;
}

private record GridConfigurations(
    FilterGridConfiguration<Person, SimplePersonFilter> lazy,
    FilterGridConfiguration<Person, SimplePersonFilter> inMemory
) {}

private record FilterTabs(
    FilterGridTab<Person> persons,
    FilterGridTab<Person> contacts,
    FilterGridTab<Person> inMemoryPersons
) {}