private Div filterGridShowCase() {
    var personDataBackend = createPersonDataBackend();
    
    var gridConfigurations = createGridConfigurations(personDataBackend);
    
    var filterTabs = createFilterTabs(gridConfigurations);
    
    var tabSheet = new FilterGridTabSheet();
    filterTabs.forEach(tabSheet::addTab);
    
    setupTabActions(tabSheet);
    
    return new Div(tabSheet);
}

private PseudoDataBackend<Person, SimplePersonFilter> createPersonDataBackend() {
    FilterTester<Person, SimplePersonFilter> nameContainsFilterTerm = (person, filter) ->
        filter.test(person);
        
    return new PseudoDataBackend<>(examples, personFilter -> (personFilter::test));
}

private Map<String, GridConfiguration> createGridConfigurations(PseudoDataBackend<Person, SimplePersonFilter> personDataBackend) {
    var configurations = new HashMap<String, GridConfiguration>();
    
    // Lazy configuration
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
    
    configurations.put("lazy", FilterGridConfigurations.lazy(contactFetchCallback, contactCountCallback));
    
    // In-memory configuration
    FilterTester<Person, SimplePersonFilter> nameContainsFilterTerm = (person, filter) ->
        filter.test(person);
    configurations.put("inMemory", FilterGridConfigurations.inMemory(examples, nameContainsFilterTerm));
    
    return configurations;
}

private List<FilterGridTab<Person>> createFilterTabs(Map<String, GridConfiguration> configurations) {
    var tabs = new ArrayList<FilterGridTab<Person>>();
    
    // Persons tab
    var gridPerson = createGrid();
    var personGrid = createFilterGrid(configurations.get("lazy"), gridPerson);
    personGrid.addFilterUpdateListener(
        event -> log.info("Changed filter to " + event.getUpdatedFilter()));
    personGrid.setSecondaryActionGroup(new Button("Edit"), new Button("Delete"));
    personGrid.itemDisplayLabel("person");
    tabs.add(new FilterGridTab<>("Persons", personGrid));
    
    // Contacts tab
    var gridContact = createGrid();
    var contactGrid = createFilterGrid(configurations.get("lazy"), gridContact);
    tabs.add(new FilterGridTab<>("Contacts", contactGrid));
    
    // In Memory Persons tab
    var gridMemoryPerson = createGrid();
    var inMemoryPersonGrid = createFilterGrid(configurations.get("inMemory"), gridMemoryPerson);
    tabs.add(new FilterGridTab<>("In Memory Persons", inMemoryPersonGrid));
    
    return tabs;
}

private Grid<Person> createGrid() {
    var grid = new Grid<Person>();
    grid.addColumn(Person::firstName).setHeader("First Name").setKey("firstName");
    grid.addColumn(Person::lastName).setHeader("Last Name").setKey("lastName");
    grid.addColumn(Person::age).setHeader("Age").setKey("age");
    return grid;
}

private FilterGrid<Person, SimplePersonFilter> createFilterGrid(
        GridConfiguration configuration, 
        Grid<Person> grid) {
    return FilterGrid.create(
        Person.class,
        SimplePersonFilter.class,
        configuration.applyConfiguration(grid),
        () -> new SimplePersonFilter(""),
        (searchTerm, filter) -> new SimplePersonFilter(searchTerm)
    );
}

private void setupTabActions(FilterGridTabSheet tabSheet) {
    TabAction<FilterGridTab<Person>, Person> featureAction = tab -> log.info(
        "feature for tab: " + tab);
    TabAction<FilterGridTab<Person>, Person> primaryAction = tab -> log.info(
        "primary action for tab: " + tab);

    // Note: Original code had some duplicate addAction calls which have been simplified
    tabSheet.getTabs().forEach(tab -> {
        tabSheet.addFeatureAction(tab, featureAction);
        tabSheet.addPrimaryAction(tab, primaryAction);
    });
}