private Div filterGridShowCase() {
    var personDataBackend = createPersonDataBackend();
    var lazyConfiguration = createLazyConfiguration(personDataBackend);
    
    var personGrid = createConfiguredGrid(Person.class, SimplePersonFilter.class, lazyConfiguration);
    configurePersonGrid(personGrid);
    
    var contactGrid = createConfiguredGrid(Person.class, SimplePersonFilter.class, lazyConfiguration);
    
    var inMemoryConfiguration = FilterGridConfigurations.inMemory(examples, this::nameContainsFilter);
    var inMemoryPersonGrid = createConfiguredGrid(Person.class, SimplePersonFilter.class, inMemoryConfiguration);
    
    var tabSheet = createTabSheet(personGrid, contactGrid, inMemoryPersonGrid);
    addTabActions(tabSheet);
    
    return new Div(tabSheet);
}

private PseudoDataBackend<Person, SimplePersonFilter> createPersonDataBackend() {
    return new PseudoDataBackend<>(examples, personFilter -> personFilter::test);
}

private FilterGridConfiguration<Person, SimplePersonFilter> createLazyConfiguration(
        PseudoDataBackend<Person, SimplePersonFilter> backend) {
    return FilterGridConfigurations.lazy(
        query -> {
            var filter = query.getFilter().orElse(new SimplePersonFilter(""));
            return backend.fetch(query.getOffset(), query.getLimit(), filter);
        },
        query -> {
            var filter = query.getFilter().orElse(new SimplePersonFilter(""));
            return backend.count(filter);
        }
    );
}

private <T, F> FilterGrid<T, F> createConfiguredGrid(
        Class<T> itemClass, 
        Class<F> filterClass, 
        FilterGridConfiguration<T, F> configuration) {
    
    var grid = new Grid<T>();
    grid.addColumn(this::getFirstName).setHeader("First Name").setKey("firstName");
    grid.addColumn(this::getLastName).setHeader("Last Name").setKey("lastName");
    grid.addColumn(this::getAge).setHeader("Age").setKey("age");
    
    return FilterGrid.create(
        itemClass,
        filterClass,
        configuration.applyConfiguration(grid),
        () -> createFilterInstance(),
        this::createFilterFromSearchTerm
    );
}

private String getFirstName(Person person) {
    return person.firstName();
}

private String getLastName(Person person) {
    return person.lastName();
}

private int getAge(Person person) {
    return person.age();
}

private SimplePersonFilter createFilterInstance() {
    return new SimplePersonFilter("");
}

private SimplePersonFilter createFilterFromSearchTerm(String searchTerm, SimplePersonFilter filter) {
    return new SimplePersonFilter(searchTerm);
}

private boolean nameContainsFilter(Person person, SimplePersonFilter filter) {
    return filter.test(person);
}

private void configurePersonGrid(FilterGrid<Person, SimplePersonFilter> grid) {
    grid.addFilterUpdateListener(
        event -> log.info("Changed filter to " + event.getUpdatedFilter()));
    grid.setSecondaryActionGroup(new Button("Edit"), new Button("Delete"));
    grid.itemDisplayLabel("person");
}

private FilterGridTabSheet createTabSheet(
        FilterGrid<Person, SimplePersonFilter> personGrid,
        FilterGrid<Person, SimplePersonFilter> contactGrid,
        FilterGrid<Person, SimplePersonFilter> inMemoryPersonGrid) {
    
    var tabSheet = new FilterGridTabSheet();
    
    tabSheet.addTab(new FilterGridTab<>("Persons", personGrid));
    tabSheet.addTab(new FilterGridTab<>("Contacts", contactGrid));
    tabSheet.addTab(new FilterGridTab<>("In Memory Persons", inMemoryPersonGrid));
    
    return tabSheet;
}

private void addTabActions(FilterGridTabSheet tabSheet) {
    TabAction<FilterGridTab<Person>, Person> featureAction = tab -> 
        log.info("feature for tab: " + tab);
    TabAction<FilterGridTab<Person>, Person> primaryAction = tab -> 
        log.info("primary action for tab: " + tab);
    
    var tabs = tabSheet.getTabs().toList();
    if (tabs.size() >= 3) {
        var personsTab = tabs.get(0);
        var inMemoryTab = tabs.get(2);
        
        tabSheet.addFeatureAction(personsTab, featureAction);
        tabSheet.addFeatureAction(inMemoryTab, featureAction);
        
        tabSheet.addPrimaryAction(personsTab, primaryAction);
        tabSheet.addPrimaryAction(inMemoryTab, primaryAction);
    }
}